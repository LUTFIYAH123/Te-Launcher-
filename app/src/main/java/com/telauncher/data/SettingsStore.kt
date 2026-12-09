package com.telauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

enum class ThemeMode(val label: String) { SYSTEM("Otomatis"), LIGHT("Terang"), DARK("Gelap"), AMOLED("AMOLED") }
enum class ThemeStyle(val label: String) { LIQUID("Liquid Glass"), IOS("iOS"), MINIMAL("Minimalis") }
enum class FontChoice(val label: String) { DEFAULT("Default"), SANS("Sans Serif"), SERIF("Serif"), MONO("Monospace"), CURSIVE("Cursive") }
enum class IconShape(val label: String) { ORIGINAL("Asli"), SQUIRCLE("Squircle"), ROUNDED("Rounded"), CIRCLE("Lingkaran") }
enum class SortMode(val label: String) { NAME("Nama"), USAGE("Penggunaan") }
enum class DoubleTapAction(val label: String) {
    NONE("Tidak ada"), OPEN_DRAWER("Laci aplikasi"), OPEN_SEARCH("Pencarian"), OPEN_SETTINGS("Kustomisasi")
}

/** Seluruh pengaturan launcher. Disimpan lokal di DataStore, tidak pernah dikirim ke server. */
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.LIQUID,
    val disabledThemes: Set<String> = emptySet(),
    val font: FontChoice = FontChoice.DEFAULT,
    val swipeUp: Boolean = true,
    val swipeDown: Boolean = true,
    val longPress: Boolean = true,
    val dynamicColor: Boolean = true,
    val accentIndex: Int = 0,
    val glassAlpha: Float = 0.30f,
    val blur: Boolean = false,
    val columns: Int = 4,
    val iconSizeDp: Int = 56,
    val showLabels: Boolean = true,
    val labelSizeSp: Int = 12,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val sortMode: SortMode = SortMode.NAME,
    val drawerGrid: Boolean = true,
    val showSuggestions: Boolean = true,
    val showSearchBar: Boolean = true,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val animations: Boolean = true,
    val doubleTap: DoubleTapAction = DoubleTapAction.NONE,
    val hidden: Set<String> = emptySet(),
    val favorites: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val usage: Map<String, Int> = emptyMap(),
    val recent: List<String> = emptyList(),
)

object Keys {
    val THEME = stringPreferencesKey("theme_mode")
    val THEME_STYLE = stringPreferencesKey("theme_style")
    val DISABLED_THEMES = stringSetPreferencesKey("disabled_themes")
    val FONT = stringPreferencesKey("font")
    val SWIPE_UP = booleanPreferencesKey("swipe_up")
    val SWIPE_DOWN = booleanPreferencesKey("swipe_down")
    val LONG_PRESS = booleanPreferencesKey("long_press")
    val DYNAMIC = booleanPreferencesKey("dynamic_color")
    val ACCENT = intPreferencesKey("accent_index")
    val GLASS_ALPHA = floatPreferencesKey("glass_alpha")
    val BLUR = booleanPreferencesKey("blur")
    val COLUMNS = intPreferencesKey("columns")
    val ICON_SIZE = intPreferencesKey("icon_size")
    val SHOW_LABELS = booleanPreferencesKey("show_labels")
    val LABEL_SIZE = intPreferencesKey("label_size")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val SORT = stringPreferencesKey("sort_mode")
    val DRAWER_GRID = booleanPreferencesKey("drawer_grid")
    val SUGGESTIONS = booleanPreferencesKey("suggestions")
    val SEARCH_BAR = booleanPreferencesKey("search_bar")
    val SHOW_CLOCK = booleanPreferencesKey("show_clock")
    val SHOW_DATE = booleanPreferencesKey("show_date")
    val ANIMATIONS = booleanPreferencesKey("animations")
    val DOUBLE_TAP = stringPreferencesKey("double_tap")
    val HIDDEN = stringSetPreferencesKey("hidden_apps")
    val FAVORITES = stringPreferencesKey("favorites")
    val DOCK = stringPreferencesKey("dock")
    val DOCK_INIT = booleanPreferencesKey("dock_initialized")
    val USAGE = stringPreferencesKey("usage")
    val RECENT = stringPreferencesKey("recent")

    /** Kunci tata letak yang dipertahankan saat "Reset tampilan". */
    val LAYOUT_KEYS: Set<Preferences.Key<*>> = setOf(HIDDEN, FAVORITES, DOCK, DOCK_INIT, USAGE, RECENT)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "te_settings")

internal fun String?.toLines(): List<String> =
    this?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

internal fun List<String>.joinLines(): String = joinToString("\n")

internal fun String?.toUsageMap(): Map<String, Int> = toLines().mapNotNull { line ->
    val i = line.lastIndexOf('\t')
    if (i <= 0) null else line.substring(0, i) to (line.substring(i + 1).toIntOrNull() ?: 0)
}.toMap()

internal fun Map<String, Int>.toUsageString(): String =
    entries.joinToString("\n") { "${it.key}\t${it.value}" }

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    if (this == null) default else runCatching { enumValueOf<T>(this) }.getOrDefault(default)

class SettingsStore(context: Context) {
    private val ds = context.applicationContext.dataStore

    val settings: Flow<LauncherSettings> = ds.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val d = LauncherSettings()
            LauncherSettings(
                themeMode = p[Keys.THEME].toEnum(d.themeMode),
                themeStyle = p[Keys.THEME_STYLE].toEnum(d.themeStyle),
                disabledThemes = p[Keys.DISABLED_THEMES] ?: emptySet(),
                font = p[Keys.FONT].toEnum(d.font),
                swipeUp = p[Keys.SWIPE_UP] ?: d.swipeUp,
                swipeDown = p[Keys.SWIPE_DOWN] ?: d.swipeDown,
                longPress = p[Keys.LONG_PRESS] ?: d.longPress,
                dynamicColor = p[Keys.DYNAMIC] ?: d.dynamicColor,
                accentIndex = p[Keys.ACCENT] ?: d.accentIndex,
                glassAlpha = p[Keys.GLASS_ALPHA] ?: d.glassAlpha,
                blur = p[Keys.BLUR] ?: d.blur,
                columns = (p[Keys.COLUMNS] ?: d.columns).coerceIn(3, 6),
                iconSizeDp = (p[Keys.ICON_SIZE] ?: d.iconSizeDp).coerceIn(40, 72),
                showLabels = p[Keys.SHOW_LABELS] ?: d.showLabels,
                labelSizeSp = (p[Keys.LABEL_SIZE] ?: d.labelSizeSp).coerceIn(9, 16),
                iconShape = p[Keys.ICON_SHAPE].toEnum(d.iconShape),
                sortMode = p[Keys.SORT].toEnum(d.sortMode),
                drawerGrid = p[Keys.DRAWER_GRID] ?: d.drawerGrid,
                showSuggestions = p[Keys.SUGGESTIONS] ?: d.showSuggestions,
                showSearchBar = p[Keys.SEARCH_BAR] ?: d.showSearchBar,
                showClock = p[Keys.SHOW_CLOCK] ?: d.showClock,
                showDate = p[Keys.SHOW_DATE] ?: d.showDate,
                animations = p[Keys.ANIMATIONS] ?: d.animations,
                doubleTap = p[Keys.DOUBLE_TAP].toEnum(d.doubleTap),
                hidden = p[Keys.HIDDEN] ?: emptySet(),
                favorites = p[Keys.FAVORITES].toLines(),
                dock = p[Keys.DOCK].toLines(),
                usage = p[Keys.USAGE].toUsageMap(),
                recent = p[Keys.RECENT].toLines(),
            )
        }

    suspend fun edit(block: (MutablePreferences) -> Unit) {
        ds.edit { block(it) }
    }

    suspend fun isDockInitialized(): Boolean {
        return ds.data.first()[Keys.DOCK_INIT] == true
    }

    /** Ekspor seluruh pengaturan ke JSON (disimpan pengguna ke file pilihannya sendiri). */
    suspend fun exportJson(): String {
        val p = ds.data.first()
        val arr = JSONArray()
        p.asMap().forEach { (k, v) ->
            val o = JSONObject().put("k", k.name)
            when (v) {
                is String -> o.put("t", "s").put("v", v)
                is Boolean -> o.put("t", "b").put("v", v)
                is Int -> o.put("t", "i").put("v", v)
                is Float -> o.put("t", "f").put("v", v.toDouble())
                is Set<*> -> o.put("t", "ss").put("v", JSONArray(v.map { it.toString() }))
                else -> return@forEach
            }
            arr.put(o)
        }
        return JSONObject().put("app", "TELauncher").put("version", 1).put("prefs", arr).toString()
    }

    /** Impor pengaturan dari JSON hasil ekspor. Gagal = tidak ada yang berubah. */
    suspend fun importJson(json: String): Boolean = runCatching {
        val root = JSONObject(json)
        require(root.optString("app") == "TELauncher")
        val arr = root.getJSONArray("prefs")
        ds.edit { p ->
            p.clear()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.getString("k")
                when (o.getString("t")) {
                    "s" -> p[stringPreferencesKey(name)] = o.getString("v")
                    "b" -> p[booleanPreferencesKey(name)] = o.getBoolean("v")
                    "i" -> p[intPreferencesKey(name)] = o.getInt("v")
                    "f" -> p[floatPreferencesKey(name)] = o.getDouble("v").toFloat()
                    "ss" -> {
                        val a = o.getJSONArray("v")
                        p[stringSetPreferencesKey(name)] = (0 until a.length()).map { a.getString(it) }.toSet()
                    }
                }
            }
        }
        true
    }.getOrDefault(false)

    /** Mengembalikan semua pengaturan tampilan ke default, tata letak aplikasi tetap. */
    suspend fun resetAppearance() {
        ds.edit { p ->
            val toRemove = p.asMap().keys.filter { it !in Keys.LAYOUT_KEYS }
            @Suppress("UNCHECKED_CAST")
            toRemove.forEach { p.remove(it as Preferences.Key<Any>) }
        }
    }
}
