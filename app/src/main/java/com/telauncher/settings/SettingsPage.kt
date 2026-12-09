package com.telauncher.settings

/** Halaman di Pusat Pengaturan. [parent] = halaman tujuan saat tombol Kembali. */
enum class SettingsPage(val parent: SettingsPage?) {
    MAIN(null),
    APPEARANCE(MAIN),
    THEME_EDITOR(APPEARANCE),
    ICONS(APPEARANCE),
    FONT(APPEARANCE),
    ANIMATION(APPEARANCE),
    GESTURES(MAIN),
    BACKUP(MAIN),
    HOME(MAIN),
    DRAWER(MAIN),
    HIDDEN(DRAWER),
    PRIVACY(MAIN),
}
