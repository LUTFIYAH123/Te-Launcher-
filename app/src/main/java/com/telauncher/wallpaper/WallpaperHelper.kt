package com.telauncher.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

enum class WallpaperTarget(val label: String) { HOME("Home"), LOCK("Kunci"), BOTH("Keduanya") }

/** Wallpaper bawaan: gradient yang dibuat di perangkat (tanpa file gambar → APK tetap kecil). */
class GradientPreset(val name: String, val colors: IntArray, val radial: Boolean = false)

val GradientPresets: List<GradientPreset> = listOf(
    GradientPreset("Senja", intArrayOf(0xFFFF9A8B.toInt(), 0xFFFF6A88.toInt(), 0xFF6A5ACD.toInt())),
    GradientPreset("Samudra", intArrayOf(0xFF00C6FB.toInt(), 0xFF005BEA.toInt(), 0xFF0B1B4D.toInt())),
    GradientPreset("Hutan", intArrayOf(0xFF96E6A1.toInt(), 0xFF1D976C.toInt(), 0xFF093028.toInt())),
    GradientPreset("Lavender", intArrayOf(0xFFE0C3FC.toInt(), 0xFF8EC5FC.toInt(), 0xFF7F7FD5.toInt())),
    GradientPreset("Malam", intArrayOf(0xFF2C3E50.toInt(), 0xFF1B1B3A.toInt(), 0xFF000000.toInt())),
    GradientPreset("Aurora", intArrayOf(0xFF7CF7D4.toInt(), 0xFF5B3FD9.toInt(), 0xFF0A0A23.toInt()), radial = true),
    GradientPreset("Mentari", intArrayOf(0xFFFFE259.toInt(), 0xFFFFA751.toInt(), 0xFFD1325C.toInt()), radial = true),
    GradientPreset("Mint", intArrayOf(0xFFDFFFF5.toInt(), 0xFF6EE7B7.toInt(), 0xFF0E7490.toInt()), radial = true),
)

object WallpaperHelper {

    /** Ukuran layar nyata (px) sebagai target wallpaper. */
    fun screenSize(context: Context): Pair<Int, Int> {
        val m = context.resources.displayMetrics
        return minOf(m.widthPixels, m.heightPixels) to max(m.widthPixels, m.heightPixels)
    }

    fun isSupported(context: Context): Boolean {
        val wm = WallpaperManager.getInstance(context)
        return wm.isWallpaperSupported && (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || wm.isSetWallpaperAllowed)
    }

    /** Memuat gambar dari Photo Picker dengan sampling (maks ±1600 px) dan memperbaiki rotasi EXIF. */
    suspend fun loadBitmap(context: Context, uri: Uri, maxEdge: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0) return@runCatching null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null
            val degrees = runCatching {
                cr.openInputStream(uri)?.use { ins ->
                    when (ExifInterface(ins).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)
            if (degrees == 0f) raw else {
                val m = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { if (it !== raw) raw.recycle() }
            }
        }.getOrNull()
    }

    fun gradientBitmap(preset: GradientPreset, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val n = preset.colors.size
        val stops = FloatArray(n) { it / (n - 1f) }
        paint.shader = if (preset.radial) {
            RadialGradient(w * 0.3f, h * 0.25f, h * 0.9f, preset.colors, stops, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), preset.colors, stops, Shader.TileMode.CLAMP)
        }
        Canvas(bmp).drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return bmp
    }

    /**
     * Blur murah: perkecil lalu perbesar dengan filter bilinear (tanpa RenderScript, tanpa shader).
     * level 0..1.
     */
    fun blur(src: Bitmap, level: Float): Bitmap {
        if (level <= 0.01f) return src
        val factor = 1f + level * 23f
        val sw = max(8, (src.width / factor).roundToInt())
        val sh = max(8, (src.height / factor).roundToInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val out = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (small !== out) small.recycle()
        return out
    }

    /**
     * Memotong [src] sesuai posisi pratinjau: [scale] ≥ 1 (zoom) dan [offsetX]/[offsetY] dalam
     * fraksi lebar/tinggi kotak pratinjau, relatif terhadap tengah. Hasilnya berukuran [w]x[h].
     */
    fun crop(src: Bitmap, w: Int, h: Int, scale: Float, offsetX: Float, offsetY: Float): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val base = max(w / src.width.toFloat(), h / src.height.toFloat())
        val m = Matrix().apply {
            postTranslate(-src.width / 2f, -src.height / 2f)
            postScale(base * scale, base * scale)
            postTranslate(w / 2f + offsetX * w, h / 2f + offsetY * h)
        }
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Menerapkan wallpaper lewat WallpaperManager resmi. Lock screen hanya jika didukung (Android 7+). */
    suspend fun apply(context: Context, bitmap: Bitmap, target: WallpaperTarget): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val flags = when (target) {
                        WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                        WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                        WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    }
                    wm.setBitmap(bitmap, null, true, flags)
                } else {
                    wm.setBitmap(bitmap)
                }
                Unit
            }
        }
}
