package com.telauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

/**
 * Sumber daftar aplikasi terinstal (PackageManager resmi) dan cache ikon.
 * Ikon dimuat malas (hanya yang tampil di layar) dan dibatasi ~12 MB agar ramah HP RAM 4 GB.
 */
class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    private val iconCache = object : LruCache<String, ImageBitmap>(ICON_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        resolved.asSequence()
            .filter { it.activityInfo.packageName != appContext.packageName }
            .map { ri ->
                val ai = ri.activityInfo
                val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.packageName }
                val appInfo = ai.applicationInfo
                AppInfo(
                    packageName = ai.packageName,
                    activityName = ai.name,
                    label = label,
                    category = AppCategorizer.categorize(ai.packageName, label, appInfo.category),
                    isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun cachedIcon(app: AppInfo, sizePx: Int): ImageBitmap? = iconCache.get(cacheKey(app, sizePx))

    /** Maksimal 2 thread untuk decode ikon: mencegah lonjakan CPU saat laci dibuka. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val iconDispatcher = Dispatchers.IO.limitedParallelism(2)

    suspend fun loadIcon(app: AppInfo, sizePx: Int): ImageBitmap? = withContext(iconDispatcher) {
        val key = cacheKey(app, sizePx)
        iconCache.get(key)?.let { return@withContext it }
        runCatching {
            val drawable = pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
            drawable.toBitmap(sizePx, sizePx).asImageBitmap().also { iconCache.put(key, it) }
        }.getOrNull()
    }

    fun clearIconCache() = iconCache.evictAll()

    /** Paket default untuk telepon, SMS, kamera, browser — dipakai mengisi dock saat pertama kali. */
    fun defaultDockPackages(): List<String> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:")),
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com")),
        )
        return intents.mapNotNull { intent ->
            runCatching {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull()
        }.filter { it != "android" }.distinct()
    }

    private fun cacheKey(app: AppInfo, sizePx: Int) = "${app.key}@$sizePx"

    private companion object {
        const val ICON_CACHE_BYTES = 12 * 1024 * 1024
    }
}
