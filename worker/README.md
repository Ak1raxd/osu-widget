# osu! Widget API

Cloudflare Worker that proxies public osu! profile data for the app.

## Deploy

```bash
npm install
npx wrangler login
npx wrangler secret put OSU_CLIENT_ID
npx wrangler secret put OSU_CLIENT_SECRET
npx wrangler deploy
```

Create an osu! OAuth application at <https://osu.ppy.sh/home/account/edit#oauth>.
Client Credentials only, so the callback URL can be left empty.

## Endpoints

- `GET /stats?user=<nickname>&mode=osu|taiko|fruits|mania`
- `GET /health`

Responses are cached with the Cache API for 5 minutes. Change `CACHE_TTL_SECONDS`
in `wrangler.toml` if needed.

## Use in the app

Set the deployed Worker URL in `gradle.properties`:

```properties
osuApiBase=https://your-worker.workers.dev
```
