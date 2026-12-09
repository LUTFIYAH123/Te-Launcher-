package com.telauncher.themes

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.telauncher.data.LauncherSettings
import com.telauncher.data.ThemeMode
import com.telauncher.data.FontChoice
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.telauncher.data.ThemeStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Warna aksen pilihan (dipakai saat Dynamic Color dimatikan / Android < 12). */
val AccentPresets: List<Pair<String, Color>> = listOf(
    "Biru" to Color(0xFF2F6BFF),
    "Ungu" to Color(0xFF7C4DFF),
    "Hijau" to Color(0xFF1DB954),
    "Oranye" to Color(0xFFFF8A00),
    "Merah muda" to Color(0xFFFF4F8B),
    "Toska" to Color(0xFF00B8A9),
)

/**
 * Gaya "Liquid Glass": isian kaca tembus pandang + garis tepi berkilau.
 * Dibuat tanpa shader blur real-time agar hemat RAM dan baterai.
 */
@Immutable
data class GlassStyle(
    val isDark: Boolean,
    val fill: Color,
    val strongFill: Color,
    val border: Color,
    val content: Color,
    val contentSecondary: Color,
    val scrim: Color,
    /** Warna teks yang langsung di atas wallpaper (jam, label ikon home). */
    val onWallpaper: Color,
    val onWallpaperIsDark: Boolean,
    val borderWidth: Dp = 1.dp,
    val radiusScale: Float = 1f,
) {
    fun r(dp: Int) = RoundedCornerShape((dp * radiusScale).dp)
}

/** Tema yang aktif: pilihan pengguna, atau yang pertama tersedia jika pilihannya dinonaktifkan. */
fun effectiveMode(s: LauncherSettings): ThemeMode =
    if (s.themeMode.name !in s.disabledThemes) s.themeMode
    else ThemeMode.entries.firstOrNull { it.name !in s.disabledThemes } ?: ThemeMode.SYSTEM

fun effectiveStyle(s: LauncherSettings): ThemeStyle =
    if (s.themeStyle.name !in s.disabledThemes) s.themeStyle
    else ThemeStyle.entries.firstOrNull { it.name !in s.disabledThemes } ?: ThemeStyle.LIQUID

val LocalGlass = staticCompositionLocalOf {
    GlassStyle(
        isDark = true,
        fill = Color.White.copy(alpha = 0.18f),
        strongFill = Color.White.copy(alpha = 0.28f),
        border = Color.White.copy(alpha = 0.45f),
        content = Color.White,
        contentSecondary = Color.White.copy(alpha = 0.7f),
        scrim = Color.Black.copy(alpha = 0.55f),
        onWallpaper = Color.White,
        onWallpaperIsDark = false,
    )
}

@Composable
fun TETheme(
    settings: LauncherSettings,
    wallpaperSupportsDarkText: Boolean,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val mode = effectiveMode(settings)
    val style = effectiveStyle(settings)
    val dark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val amoled = mode == ThemeMode.AMOLED
    val context = LocalContext.current
    val accent = AccentPresets.getOrNull(settings.accentIndex)?.second ?: AccentPresets.first().second

    val base = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = accent, secondary = accent, tertiary = accent)
        else -> lightColorScheme(primary = accent, secondary = accent, tertiary = accent)
    }
    val scheme = if (amoled) {
        base.copy(background = Color.Black, surface = Color.Black, surfaceContainer = Color(0xFF0A0A0A))
    } else base

    val alpha = settings.glassAlpha.coerceIn(0.05f, 0.8f)
    val baseGlass = remember(dark, amoled, alpha, wallpaperSupportsDarkText, style) {
        val onWall = if (wallpaperSupportsDarkText) Color(0xFF111111) else Color.White
        if (dark) {
            GlassStyle(
                isDark = true,
                fill = Color.Black.copy(alpha = alpha),
                strongFill = Color.Black.copy(alpha = (alpha + 0.2f).coerceAtMost(0.9f)),
                border = Color.White.copy(alpha = 0.22f),
                content = Color.White,
                contentSecondary = Color.White.copy(alpha = 0.7f),
                scrim = Color.Black.copy(alpha = if (amoled) 0.94f else 0.6f),
                onWallpaper = onWall,
                onWallpaperIsDark = wallpaperSupportsDarkText,
            )
        } else {
            GlassStyle(
                isDark = false,
                fill = Color.White.copy(alpha = alpha + 0.1f),
                strongFill = Color.White.copy(alpha = (alpha + 0.35f).coerceAtMost(0.95f)),
                border = Color.White.copy(alpha = 0.7f),
                content = Color(0xFF111111),
                contentSecondary = Color(0xFF111111).copy(alpha = 0.65f),
                scrim = Color.White.copy(alpha = 0.68f),
                onWallpaper = onWall,
                onWallpaperIsDark = wallpaperSupportsDarkText,
            )
        }
    }

    val glass = remember(baseGlass, style) {
        when (style) {
            // Liquid Glass: tepi berkilau tebal, sudut sangat bulat
            ThemeStyle.LIQUID -> baseGlass.copy(
                border = baseGlass.border.copy(alpha = (baseGlass.border.alpha + 0.15f).coerceAtMost(0.9f)),
                borderWidth = 1.5.dp,
                radiusScale = 1.1f,
            )
            // iOS: kaca lebih padat, tepi tipis, sudut bulat khas
            ThemeStyle.IOS -> baseGlass.copy(
                fill = baseGlass.fill.copy(alpha = (baseGlass.fill.alpha + 0.12f).coerceAtMost(0.9f)),
                borderWidth = 0.5.dp,
                radiusScale = 1f,
            )
            // Minimalis: permukaan datar, tanpa garis tepi, sudut kecil
            ThemeStyle.MINIMAL -> baseGlass.copy(
                fill = baseGlass.fill.copy(alpha = (baseGlass.fill.alpha + 0.25f).coerceAtMost(0.95f)),
                strongFill = baseGlass.strongFill.copy(alpha = (baseGlass.strongFill.alpha + 0.2f).coerceAtMost(0.97f)),
                border = Color.Transparent,
                borderWidth = 0.dp,
                radiusScale = 0.4f,
            )
        }
    }

    val family = when (settings.font) {
        FontChoice.DEFAULT -> FontFamily.Default
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
        FontChoice.MONO -> FontFamily.Monospace
        FontChoice.CURSIVE -> FontFamily.Cursive
    }
    MaterialTheme(colorScheme = scheme) {
        ProvideTextStyle(TextStyle(fontFamily = family)) {
            CompositionLocalProvider(LocalGlass provides glass, content = content)
        }
    }
}
