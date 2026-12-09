package com.telauncher.utils

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.telauncher.data.AppInfo

/** Semua aksi sistem memakai Intent resmi Android. */
object LauncherIntents {

    fun launchApp(context: Context, app: AppInfo): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return safeStart(context, intent, "Aplikasi tidak bisa dibuka")
    }

    fun openAppInfo(context: Context, packageName: String) = safeStart(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /** Membuka dialog uninstall bawaan sistem (pengguna tetap yang mengonfirmasi). */
    fun uninstall(context: Context, packageName: String) = safeStart(
        context,
        Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    fun webSearch(context: Context, query: String): Boolean {
        val search = Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, query)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (safeStart(context, search, null)) return true
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return safeStart(context, view)
    }

    fun systemWallpaperPicker(context: Context) = safeStart(
        context,
        Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Pilih wallpaper")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    fun homeSettings(context: Context): Boolean {
        val home = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (safeStart(context, home, null)) return true
        return safeStart(context, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        @Suppress("DEPRECATION")
        val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == context.packageName
    }

    private fun safeStart(context: Context, intent: Intent, errorMessage: String? = "Tidak ada aplikasi yang bisa menangani aksi ini"): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            errorMessage?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            false
        } catch (e: SecurityException) {
            errorMessage?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            false
        }
}
