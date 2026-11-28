const MODES = new Set(["osu", "taiko", "fruits", "mania"]);
const TOKEN_URL = "https://osu.ppy.sh/oauth/token";
const API_BASE = "https://osu.ppy.sh/api/v2";
const DEFAULT_TTL = 300;
const TOKEN_SAFETY_SECONDS = 300;
const USER_AGENT = "osu-widget-worker/1.0";

let tokenCache = { value: null, expiresAt: 0 };

class HttpError extends Error {
  constructor(status, code, detail) {
    super(code);
    this.status = status;
    this.code = code;
    this.detail = detail;
  }
}

function json(data, status = 200, cacheSeconds = 0) {
  const headers = {
    "content-type": "application/json; charset=utf-8",
    "access-control-allow-origin": "*",
  };
  if (cacheSeconds > 0) headers["cache-control"] = `public, max-age=${cacheSeconds}`;
  return new Response(JSON.stringify(data), { status, headers });
}

async function getToken(env) {
  const now = Date.now();
  if (tokenCache.value && now < tokenCache.expiresAt) return tokenCache.value;

  const body = new URLSearchParams({
    client_id: env.OSU_CLIENT_ID,
    client_secret: env.OSU_CLIENT_SECRET,
    grant_type: "client_credentials",
    scope: "public",
  });

  const resp = await fetch(TOKEN_URL, {
    method: "POST",
    headers: {
      "content-type": "application/x-www-form-urlencoded",
      accept: "application/json",
      "user-agent": USER_AGENT,
    },
    body: body.toString(),
  });

  const text = await resp.text();
  if (!resp.ok) throw new HttpError(502, "oauth_failed", text.slice(0, 200));

  let data;
  try {
    data = JSON.parse(text);
  } catch {
    throw new HttpError(502, "oauth_bad_json", text.slice(0, 200));
  }
  if (!data.access_token) throw new HttpError(502, "oauth_no_token", "empty access_token");

  const ttl = Math.max(60, (Number(data.expires_in) || 3600) - TOKEN_SAFETY_SECONDS);
  tokenCache = { value: data.access_token, expiresAt: now + ttl * 1000 };
  return tokenCache.value;
}

function userSegment(user) {
  return /^\d+$/.test(user) ? user : "@" + encodeURIComponent(user);
}

function numOrNull(value) {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

async function fetchBestPp(env, userId, mode) {
  if (!userId) return null;
  try {
    const token = await getToken(env);
    const url = `${API_BASE}/users/${userId}/scores/best?mode=${encodeURIComponent(mode)}&limit=1`;
    const resp = await fetch(url, {
      headers: {
        authorization: `Bearer ${token}`,
        accept: "application/json",
        "user-agent": USER_AGENT,
      },
    });
    if (!resp.ok) return null;
    const scores = await resp.json();
    if (!Array.isArray(scores) || scores.length === 0) return null;
    return numOrNull(scores[0].pp);
  } catch {
    return null;
  }
}

async function fetchStats(env, user, mode) {
  const token = await getToken(env);
  const url = `${API_BASE}/users/${userSegment(user)}/${mode}`;
  const resp = await fetch(url, {
    headers: {
      authorization: `Bearer ${token}`,
      accept: "application/json",
      "user-agent": USER_AGENT,
    },
  });

  const text = await resp.text();
  if (resp.status === 401) return { unauthorized: true };
  if (!resp.ok) {
    const status = resp.status === 404 ? 404 : 502;
    throw new HttpError(status, "upstream_error", text.slice(0, 200));
  }

  const profile = JSON.parse(text);
  const st = profile.statistics || {};
  const grades = st.grade_counts || {};
  const level = st.level && typeof st.level === "object" ? st.level.current : st.level;
  const bestPp = await fetchBestPp(env, profile.id, mode);
  return {
    username: profile.username || user,
    mode,
    avatar_url: profile.avatar_url || null,
    pp: numOrNull(st.pp),
    best_pp: bestPp,
    global_rank: numOrNull(st.global_rank),
    country_rank: numOrNull(st.country_rank),
    accuracy: numOrNull(st.accuracy),
    play_count: numOrNull(st.play_count),
    level: numOrNull(level),
    play_time: numOrNull(st.play_time),
    total_score: numOrNull(st.total_score),
    ranked_score: numOrNull(st.ranked_score),
    total_hits: numOrNull(st.total_hits),
    maximum_combo: numOrNull(st.maximum_combo),
    replays_watched: numOrNull(st.replays_watched_by_others),
    ss: numOrNull(grades.ss),
    ssh: numOrNull(grades.ssh),
    s: numOrNull(grades.s),
    a: numOrNull(grades.a),
    fetched_at: Date.now(),
  };
}

function normalizeUser(raw) {
  const user = (raw || "").trim();
  if (!user || user.length > 64) return null;
  if (/[\u0000-\u001f\u007f]/.test(user)) return null;
  return user;
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (url.pathname === "/health") {
      return json({ ok: true, service: "osu-widget-api" });
    }
    if (url.pathname !== "/stats") {
      return json({ error: "not_found" }, 404);
    }

    const user = normalizeUser(url.searchParams.get("user"));
    let mode = (url.searchParams.get("mode") || "osu").trim();
    if (!MODES.has(mode)) mode = "osu";
    if (!user) return json({ error: "invalid_user" }, 400);

    const configuredTtl = parseInt(env.CACHE_TTL_SECONDS || "", 10);
    const ttl = Number.isFinite(configuredTtl) && configuredTtl > 0 ? configuredTtl : DEFAULT_TTL;

    const cache = caches.default;
    const cacheKey = new Request(
      `https://osu-widget-cache.internal/stats?user=${encodeURIComponent(user.toLowerCase())}&mode=${mode}`,
      { method: "GET" }
    );

    const hit = await cache.match(cacheKey);
    if (hit) {
      const response = new Response(hit.body, hit);
      response.headers.set("x-cache", "HIT");
      return response;
    }

    try {
      let result = await fetchStats(env, user, mode);
      if (result && result.unauthorized) {
        tokenCache = { value: null, expiresAt: 0 };
        result = await fetchStats(env, user, mode);
        if (result && result.unauthorized) {
          return json({ error: "unauthorized" }, 502);
        }
      }

      const response = json(result, 200, ttl);
      response.headers.set("x-cache", "MISS");
      ctx.waitUntil(cache.put(cacheKey, response.clone()));
      return response;
    } catch (error) {
      if (error instanceof HttpError) {
        return json({ error: error.code, detail: error.detail }, error.status);
      }
      return json({ error: "internal_error" }, 500);
    }
  },
};
