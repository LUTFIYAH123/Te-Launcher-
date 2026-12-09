package com.telauncher.home

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telauncher.components.AppMenuActions
import com.telauncher.components.AppTile
import com.telauncher.components.glass
import com.telauncher.data.AppInfo
import com.telauncher.data.LauncherSettings
import com.telauncher.themes.LocalGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    actions: AppMenuActions,
    onLaunch: (AppInfo) -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlass.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val homeApps = remember(byKey, settings.favorites) { settings.favorites.mapNotNull { byKey[it] } }
    val dockApps = remember(byKey, settings.dock) { settings.dock.mapNotNull { byKey[it] }.take(5) }
    val suggestions = remember(apps, settings.usage, settings.recent, settings.hidden, settings.showSuggestions, settings.columns, homeApps, dockApps) {
        if (!settings.showSuggestions) emptyList() else suggestApps(apps, settings, exclude = (homeApps + dockApps).map { it.key }.toSet())
    }

    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val swipeUp by rememberUpdatedState(onSwipeUp)
    val swipeDown by rememberUpdatedState(onSwipeDown)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val longPress by rememberUpdatedState(onLongPress)

    // Gesture geser vertikal di seluruh layar (juga di atas ikon, karena ikon hanya memakai tap).
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(threshold) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        when {
                            total < -threshold -> swipeUp()
                            total > threshold -> swipeDown()
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        total += dragAmount
                        change.consume()
                    },
                )
            },
    ) {
        // Lapisan latar: tap ganda & tekan lama hanya di area kosong, agar tidak bentrok dengan ikon.
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { doubleTap() },
                        onLongPress = { longPress() },
                    )
                },
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            ClockHeader(settings.showClock, settings.showDate, glass.onWallpaper)
            Spacer(Modifier.weight(1f))

            if (suggestions.isNotEmpty()) {
                Text(
                    "Saran untuk Anda",
                    style = TextStyle(
                        color = glass.onWallpaper.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = wallpaperShadow(glass.onWallpaperIsDark),
                    ),
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .glass(glass, RoundedCornerShape(28.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    suggestions.forEach { app ->
                        AppTile(
                            app = app,
                            settings = settings,
                            labelColor = glass.content,
                            onWallpaper = false,
                            onClick = { onLaunch(app) },
                            actions = actions,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(settings.columns - suggestions.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Shortcut aplikasi di home (favorit), tersusun sesuai jumlah kolom.
            homeApps.chunked(settings.columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { app ->
                        AppTile(
                            app = app,
                            settings = settings,
                            labelColor = glass.onWallpaper,
                            onWallpaper = true,
                            onClick = { onLaunch(app) },
                            actions = actions,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(settings.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (homeApps.isEmpty() && suggestions.isEmpty()) {
                Text(
                    "Geser ke atas untuk membuka semua aplikasi.\nTekan lama ikon → \"Tambah ke home\".",
                    style = TextStyle(
                        color = glass.onWallpaper.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        shadow = wallpaperShadow(glass.onWallpaperIsDark),
                    ),
                    modifier = Modifier.padding(8.dp),
                )
            }

            Spacer(Modifier.height(12.dp))

            if (settings.showSearchBar) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .glass(glass, RoundedCornerShape(50))
                        .clickable { onSwipeDown() }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = glass.contentSecondary)
                    Spacer(Modifier.width(10.dp))
                    Text("Cari aplikasi atau web", color = glass.contentSecondary, fontSize = 15.sp)
                }
                Spacer(Modifier.height(12.dp))
            }

            // Dock transparan
            Row(
                Modifier
                    .fillMaxWidth()
                    .glass(glass, RoundedCornerShape(32.dp), strong = true)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                if (dockApps.isEmpty()) {
                    Text(
                        "Dock kosong — tekan lama ikon → \"Tambah ke dock\"",
                        color = glass.contentSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                } else {
                    dockApps.forEach { app ->
                        AppTile(
                            app = app,
                            settings = settings,
                            labelColor = glass.content,
                            onWallpaper = false,
                            onClick = { onLaunch(app) },
                            actions = actions,
                            modifier = Modifier.weight(1f),
                            showLabel = false,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun wallpaperShadow(darkText: Boolean): Shadow? =
    if (darkText) null else Shadow(Color.Black.copy(alpha = 0.4f), Offset(0f, 2f), 10f)

/** Saran aplikasi lokal: berdasarkan frekuensi & riwayat pemakaian di perangkat ini saja. */
private fun suggestApps(apps: List<AppInfo>, settings: LauncherSettings, exclude: Set<String>): List<AppInfo> {
    val byKey = apps.associateBy { it.key }
    val recentRank = settings.recent.withIndex().associate { (i, k) -> k to (settings.recent.size - i) }
    return settings.usage.keys.union(settings.recent)
        .asSequence()
        .filter { it !in settings.hidden && it !in exclude }
        .mapNotNull { byKey[it] }
        .sortedByDescending { (settings.usage[it.key] ?: 0) * 2 + (recentRank[it.key] ?: 0) * 3 }
        .take(settings.columns)
        .toList()
}

@Composable
private fun ClockHeader(showClock: Boolean, showDate: Boolean, color: Color) {
    if (!showClock && !showDate) return
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - (now % 60_000L) + 50L) // bangun tepat di pergantian menit: hemat CPU
        }
    }
    val is24h = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    val time = remember(now, is24h) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", locale).format(Date(now)) }
    val shadow = if (color == Color.White) Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 12f) else null

    Column(Modifier.padding(horizontal = 8.dp)) {
        if (showDate) {
            Text(date, style = TextStyle(color = color, fontSize = 18.sp, fontWeight = FontWeight.Medium, shadow = shadow))
        }
        if (showClock) {
            Text(time, style = TextStyle(color = color, fontSize = 76.sp, fontWeight = FontWeight.Light, shadow = shadow))
        }
    }
}
