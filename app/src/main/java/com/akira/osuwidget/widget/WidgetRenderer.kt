package com.akira.osuwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import com.akira.osuwidget.AvatarLoader
import com.akira.osuwidget.MainActivity
import com.akira.osuwidget.Prefs
import com.akira.osuwidget.Presets
import com.akira.osuwidget.R
import com.akira.osuwidget.Stats
import com.akira.osuwidget.StatsCatalog
import com.akira.osuwidget.WidgetPreset

object WidgetRenderer {

    fun updateAll(context: Context) {
        val prefs = Prefs(context)
        val stats = prefs.cachedStats
        render(context, prefs, stats, OsuWidgetProvider::class.java, WidgetSpecs.wide, 100)
        render(context, prefs, stats, OsuWidgetSmallProvider::class.java, WidgetSpecs.small, 200)
    }

    private fun render(
        context: Context,
        prefs: Prefs,
        stats: Stats?,
        providerClass: Class<*>,
        spec: WidgetSpec,
        requestBase: Int
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isEmpty()) return
        for (id in ids) {
            manager.updateAppWidget(id, buildViews(context, prefs, stats, providerClass, spec, requestBase))
        }
    }

    private fun buildViews(
        context: Context,
        prefs: Prefs,
        stats: Stats?,
        providerClass: Class<*>,
        spec: WidgetSpec,
        requestBase: Int
    ): RemoteViews {
        val preset = Presets.get(prefs.presetFor(spec.format))
        val scale = prefs.fontScaleFor(spec.format)
        val selectedStats = prefs.statsFor(spec.format)
        val views = RemoteViews(context.packageName, spec.layoutId)

        views.setInt(R.id.widget_root, "setBackgroundResource", preset.bgRes)
        views.setTextColor(R.id.widget_username, preset.textPrimary)
        views.setTextViewTextSize(
            R.id.widget_username,
            TypedValue.COMPLEX_UNIT_SP,
            spec.usernameSp * scale
        )
        if (spec.hasMode) {
            views.setTextColor(R.id.widget_mode, preset.accent)
            views.setTextViewTextSize(
                R.id.widget_mode,
                TypedValue.COMPLEX_UNIT_SP,
                spec.modeSp * scale
            )
        }
        views.setInt(R.id.widget_refresh, "setColorFilter", preset.textMuted)

        if (spec.hasAvatar) {
            if ("avatar" in selectedStats) {
                views.setViewVisibility(R.id.widget_avatar, View.VISIBLE)
                val avatar = AvatarLoader.load(context)
                if (avatar != null) {
                    views.setImageViewBitmap(R.id.widget_avatar, avatar)
                } else {
                    views.setImageViewResource(R.id.widget_avatar, R.drawable.avatar_placeholder)
                }
            } else {
                views.setViewVisibility(R.id.widget_avatar, View.GONE)
            }
        }

        val refreshIntent = PendingIntent.getBroadcast(
            context,
            requestBase,
            Intent(context, providerClass).setAction(OsuWidgetProvider.ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent)

        val openIntent = PendingIntent.getActivity(
            context,
            requestBase + 1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openIntent)

        if (stats == null) {
            views.setTextViewText(R.id.widget_username, context.getString(R.string.widget_empty_user))
            if (spec.hasMode) {
                views.setTextViewText(R.id.widget_mode, "osu!")
            }
            for (row in spec.rowIds) {
                views.setViewVisibility(row, View.GONE)
            }
            return views
        }

        views.setTextViewText(R.id.widget_username, stats.username)
        if (spec.hasMode) {
            views.setTextViewText(R.id.widget_mode, modeLabel(stats.mode))
        }

        val capacity = spec.capacityFor(scale)
        val entries = StatsCatalog.entries(stats, selectedStats).take(capacity)

        for (r in spec.rowIds.indices) {
            val hasRow = entries.size > r * spec.columns
            views.setViewVisibility(spec.rowIds[r], if (hasRow) View.VISIBLE else View.GONE)
        }

        for (i in spec.slotIds.indices) {
            if (i < entries.size) {
                val (def, value) = entries[i]
                views.setViewVisibility(spec.slotIds[i], View.VISIBLE)
                views.setTextViewText(spec.labelIds[i], context.getString(def.labelRes))
                views.setTextViewText(spec.valueIds[i], value)
                views.setTextColor(spec.labelIds[i], preset.textMuted)
                views.setTextColor(spec.valueIds[i], preset.textPrimary)
                views.setTextViewTextSize(
                    spec.labelIds[i],
                    TypedValue.COMPLEX_UNIT_SP,
                    spec.labelSp * scale
                )
                views.setTextViewTextSize(
                    spec.valueIds[i],
                    TypedValue.COMPLEX_UNIT_SP,
                    spec.valueSp * scale
                )
            } else {
                views.setTextViewText(spec.labelIds[i], "")
                views.setTextViewText(spec.valueIds[i], "")
                views.setViewVisibility(spec.slotIds[i], View.INVISIBLE)
            }
        }
        return views
    }

    fun bindPreview(
        root: View,
        spec: WidgetSpec,
        preset: WidgetPreset,
        stats: Stats,
        selected: Set<String>,
        fontScale: Float
    ) {
        root.setBackgroundResource(preset.bgRes)
        root.findViewById<TextView>(R.id.widget_username)?.let {
            it.text = stats.username
            it.setTextColor(preset.textPrimary)
            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, spec.usernameSp * fontScale)
        }
        if (spec.hasMode) {
            root.findViewById<TextView>(R.id.widget_mode)?.let {
                it.text = modeLabel(stats.mode)
                it.setTextColor(preset.accent)
                it.setTextSize(TypedValue.COMPLEX_UNIT_SP, spec.modeSp * fontScale)
            }
        }
        root.findViewById<ImageView>(R.id.widget_refresh)?.setColorFilter(preset.textMuted)
        if (spec.hasAvatar) {
            root.findViewById<ImageView>(R.id.widget_avatar)?.let { avatarView ->
                if ("avatar" in selected) {
                    avatarView.visibility = View.VISIBLE
                    val avatar = AvatarLoader.load(root.context)
                    if (avatar != null) {
                        avatarView.setImageBitmap(avatar)
                    } else {
                        avatarView.setImageResource(R.drawable.avatar_placeholder)
                    }
                } else {
                    avatarView.visibility = View.GONE
                }
            }
        }

        val capacity = spec.capacityFor(fontScale)
        val entries = StatsCatalog.entries(stats, selected).take(capacity)

        for (r in spec.rowIds.indices) {
            val rowView = root.findViewById<View>(spec.rowIds[r]) ?: continue
            rowView.visibility = if (entries.size > r * spec.columns) View.VISIBLE else View.GONE
        }

        for (i in spec.slotIds.indices) {
            val slot = root.findViewById<View>(spec.slotIds[i]) ?: continue
            if (i < entries.size) {
                val (def, value) = entries[i]
                slot.visibility = View.VISIBLE
                root.findViewById<TextView>(spec.labelIds[i])?.let {
                    it.text = root.context.getString(def.labelRes)
                    it.setTextColor(preset.textMuted)
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, spec.labelSp * fontScale)
                }
                root.findViewById<TextView>(spec.valueIds[i])?.let {
                    it.text = value
                    it.setTextColor(preset.textPrimary)
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, spec.valueSp * fontScale)
                }
            } else {
                root.findViewById<TextView>(spec.labelIds[i])?.text = ""
                root.findViewById<TextView>(spec.valueIds[i])?.text = ""
                slot.visibility = View.INVISIBLE
            }
        }
    }

    private fun modeLabel(mode: String): String = when (mode) {
        "taiko" -> "taiko"
        "fruits" -> "catch"
        "mania" -> "mania"
        else -> "osu!"
    }
}
