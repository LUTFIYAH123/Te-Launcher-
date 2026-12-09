package com.telauncher.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.telauncher.BuildConfig
import com.telauncher.data.AppInfo
import com.telauncher.data.DoubleTapAction
import com.telauncher.data.IconShape
import com.telauncher.data.Keys
import com.telauncher.data.LauncherSettings
import com.telauncher.data.SortMode
import com.telauncher.data.ThemeMode
import com.telauncher.data.ThemeStyle
import com.telauncher.themes.effectiveMode
import com.telauncher.themes.effectiveStyle
import com.telauncher.launcher.DefaultLauncher
import com.telauncher.launcher.LauncherViewModel
import com.telauncher.themes.AccentPresets
import com.telauncher.utils.LauncherIntents
import kotlin.math.roundToInt

/** Pusat Kustomisasi: semua pengaturan tersimpan permanen di DataStore. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizationScreen(
    vm: LauncherViewModel,
    settings: LauncherSettings,
    apps: List<AppInfo>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(LauncherIntents.isDefaultLauncher(context)) }
    var confirmReset by remember { mutableStateOf(false) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = LauncherIntents.isDefaultLauncher(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isDefault = LauncherIntents.isDefaultLauncher(context) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pusat Kustomisasi", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item { Column {
                Section("Launcher")
                Text(
                    if (isDefault) "TE Launcher adalah aplikasi Home default ✓" else "TE Launcher belum menjadi aplikasi Home default",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!isDefault) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        val intent = DefaultLauncher.roleRequestIntent(context)
                        if (intent != null) roleLauncher.launch(intent) else LauncherIntents.homeSettings(context)
                    }) { Text("Jadikan launcher default") }
                }
            } }

            item { Column {
                Section("Wallpaper")
                FilledTonalButton(onClick = { vm.openWallpaper() }) { Text("Ganti wallpaper") }
                Hint("Galeri (Photo Picker), gradient bawaan, crop, blur; untuk layar Home dan/atau Kunci.")
            } }

            item { Column {
                Section("Tema")
                Text("Mode", style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    ThemeMode.entries.filter { it.name !in settings.disabledThemes },
                    effectiveMode(settings), { it.label },
                ) { vm.set(Keys.THEME, it.name) }
                Text("Gaya", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                ChoiceChips(
                    ThemeStyle.entries.filter { it.name !in settings.disabledThemes },
                    effectiveStyle(settings), { it.label },
                ) { vm.set(Keys.THEME_STYLE, it.name) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SwitchRow("Dynamic color (warna dari wallpaper)", settings.dynamicColor) { vm.set(Keys.DYNAMIC, it) }
                }
                if (!settings.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Text("Warna aksen", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                    ChoiceChips(AccentPresets.indices.toList(), settings.accentIndex, { AccentPresets[it].first }) {
                        vm.set(Keys.ACCENT, it)
                    }
                }
            } }

            item { Column {
                Section("Kelola tema")
                Hint("Matikan tema yang tidak ingin muncul. Minimal satu mode dan satu gaya harus aktif.")
                ThemeMode.entries.forEach { m ->
                    val on = m.name !in settings.disabledThemes
                    val lastMode = on && ThemeMode.entries.count { it.name !in settings.disabledThemes } <= 1
                    SwitchRow("Mode ${m.label}", on) { if (!lastMode || it) vm.set(Keys.DISABLED_THEMES, toggled(settings.disabledThemes, m.name, it)) }
                }
                ThemeStyle.entries.forEach { st ->
                    val on = st.name !in settings.disabledThemes
                    val lastStyle = on && ThemeStyle.entries.count { it.name !in settings.disabledThemes } <= 1
                    SwitchRow("Gaya ${st.label}", on) { if (!lastStyle || it) vm.set(Keys.DISABLED_THEMES, toggled(settings.disabledThemes, st.name, it)) }
                }
            } }

            item { Column {
                Section("Efek kaca")
                SliderRow("Transparansi kaca", settings.glassAlpha, 0.05f..0.7f, 12, { "${(it * 100).roundToInt()}%" }) {
                    vm.set(Keys.GLASS_ALPHA, it)
                }
                SwitchRow("Blur latar saat laci terbuka", settings.blur) { vm.set(Keys.BLUR, it) }
                Hint("Blur memakai fitur jendela Android 12+ dan hanya aktif jika didukung perangkat. Matikan untuk menghemat baterai.")
                SwitchRow("Animasi transisi", settings.animations) { vm.set(Keys.ANIMATIONS, it) }
            } }

            item { Column {
                Section("Ikon")
                ChoiceChips(IconShape.entries, settings.iconShape, { it.label }) { vm.set(Keys.ICON_SHAPE, it.name) }
                SliderRow("Ukuran ikon", settings.iconSizeDp.toFloat(), 40f..72f, 7, { "${it.roundToInt()} dp" }) {
                    vm.set(Keys.ICON_SIZE, it.roundToInt())
                }
                SwitchRow("Tampilkan label ikon", settings.showLabels) { vm.set(Keys.SHOW_LABELS, it) }
                if (settings.showLabels) {
                    SliderRow("Ukuran teks label", settings.labelSizeSp.toFloat(), 9f..16f, 6, { "${it.roundToInt()} sp" }) {
                        vm.set(Keys.LABEL_SIZE, it.roundToInt())
                    }
                }
            } }

            item { Column {
                Section("Grid & laci aplikasi")
                SliderRow("Jumlah kolom", settings.columns.toFloat(), 3f..6f, 2, { "${it.roundToInt()}" }) {
                    vm.set(Keys.COLUMNS, it.roundToInt())
                }
                Text("Urutan laci", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                ChoiceChips(SortMode.entries, settings.sortMode, { it.label }) { vm.set(Keys.SORT, it.name) }
                Text("Tata letak laci", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                ChoiceChips(listOf(true, false), settings.drawerGrid, { if (it) "Grid" else "Daftar" }) {
                    vm.set(Keys.DRAWER_GRID, it)
                }
            } }

            item { Column {
                Section("Home screen")
                SwitchRow("Jam", settings.showClock) { vm.set(Keys.SHOW_CLOCK, it) }
                SwitchRow("Tanggal & hari", settings.showDate) { vm.set(Keys.SHOW_DATE, it) }
                SwitchRow("Search bar", settings.showSearchBar) { vm.set(Keys.SEARCH_BAR, it) }
                SwitchRow("Saran aplikasi (dihitung lokal)", settings.showSuggestions) { vm.set(Keys.SUGGESTIONS, it) }
            } }

            item { Column {
                Section("Gesture")
                Hint("Geser ke atas: laci aplikasi • Geser ke bawah: pencarian • Tekan lama area kosong: kustomisasi")
                Text("Ketuk dua kali", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                ChoiceChips(DoubleTapAction.entries, settings.doubleTap, { it.label }) { vm.set(Keys.DOUBLE_TAP, it.name) }
            } }

            item { Column {
                Section("Aplikasi tersembunyi")
                val hiddenApps = apps.filter { it.key in settings.hidden }
                if (hiddenApps.isEmpty()) {
                    Hint("Tidak ada. Tekan lama ikon di laci → Sembunyikan.")
                }
            } }
            items(apps.filter { it.key in settings.hidden }.size) { i ->
                val app = apps.filter { it.key in settings.hidden }[i]
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.unhide(app.key) }) { Text("Tampilkan") }
                }
            }

            item { Column {
                Section("Privasi & data")
                Hint("Tidak ada akun, analytics, atau data yang dikirim ke server. Semua tersimpan di perangkat ini.")
                FilledTonalButton(onClick = { vm.clearUsageHistory() }) { Text("Hapus riwayat penggunaan") }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = { confirmReset = true }) { Text("Reset pengaturan tampilan") }
                Spacer(Modifier.height(24.dp))
                Text(
                    "TE Launcher ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(32.dp))
            } }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset tampilan?") },
            text = { Text("Tema, ikon, grid, dan efek kembali ke default. Aplikasi di home, dock, dan yang disembunyikan tetap.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; vm.resetAppearance() }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Batal") } },
        )
    }
}

private fun toggled(set: Set<String>, name: String, enabled: Boolean): Set<String> =
    if (enabled) set - name else set + name

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(20.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    HorizontalDivider(Modifier.padding(top = 6.dp, bottom = 8.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    // Nilai lokal saat digeser; disimpan ke DataStore hanya saat jari dilepas (hemat I/O).
    var current by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(format(current), style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = current,
            onValueChange = { current = it },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = { onCommit(current) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                shape = RoundedCornerShape(50),
            )
        }
    }
}
