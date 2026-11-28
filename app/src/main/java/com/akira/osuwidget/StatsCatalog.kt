package com.akira.osuwidget

import android.content.Context
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

data class StatDef(val key: String, val labelRes: Int, val format: (Stats) -> String?)

object StatsCatalog {
    private fun grouped(v: Long): String =
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(v)

    private fun compact(v: Long): String {
        val d = v.toDouble()
        return when {
            abs(d) >= 1_000_000_000 -> String.format(Locale.US, "%.2fB", d / 1_000_000_000.0)
            abs(d) >= 1_000_000 -> String.format(Locale.US, "%.2fM", d / 1_000_000.0)
            abs(d) >= 10_000 -> String.format(Locale.US, "%.1fK", d / 1_000.0)
            else -> grouped(v)
        }
    }

    private fun formatPlayTime(seconds: Long): String {
        val hours = seconds / 3600
        return if (hours >= 48) {
            "${grouped(hours / 24)}d ${hours % 24}h"
        } else {
            "${grouped(hours)}h"
        }
    }

    val ALL: List<StatDef> = listOf(
        StatDef("avatar", R.string.stat_avatar) { null },
        StatDef("pp", R.string.stat_pp) { s -> s.pp?.let { "${grouped(it.toLong())}pp" } },
        StatDef("best_pp", R.string.stat_best_pp) { s -> s.bestPp?.let { "${grouped(it.toLong())}pp" } },
        StatDef("global_rank", R.string.stat_global_rank) { s -> s.globalRank?.let { "#${grouped(it)}" } },
        StatDef("country_rank", R.string.stat_country_rank) { s -> s.countryRank?.let { "#${grouped(it)}" } },
        StatDef("accuracy", R.string.stat_accuracy) { s ->
            s.accuracy?.let { String.format(Locale.US, "%.2f%%", it * 100.0) }
        },
        StatDef("play_count", R.string.stat_play_count) { s -> s.playCount?.let { grouped(it) } },
        StatDef("level", R.string.stat_level) { s -> s.level?.let { grouped(it.toLong()) } },
        StatDef("play_time", R.string.stat_play_time) { s -> s.playTime?.let { formatPlayTime(it) } },
        StatDef("total_score", R.string.stat_total_score) { s -> s.totalScore?.let { compact(it) } },
        StatDef("ranked_score", R.string.stat_ranked_score) { s -> s.rankedScore?.let { compact(it) } },
        StatDef("total_hits", R.string.stat_total_hits) { s -> s.totalHits?.let { compact(it) } },
        StatDef("maximum_combo", R.string.stat_max_combo) { s -> s.maximumCombo?.let { "x${grouped(it)}" } },
        StatDef("replays_watched", R.string.stat_replays) { s -> s.replaysWatched?.let { grouped(it) } },
        StatDef("ss", R.string.stat_grade_ss) { s -> s.gradeSS?.let { grouped(it) } },
        StatDef("ssh", R.string.stat_grade_ssh) { s -> s.gradeSSH?.let { grouped(it) } },
        StatDef("s", R.string.stat_grade_s) { s -> s.gradeS?.let { grouped(it) } },
        StatDef("a", R.string.stat_grade_a) { s -> s.gradeA?.let { grouped(it) } }
    )

    fun byKey(key: String): StatDef? = ALL.firstOrNull { it.key == key }

    fun label(context: Context, def: StatDef): String = context.getString(def.labelRes)

    fun entries(stats: Stats, selected: Set<String>): List<Pair<StatDef, String>> =
        ALL.asSequence()
            .filter { it.key in selected }
            .mapNotNull { def -> def.format(stats)?.let { def to it } }
            .toList()
}
