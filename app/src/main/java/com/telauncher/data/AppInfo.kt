package com.telauncher.data

import android.content.pm.ApplicationInfo

/** Kategori aplikasi untuk pengelompokan otomatis di laci aplikasi. */
enum class AppCategory(val label: String) {
    SOCIAL("Sosial & Chat"),
    GAME("Game"),
    VIDEO("Video"),
    AUDIO("Musik & Audio"),
    IMAGE("Foto & Kamera"),
    NEWS("Berita & Bacaan"),
    MAPS("Peta & Transportasi"),
    FINANCE("Keuangan & Belanja"),
    PRODUCTIVITY("Produktivitas"),
    TOOLS("Utilitas & Sistem"),
    OTHER("Lainnya"),
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystem: Boolean,
) {
    /** Kunci unik dan stabil untuk menyimpan favorit, dock, dsb. */
    val key: String get() = "$packageName/$activityName"
}

/**
 * Kategorisasi pintar, 100% offline:
 * 1) memakai kategori resmi yang dideklarasikan aplikasi (ApplicationInfo.category, API 26+),
 * 2) jika tidak ada, mencocokkan kata kunci pada nama paket dan label.
 */
object AppCategorizer {
    private val rules: List<Pair<AppCategory, List<String>>> = listOf(
        AppCategory.SOCIAL to listOf(
            "whatsapp", "telegram", "instagram", "facebook", "messenger", "twitter", "tiktok",
            "jp.naver.line", "discord", "snapchat", "signal", "threads", "linkedin", "messaging", "mms",
        ),
        AppCategory.VIDEO to listOf("youtube", "netflix", "video", "vidio", "iqiyi", "wetv", "viu", "vlc", "mxtech"),
        AppCategory.AUDIO to listOf("spotify", "music", "joox", "resso", "podcast", "soundcloud", "radio"),
        AppCategory.IMAGE to listOf("camera", "gallery", "photo", "snapseed", "picsart", "capcut", "lightroom", "canva"),
        AppCategory.MAPS to listOf("maps", "gojek", "grab", "maxim", "waze", "traveloka", "tiket", "krl"),
        AppCategory.FINANCE to listOf(
            "bank", "bca", "bri", "bni", "mandiri", "dana", "ovo", "gopay", "shopee", "tokopedia",
            "lazada", "bukalapak", "blibli", "jenius", "seabank", "wallet",
        ),
        AppCategory.NEWS to listOf("news", "detik", "kompas", "berita", "reader", "kindle", "wattpad", "quran"),
        AppCategory.PRODUCTIVITY to listOf(
            "docs", "sheets", "slides", "office", "word", "excel", "drive", "calendar", "notes", "keep",
            "gmail", "mail", "outlook", "zoom", "meet", "teams", "classroom", "calculator", "deskclock",
            "contacts", "dialer", "files",
        ),
        AppCategory.GAME to listOf("game", "moonton", "pubg", "freefire", "supercell", "roblox", "minecraft"),
        AppCategory.TOOLS to listOf(
            "settings", "browser", "chrome", "firefox", "opera", "vpn", "cleaner", "vending", "store", "android",
        ),
    )

    fun categorize(packageName: String, label: String, systemCategory: Int): AppCategory {
        fromSystem(systemCategory)?.let { return it }
        val haystack = "$packageName $label".lowercase()
        return rules.firstOrNull { (_, words) -> words.any { haystack.contains(it) } }?.first
            ?: AppCategory.OTHER
    }

    private fun fromSystem(category: Int): AppCategory? = when (category) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.GAME
        ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
        ApplicationInfo.CATEGORY_VIDEO -> AppCategory.VIDEO
        ApplicationInfo.CATEGORY_IMAGE -> AppCategory.IMAGE
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
        ApplicationInfo.CATEGORY_MAPS -> AppCategory.MAPS
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
        else -> null
    }
}
