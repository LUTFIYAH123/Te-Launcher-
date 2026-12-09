package com.telauncher.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telauncher.BuildConfig
import com.telauncher.data.AppInfo
import com.telauncher.data.LauncherSettings
import com.telauncher.launcher.DefaultLauncher
import com.telauncher.launcher.LauncherViewModel
import com.telauncher.utils.LauncherIntents

/** Pusat Pengaturan bertingkat. Halaman aktif disimpan di ViewModel agar Back berjalan benar. */
@Composable
fun CustomizationScreen(
    vm: LauncherViewModel,
    settings: LauncherSettings,
    apps: List<AppInfo>,
    onBack: () -> Unit,
) {
    val page by vm.page.collectAsStateWithLifecycle()
    val back = { vm.settingsBack() }

    Crossfade(
        targetState = page,
        animationSpec = tween(if (settings.animations) 160 else 0),
        label = "settingsPage",
    ) { p ->
        when (p) {
            SettingsPage.MAIN -> MainPage(vm, onBack)
            SettingsPage.APPEARANCE -> AppearancePage(vm, settings, apps, back)
            SettingsPage.THEME_EDITOR -> ThemeEditorPage(vm, settings, back)
            SettingsPage.ICONS -> IconsPage(vm, settings, apps, back)
            SettingsPage.FONT -> FontPage(vm, settings, back)
            SettingsPage.ANIMATION -> AnimationPage(vm, settings, back)
            SettingsPage.GESTURES -> GesturesPage(vm, settings, back)
            SettingsPage.BACKUP -> BackupPage(vm, back)
            SettingsPage.HOME -> HomePage(vm, settings, back)
            SettingsPage.DRAWER -> DrawerPage(vm, settings, back)
            SettingsPage.HIDDEN -> HiddenAppsPage(vm, settings, apps, back)
            SettingsPage.PRIVACY -> PrivacyPage(vm, back)
        }
    }
}

@Composable
private fun MainPage(vm: LauncherViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(LauncherIntents.isDefaultLauncher(context)) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = LauncherIntents.isDefaultLauncher(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isDefault = LauncherIntents.isDefaultLauncher(context) }

    PageScaffold("Pengaturan", onBack) {
        SettingsRow(Icons.Filled.Home, Color(0xFF66BB6A), "Latar", "Wallpaper galeri, gradient, crop, blur") { vm.openWallpaper() }
        SettingsRow(Icons.Filled.Edit, Color(0xFFFFB74D), "Global appearance", "Tema, ikon, font, animasi") { vm.openPage(SettingsPage.APPEARANCE) }
        SettingsRow(Icons.Filled.KeyboardArrowUp, Color(0xFFEF5350), "Gerak-isyarat", "Geser, ketuk dua kali, tekan lama") { vm.openPage(SettingsPage.GESTURES) }
        SettingsRow(Icons.Filled.Share, Color(0xFF4DD0E1), "Backup", "Simpan & pulihkan pengaturan") { vm.openPage(SettingsPage.BACKUP) }

        SectionLabel("Halaman")
        SettingsRow(Icons.Filled.Home, Color(0xFF64B5F6), "Home screen", "Jam, search bar, saran, kolom") { vm.openPage(SettingsPage.HOME) }
        SettingsRow(Icons.Filled.Menu, Color(0xFF64B5F6), "App drawer", "Tata letak, urutan, aplikasi tersembunyi") { vm.openPage(SettingsPage.DRAWER) }

        SectionLabel("Lain-lain")
        SettingsRow(
            Icons.Filled.Check, Color(0xFF9575CD), "Launcher default",
            if (isDefault) "TE Launcher sudah menjadi launcher default" else "Ketuk untuk menjadikan launcher default",
        ) {
            if (!isDefault) {
                val intent = DefaultLauncher.roleRequestIntent(context)
                if (intent != null) roleLauncher.launch(intent) else LauncherIntents.homeSettings(context)
            }
        }
        SettingsRow(Icons.Filled.Settings, Color(0xFF90A4AE), "Keamanan dan privasi", "Riwayat, reset") { vm.openPage(SettingsPage.PRIVACY) }
        Hint("TE Launcher ${BuildConfig.VERSION_NAME}")
    }
}
