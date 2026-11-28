package com.akira.osuwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object AvatarLoader {
    private const val SIZE = 128
    private const val USER_AGENT = "osu-widget/1.0"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun cacheFile(context: Context): File = File(context.filesDir, "avatar.png")

    fun load(context: Context): Bitmap? {
        val file = cacheFile(context)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun ensure(context: Context, url: String?) {
        if (url.isNullOrBlank()) return
        val prefs = Prefs(context)
        val file = cacheFile(context)
        if (prefs.avatarUrl == url && file.exists()) return
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return
                val stream = response.body?.byteStream() ?: return
                val original = BitmapFactory.decodeStream(stream) ?: return
                val circular = circular(original, SIZE)
                FileOutputStream(file).use { out ->
                    circular.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (circular !== original) original.recycle()
                circular.recycle()
                prefs.avatarUrl = url
            }
        } catch (_: Exception) {
        }
    }

    private fun circular(source: Bitmap, size: Int): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path().apply {
            addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
        }
        canvas.clipPath(path)
        val side = minOf(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val src = Rect(left, top, left + side, top + side)
        val dst = Rect(0, 0, size, size)
        canvas.drawBitmap(source, src, dst, paint)
        return output
    }
}
