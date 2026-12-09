package com.telauncher.launcher

import android.app.Application
import android.os.Build
import android.widget.Toast
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.telauncher.data.AppInfo
import com.telauncher.data.AppRepository
import com.telauncher.data.Keys
import com.telauncher.data.LauncherSettings
import com.telauncher.data.SettingsStore
import com.telauncher.data.joinLines
import com.telauncher.data.toLines
import com.telauncher.data.toUsageMap
import com.telauncher.data.toUsageString
import com.telauncher.settings.SettingsPage
import com.telauncher.utils.LauncherIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.Uri
import com.telauncher.wallpaper.WallpaperColorWatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen { HOME, DRAWER, SETTINGS, WALLPAPER }

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val repo = AppRepository(application)
    private val store = SettingsStore(application)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    val settings: StateFlow<LauncherSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** true jika drawer dibuka dari gesture/search bar, sehingga kolom pencarian langsung fokus. */
    private val _page = MutableStateFlow(SettingsPage.MAIN)
    val page: StateFlow<SettingsPage> = _page.asStateFlow()

    private val _focusSearch = MutableStateFlow(false)
    val focusSearch: StateFlow<Boolean> = _focusSearch.asStateFlow()

    private val _wallpaperDarkText = MutableStateFlow(false)
    val wallpaperDarkText: StateFlow<Boolean> = _wallpaperDarkText.asStateFlow()

    private var colorWatcher: Any? = null
    private var refreshJob: Job? = null

    init {
        refreshApps()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            colorWatcher = WallpaperColorWatcher(application) { _wallpaperDarkText.value = it }.also { it.start() }
        }
    }

    fun refreshApps() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val list = repo.loadApps()
            _apps.value = list
            initDefaultDockIfNeeded(list)
        }
    }

    fun onPackagesChanged() {
        repo.clearIconCache()
        refreshApps()
    }

    private suspend fun initDefaultDockIfNeeded(list: List<AppInfo>) {
        if (list.isEmpty() || store.isDockInitialized()) return
        val keys = repo.defaultDockPackages()
            .mapNotNull { pkg -> list.firstOrNull { it.packageName == pkg }?.key }
            .distinct()
            .take(MAX_DOCK)
        store.edit {
            it[Keys.DOCK] = keys.joinLines()
            it[Keys.DOCK_INIT] = true
        }
    }

    // ---------- Navigasi ----------
    fun openDrawer(focusSearch: Boolean = false) {
        _focusSearch.value = focusSearch
        _screen.value = Screen.DRAWER
    }

    fun openSettings() { _screen.value = Screen.SETTINGS }
    fun openPage(p: SettingsPage) { _page.value = p }

    /** Back di Pengaturan: naik satu level; dari menu utama kembali ke home. */
    fun settingsBack() {
        val parent = _page.value.parent
        if (parent == null) goHome() else _page.value = parent
    }
    fun openWallpaper() { _screen.value = Screen.WALLPAPER }
    fun goHome() { _screen.value = Screen.HOME; _page.value = SettingsPage.MAIN }

    /** Tombol Home ditekan saat launcher sudah di depan. */
    fun onHomePressed() = goHome()

    /** Launcher masuk background (mis. membuka aplikasi): tutup laci agar kembali ke home. */
    fun onStopped() {
        if (_screen.value == Screen.DRAWER) goHome()
    }

    // ---------- Aksi aplikasi ----------
    fun launch(app: AppInfo) {
        if (LauncherIntents.launchApp(getApplication(), app)) recordLaunch(app)
    }

    private fun recordLaunch(app: AppInfo) = viewModelScope.launch {
        store.edit { p ->
            val usage = p[Keys.USAGE].toUsageMap().toMutableMap()
            usage[app.key] = (usage[app.key] ?: 0) + 1
            p[Keys.USAGE] = usage.toUsageString()
            val recent = listOf(app.key) + (p[Keys.RECENT].toLines() - app.key)
            p[Keys.RECENT] = recent.take(MAX_RECENT).joinLines()
        }
    }

    fun toggleFavorite(app: AppInfo) = viewModelScope.launch {
        store.edit { p ->
            val list = p[Keys.FAVORITES].toLines()
            p[Keys.FAVORITES] = (if (app.key in list) list - app.key else list + app.key).joinLines()
        }
    }

    fun toggleDock(app: AppInfo) = viewModelScope.launch {
        var full = false
        store.edit { p ->
            val list = p[Keys.DOCK].toLines()
            p[Keys.DOCK] = when {
                app.key in list -> (list - app.key).joinLines()
                list.size >= MAX_DOCK -> { full = true; list.joinLines() }
                else -> (list + app.key).joinLines()
            }
        }
        if (full) toast("Dock penuh (maksimal $MAX_DOCK aplikasi)")
    }

    fun toggleHidden(app: AppInfo) = viewModelScope.launch {
        store.edit { p ->
            val set = p[Keys.HIDDEN] ?: emptySet()
            p[Keys.HIDDEN] = if (app.key in set) set - app.key else set + app.key
        }
    }

    fun unhide(key: String) = viewModelScope.launch {
        store.edit { p -> p[Keys.HIDDEN] = (p[Keys.HIDDEN] ?: emptySet()) - key }
    }

    fun clearUsageHistory() = viewModelScope.launch {
        store.edit { p ->
            p.remove(Keys.USAGE)
            p.remove(Keys.RECENT)
        }
        toast("Riwayat penggunaan dihapus")
    }

    fun openAppInfo(app: AppInfo) = LauncherIntents.openAppInfo(getApplication(), app.packageName)
    fun uninstall(app: AppInfo) = LauncherIntents.uninstall(getApplication(), app.packageName)
    fun webSearch(query: String) = LauncherIntents.webSearch(getApplication(), query)

    // ---------- Pengaturan ----------
    fun <T> set(key: Preferences.Key<T>, value: T) = viewModelScope.launch {
        store.edit { it[key] = value }
    }

    fun resetAppearance() = viewModelScope.launch {
        store.resetAppearance()
        toast("Pengaturan tampilan dikembalikan ke default")
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val json = store.exportJson()
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
        }
        toast(if (ok) "Backup disimpan" else "Backup gagal")
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                require(bytes.size < 2_000_000)
                store.importJson(String(bytes, Charsets.UTF_8))
            }.getOrDefault(false)
        }
        toast(if (ok) "Pengaturan dipulihkan" else "File backup tidak valid")
    }

    private fun toast(msg: String) =
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()

    override fun onCleared() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            (colorWatcher as? WallpaperColorWatcher)?.stop()
        }
        super.onCleared()
    }

    companion object {
        const val MAX_DOCK = 5
        const val MAX_RECENT = 12
    }
}
