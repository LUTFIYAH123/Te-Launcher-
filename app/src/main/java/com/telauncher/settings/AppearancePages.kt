package com.telauncher.settings

import android.os.Build
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telauncher.components.AppIcon
import com.telauncher.components.glass
import com.telauncher.data.AppInfo
import com.telauncher.data.FontChoice
import com.telauncher.data.IconShape
import com.telauncher.data.Keys
import com.telauncher.data.LauncherSettings
import com.telauncher.data.ThemeMode
import com.telauncher.data.ThemeStyle
import com.telauncher.launcher.LauncherViewModel
import com.telauncher.themes.AccentPresets
import com.telauncher.themes.LocalGlass
import com.telauncher.themes.effectiveMode
import com.telauncher.themes.effectiveStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Halaman "Global appearance": pratinjau tema + pintasan ke sub-halaman tampilan. */
@Composable
fun AppearancePage(vm: LauncherViewModel, settings: LauncherSettings, apps: List<AppInfo>, onBack: () -> Unit) {
    var advanced by rememberSaveable { mutableStateOf(false) }
    PageScaffold("Global appearance", onBack) {
        ThemePreviewCard(settings, apps) { vm.set(Keys.THEME_STYLE, it.name) }
        Spacer(Modifier.height(16.dp))

        // Tombol "Edit tema" dengan garis tepi gradient
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(
                    2.dp,
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFFF9800), Color(0xFFE91E63), Color(0xFF3F51B5),
                            Color(0xFF9C27B0), Color(0xFFFF9800),
                        ),
                    ),
                    RoundedCornerShape(50),
                )
                .clip(RoundedCornerShape(50))
                .clickable { vm.openPage(SettingsPage.THEME_EDITOR) },
            contentAlignment = Alignment.Center,
        ) {
            Text("Edit tema", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(8.dp))

        SettingsRow(Icons.Filled.Star, Color(0xFF4FC3F7), "Icon appearance", "Bentuk, ukuran, label") { vm.openPage(SettingsPage.ICONS) }
        SettingsRow(Icons.Filled.Edit, Color(0xFFBA68C8), "Font", settings.font.label) { vm.openPage(SettingsPage.FONT) }
        SettingsRow(
            Icons.Filled.Refresh, Color(0xFF81C784), "Home animation",
            if (settings.animations) "Animasi halus" else "Animasi mati",
        ) { vm.openPage(SettingsPage.ANIMATION) }

        SectionLabel("Pengaturan tingkat lanjut")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { advanced = !advanced }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (advanced) "Sembunyikan" else "Tampilkan",
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(visible = advanced) {
            Column {
                GroupTitle("Kelola tema")
                Hint("Matikan tema yang tidak ingin muncul. Minimal satu mode dan satu gaya harus aktif.")
                ThemeMode.entries.forEach { m ->
                    val on = m.name !in settings.disabledThemes
                    val last = on && ThemeMode.entries.count { it.name !in settings.disabledThemes } <= 1
                    SwitchRow("Mode ${m.label}", on) { if (!last || it) vm.set(Keys.DISABLED_THEMES, toggled(settings.disabledThemes, m.name, it)) }
                }
                ThemeStyle.entries.forEach { st ->
                    val on = st.name !in settings.disabledThemes
                    val last = on && ThemeStyle.entries.count { it.name !in settings.disabledThemes } <= 1
                    SwitchRow("Gaya ${st.label}", on) { if (!last || it) vm.set(Keys.DISABLED_THEMES, toggled(settings.disabledThemes, st.name, it)) }
                }
                Spacer(Modifier.height(12.dp))
                ResetAppearanceButton { vm.resetAppearance() }
            }
        }
    }
}

/** Pratinjau mini home screen yang memakai tema aktif, plus pemilih gaya tema. */
@Composable
private fun ThemePreviewCard(settings: LauncherSettings, apps: List<AppInfo>, onStyle: (ThemeStyle) -> Unit) {
    val glass = LocalGlass.current
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val style = effectiveStyle(settings)

    val byKey = remember(apps) { apps.associateBy { it.key } }
    val sample = remember(apps, settings.dock, settings.favorites) {
        val dock = settings.dock.mapNotNull { byKey[it] }
        val fav = settings.favorites.mapNotNull { byKey[it] }
        val pool = (fav + dock + apps).distinctBy { it.key }
        Pair(pool.take(2), (dock + pool).distinctBy { it.key }.take(4))
    }
    val time = remember {
        val f = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
        SimpleDateFormat(f, Locale.getDefault()).format(Date())
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
    ) {
        // "Wallpaper" pratinjau
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B0F1A), Color(0xFF1B2A41), Color(0xFF0B0F1A))))
                .padding(20.dp),
        ) {
            if (settings.showClock) {
                Text(
                    time,
                    style = TextStyle(color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Medium),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                sample.first.forEach { app -> AppIcon(app, 48.dp, settings.iconShape) }
                if (settings.showSearchBar) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .glass(glass, glass.r(24)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text("Cari…", color = glass.contentSecondary, modifier = Modifier.padding(start = 16.dp), fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .glass(glass, glass.r(28), strong = true)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                sample.second.forEach { app -> AppIcon(app, 40.dp, settings.iconShape) }
            }
        }
        // Pemilih gaya tema
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { menu = true }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Launcher Theme", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                    Text(style.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pilih gaya", tint = Color.White)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                ThemeStyle.entries.filter { it.name !in settings.disabledThemes }.forEach { st ->
                    DropdownMenuItem(text = { Text(st.label) }, onClick = { menu = false; onStyle(st) })
                }
            }
        }
    }
}

@Composable
fun ThemeEditorPage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("Edit tema", onBack) {
        GroupTitle("Mode")
        ChoiceChips(
            ThemeMode.entries.filter { it.name !in settings.disabledThemes },
            effectiveMode(settings), { it.label },
        ) { vm.set(Keys.THEME, it.name) }

        GroupTitle("Gaya")
        ChoiceChips(
            ThemeStyle.entries.filter { it.name !in settings.disabledThemes },
            effectiveStyle(settings), { it.label },
        ) { vm.set(Keys.THEME_STYLE, it.name) }

        GroupTitle("Warna")
        val dynamicOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (dynamicOk) {
            SwitchRow("Dynamic color", settings.dynamicColor, "Warna mengikuti wallpaper sistem") { vm.set(Keys.DYNAMIC, it) }
        }
        if (!dynamicOk || !settings.dynamicColor) {
            Text("Warna aksen", Modifier.padding(start = 8.dp, top = 8.dp), color = MaterialTheme.colorScheme.onBackground)
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentPresets.forEachIndexed { i, (_, color) ->
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                if (i == settings.accentIndex) 3.dp else 1.dp,
                                if (i == settings.accentIndex) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.3f),
                                CircleShape,
                            )
                            .clickable { vm.set(Keys.ACCENT, i) },
                    )
                }
            }
        }

        GroupTitle("Efek kaca")
        SliderRow("Transparansi kaca", settings.glassAlpha, 0.05f..0.7f, 12, { "${(it * 100).roundToInt()}%" }) {
            vm.set(Keys.GLASS_ALPHA, it)
        }
        SwitchRow(
            "Blur latar saat laci terbuka", settings.blur,
            "Android 12+, butuh dukungan perangkat. Matikan untuk hemat baterai.",
        ) { vm.set(Keys.BLUR, it) }
    }
}

@Composable
fun IconsPage(vm: LauncherViewModel, settings: LauncherSettings, apps: List<AppInfo>, onBack: () -> Unit) {
    PageScaffold("Icon appearance", onBack) {
        val sample = remember(apps) { apps.take(4) }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            sample.forEach { AppIcon(it, settings.iconSizeDp.dp, settings.iconShape) }
        }
        GroupTitle("Bentuk ikon")
        ChoiceChips(IconShape.entries, settings.iconShape, { it.label }) { vm.set(Keys.ICON_SHAPE, it.name) }
        GroupTitle("Ukuran")
        SliderRow("Ukuran ikon", settings.iconSizeDp.toFloat(), 40f..72f, 7, { "${it.roundToInt()} dp" }) {
            vm.set(Keys.ICON_SIZE, it.roundToInt())
        }
        GroupTitle("Label")
        SwitchRow("Tampilkan label ikon", settings.showLabels) { vm.set(Keys.SHOW_LABELS, it) }
        if (settings.showLabels) {
            SliderRow("Ukuran teks label", settings.labelSizeSp.toFloat(), 9f..16f, 6, { "${it.roundToInt()} sp" }) {
                vm.set(Keys.LABEL_SIZE, it.roundToInt())
            }
        }
        Hint("Adaptive icon dan bentuk dari pengaturan ini berlaku di home, dock, dan laci. Icon pack menyusul di Sprint 4.")
    }
}

@Composable
fun FontPage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("Font", onBack) {
        Hint("Memakai font bawaan sistem, jadi tidak menambah ukuran aplikasi.")
        FontChoice.entries.forEach { f ->
            val family = when (f) {
                FontChoice.DEFAULT -> FontFamily.Default
                FontChoice.SANS -> FontFamily.SansSerif
                FontChoice.SERIF -> FontFamily.Serif
                FontChoice.MONO -> FontFamily.Monospace
                FontChoice.CURSIVE -> FontFamily.Cursive
            }
            val selected = f == settings.font
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { vm.set(Keys.FONT, f.name) }
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(f.label, fontFamily = family, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text("12:46 • Senin, 9 Desember", fontFamily = family, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) Icon(Icons.Filled.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun AnimationPage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("Home animation", onBack) {
        SwitchRow(
            "Animasi transisi", settings.animations,
            "Geser laci, buka pengaturan, dan perpindahan halaman",
        ) { vm.set(Keys.ANIMATIONS, it) }
        SwitchRow(
            "Blur latar saat laci terbuka", settings.blur,
            "Efek kaca buram jendela Android 12+. Lebih berat; matikan jika HP terasa lambat.",
        ) { vm.set(Keys.BLUR, it) }
        Hint("Untuk HP RAM kecil, matikan animasi dan blur agar launcher lebih ringan dan hemat baterai.")
    }
}
