package com.telauncher.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Meminta TE Launcher menjadi aplikasi Home default.
 * Android 10+: dialog resmi RoleManager. Android 8–9: layar pengaturan Home.
 * Mengembalikan Intent dialog role, atau null jika harus membuka pengaturan sistem.
 */
object DefaultLauncher {
    fun roleRequestIntent(context: Context): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) roleIntentQ(context) else null

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun roleIntentQ(context: Context): Intent? {
        val rm = context.getSystemService(RoleManager::class.java) ?: return null
        return if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else null
    }
}
