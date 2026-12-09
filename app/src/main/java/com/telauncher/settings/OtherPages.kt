package com.telauncher.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.telauncher.BuildConfig
import com.telauncher.data.AppInfo
import com.telauncher.data.DoubleTapAction
import com.telauncher.data.Keys
import com.telauncher.data.LauncherSettings
import com.telauncher.data.SortMode
import com.telauncher.launcher.LauncherViewModel
import kotlin.math.roundToInt

@Composable
fun GesturesPage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("Gerak-isyarat", onBack) {
        SwitchRow("Geser ke atas", settings.swipeUp, "Membuka laci aplikasi") { vm.set(Keys.SWIPE_UP, it) }
        SwitchRow("Geser ke bawah", settings.swipeDown, "Membuka pencarian") { vm.set(Keys.SWIPE_DOWN, it) }
        Hint("Tekan lama area kosong di home: membuka Pengaturan (selalu aktif agar kamu tidak terkunci dari Pengaturan).")
        GroupTitle("Ketuk dua kali")
        ChoiceChips(DoubleTapAction.entries, settings.doubleTap, { it.label }) { vm.set(Keys.DOUBLE_TAP, it.name) }
        Hint("Gesture tidak mengganggu ikon: ikon hanya memakai ketuk dan tekan lama.")
    }
}

@Composable
fun BackupPage(vm: LauncherViewModel, onBack: () -> Unit) {
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
    PageScaffold("Backup", onBack) {
        Hint("Menyimpan semua pengaturan, aplikasi di home & dock, favorit, dan aplikasi tersembunyi ke satu file di tempat pilihanmu. Tidak ada data yang dikirim ke server.")
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { export.launch("te-launcher-backup.json") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) { Text("Simpan backup") }
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(
            onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) { Text("Pulihkan dari file") }
        Hint("Memulihkan akan menimpa pengaturan saat ini.")
    }
}

@Composable
fun HomePage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("Home screen", onBack) {
        SwitchRow("Jam", settings.showClock) { vm.set(Keys.SHOW_CLOCK, it) }
        SwitchRow("Tanggal & hari", settings.showDate) { vm.set(Keys.SHOW_DATE, it) }
        SwitchRow("Search bar", settings.showSearchBar) { vm.set(Keys.SEARCH_BAR, it) }
        SwitchRow(
            "Saran aplikasi", settings.showSuggestions,
            "Dihitung di perangkat dari aplikasi yang sering kamu buka",
        ) { vm.set(Keys.SUGGESTIONS, it) }
        GroupTitle("Grid")
        SliderRow("Jumlah kolom", settings.columns.toFloat(), 3f..6f, 2, { "${it.roundToInt()}" }) {
            vm.set(Keys.COLUMNS, it.roundToInt())
        }
        Hint("Tekan lama ikon di laci → \"Tambah ke home\" atau \"Tambah ke dock\".")
    }
}

@Composable
fun DrawerPage(vm: LauncherViewModel, settings: LauncherSettings, onBack: () -> Unit) {
    PageScaffold("App drawer", onBack) {
        GroupTitle("Tata letak")
        ChoiceChips(listOf(true, false), settings.drawerGrid, { if (it) "Grid" else "Daftar" }) { vm.set(Keys.DRAWER_GRID, it) }
        SliderRow("Jumlah kolom (grid)", settings.columns.toFloat(), 3f..6f, 2, { "${it.roundToInt()}" }) {
            vm.set(Keys.COLUMNS, it.roundToInt())
        }
        GroupTitle("Urutan")
        ChoiceChips(SortMode.entries, settings.sortMode, { it.label }) { vm.set(Keys.SORT, it.name) }
        SectionLabel("Lainnya")
        SettingsRow(
            Icons.Filled.Settings, Color(0xFF64B5F6),
            "Aplikasi tersembunyi", "${settings.hidden.size} aplikasi",
        ) { vm.openPage(SettingsPage.HIDDEN) }
    }
}

@Composable
fun HiddenAppsPage(vm: LauncherViewModel, settings: LauncherSettings, apps: List<AppInfo>, onBack: () -> Unit) {
    PageScaffold("Aplikasi tersembunyi", onBack) {
        val hidden = apps.filter { it.key in settings.hidden }
        if (hidden.isEmpty()) {
            Hint("Tidak ada. Tekan lama ikon di laci → Sembunyikan.")
        }
        hidden.forEach { app ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(app.label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
                TextButton(onClick = { vm.unhide(app.key) }) { Text("Tampilkan") }
            }
        }
    }
}

@Composable
fun PrivacyPage(vm: LauncherViewModel, onBack: () -> Unit) {
    PageScaffold("Keamanan dan privasi", onBack) {
        Hint("Tanpa akun, tanpa analytics, tanpa iklan. Semua data tersimpan hanya di perangkat ini dan semua fitur dasar bekerja offline.")
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = { vm.clearUsageHistory() }, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text("Hapus riwayat penggunaan")
        }
        Hint("Menghapus data yang dipakai untuk saran aplikasi, urutan penggunaan, dan \"Terbaru\".")
        Spacer(Modifier.height(16.dp))
        ResetAppearanceButton { vm.resetAppearance() }
        Spacer(Modifier.height(24.dp))
        Text(
            "TE Launcher ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
