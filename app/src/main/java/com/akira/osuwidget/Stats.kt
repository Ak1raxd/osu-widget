package com.akira.osuwidget

import org.json.JSONObject

data class Stats(
    val username: String,
    val mode: String,
    val avatarUrl: String?,
    val fetchedAt: Long,
    val pp: Double?,
    val bestPp: Double?,
    val globalRank: Long?,
    val countryRank: Long?,
    val accuracy: Double?,
    val playCount: Long?,
    val level: Double?,
    val playTime: Long?,
    val totalScore: Long?,
    val rankedScore: Long?,
    val totalHits: Long?,
    val maximumCombo: Long?,
    val replaysWatched: Long?,
    val gradeSS: Long?,
    val gradeSSH: Long?,
    val gradeS: Long?,
    val gradeA: Long?
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("username", username)
        put("mode", mode)
        put("avatar_url", avatarUrl ?: JSONObject.NULL)
        put("fetched_at", fetchedAt)
        put("pp", pp ?: JSONObject.NULL)
        put("best_pp", bestPp ?: JSONObject.NULL)
        put("global_rank", globalRank ?: JSONObject.NULL)
        put("country_rank", countryRank ?: JSONObject.NULL)
        put("accuracy", accuracy ?: JSONObject.NULL)
        put("play_count", playCount ?: JSONObject.NULL)
        put("level", level ?: JSONObject.NULL)
        put("play_time", playTime ?: JSONObject.NULL)
        put("total_score", totalScore ?: JSONObject.NULL)
        put("ranked_score", rankedScore ?: JSONObject.NULL)
        put("total_hits", totalHits ?: JSONObject.NULL)
        put("maximum_combo", maximumCombo ?: JSONObject.NULL)
        put("replays_watched", replaysWatched ?: JSONObject.NULL)
        put("ss", gradeSS ?: JSONObject.NULL)
        put("ssh", gradeSSH ?: JSONObject.NULL)
        put("s", gradeS ?: JSONObject.NULL)
        put("a", gradeA ?: JSONObject.NULL)
    }

    fun value(key: String): Double? = when (key) {
        "pp" -> pp
        "best_pp" -> bestPp
        "global_rank" -> globalRank?.toDouble()
        "country_rank" -> countryRank?.toDouble()
        "accuracy" -> accuracy
        "play_count" -> playCount?.toDouble()
        "level" -> level
        "play_time" -> playTime?.toDouble()
        "total_score" -> totalScore?.toDouble()
        "ranked_score" -> rankedScore?.toDouble()
        "total_hits" -> totalHits?.toDouble()
        "maximum_combo" -> maximumCombo?.toDouble()
        "replays_watched" -> replaysWatched?.toDouble()
        "ss" -> gradeSS?.toDouble()
        "ssh" -> gradeSSH?.toDouble()
        "s" -> gradeS?.toDouble()
        "a" -> gradeA?.toDouble()
        else -> null
    }

    companion object {
        fun sample(username: String = "username", mode: String = "osu"): Stats = Stats(
            username = username,
            mode = mode,
            avatarUrl = null,
            fetchedAt = System.currentTimeMillis(),
            pp = 1234.0,
            bestPp = 234.0,
            globalRank = 12456,
            countryRank = 67,
            accuracy = 0.9291,
            playCount = 1234,
            level = 45.0,
            playTime = 463_000,
            totalScore = 1_234_567_890,
            rankedScore = 987_654_321,
            totalHits = 123_456,
            maximumCombo = 789,
            replaysWatched = 42,
            gradeSS = 5,
            gradeSSH = 2,
            gradeS = 30,
            gradeA = 80
        )

        fun fromJson(body: String, fallbackUser: String = "", fallbackMode: String = "osu"): Stats {
            val j = JSONObject(body)
            return Stats(
                username = j.optString("username", fallbackUser),
                mode = j.optString("mode", fallbackMode),
                avatarUrl = j.optString("avatar_url").takeIf { it.isNotBlank() },
                fetchedAt = j.optLong("fetched_at", System.currentTimeMillis()),
                pp = j.nullableDouble("pp"),
                bestPp = j.nullableDouble("best_pp"),
                globalRank = j.nullableLong("global_rank"),
                countryRank = j.nullableLong("country_rank"),
                accuracy = j.nullableDouble("accuracy"),
                playCount = j.nullableLong("play_count"),
                level = j.nullableDouble("level"),
                playTime = j.nullableLong("play_time"),
                totalScore = j.nullableLong("total_score"),
                rankedScore = j.nullableLong("ranked_score"),
                totalHits = j.nullableLong("total_hits"),
                maximumCombo = j.nullableLong("maximum_combo"),
                replaysWatched = j.nullableLong("replays_watched"),
                gradeSS = j.nullableLong("ss"),
                gradeSSH = j.nullableLong("ssh"),
                gradeS = j.nullableLong("s"),
                gradeA = j.nullableLong("a")
            )
        }

        fun fromOsuProfile(json: JSONObject, mode: String, bestPp: Double? = null): Stats {
            val st = json.optJSONObject("statistics") ?: JSONObject()
            val grades = st.optJSONObject("grade_counts")
            return Stats(
                username = json.optString("username", ""),
                mode = mode,
                avatarUrl = json.optString("avatar_url").takeIf { it.isNotBlank() },
                fetchedAt = System.currentTimeMillis(),
                pp = st.nullableDouble("pp"),
                bestPp = bestPp,
                globalRank = st.nullableLong("global_rank"),
                countryRank = st.nullableLong("country_rank"),
                accuracy = st.nullableDouble("accuracy"),
                playCount = st.nullableLong("play_count"),
                level = st.optJSONObject("level").nullableDouble("current"),
                playTime = st.nullableLong("play_time"),
                totalScore = st.nullableLong("total_score"),
                rankedScore = st.nullableLong("ranked_score"),
                totalHits = st.nullableLong("total_hits"),
                maximumCombo = st.nullableLong("maximum_combo"),
                replaysWatched = st.nullableLong("replays_watched_by_others"),
                gradeSS = grades.nullableLong("ss"),
                gradeSSH = grades.nullableLong("ssh"),
                gradeS = grades.nullableLong("s"),
                gradeA = grades.nullableLong("a")
            )
        }

        private fun JSONObject?.nullableDouble(key: String): Double? =
            if (this == null || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }

        private fun JSONObject?.nullableLong(key: String): Long? =
            if (this == null || isNull(key)) null else getLong(key)
    }
}
