package com.telauncher.wallpaper

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi

/**
 * Membaca warna wallpaper (API resmi, tanpa permission) untuk menentukan
 * apakah teks di home screen sebaiknya gelap atau terang.
 */
@RequiresApi(Build.VERSION_CODES.O_MR1)
class WallpaperColorWatcher(context: Context, private val onChange: (darkText: Boolean) -> Unit) {
    private val wm = WallpaperManager.getInstance(context.applicationContext)
    private val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) onChange(supportsDarkText(colors))
    }

    fun start() {
        runCatching {
            onChange(supportsDarkText(wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)))
            wm.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        }
    }

    fun stop() {
        runCatching { wm.removeOnColorsChangedListener(listener) }
    }

    private fun supportsDarkText(colors: WallpaperColors?): Boolean {
        if (colors == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        }
        return colors.primaryColor.luminance() > 0.6f
    }
}
