package com.telauncher.launcher

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telauncher.components.AppMenuActions
import com.telauncher.data.DoubleTapAction
import com.telauncher.data.Keys
import com.telauncher.drawer.AppDrawer
import com.telauncher.home.HomeScreen
import com.telauncher.settings.CustomizationScreen
import com.telauncher.themes.LocalGlass
import com.telauncher.wallpaper.WallpaperScreen

@Composable
fun LauncherRoot(vm: LauncherViewModel, activity: ComponentActivity) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val focusSearch by vm.focusSearch.collectAsStateWithLifecycle()
    val glass = LocalGlass.current

    // Launcher tidak boleh tertutup oleh tombol Back; Back hanya kembali ke home.
    BackHandler(enabled = true) {
        when (screen) {
            Screen.WALLPAPER -> vm.openSettings()
            Screen.SETTINGS -> vm.settingsBack()
            Screen.HOME -> Unit
            else -> vm.goHome()
        }
    }

    // Warna ikon status bar mengikuti konten yang sedang tampil.
    val darkIcons = if (screen == Screen.HOME) glass.onWallpaperIsDark else !glass.isDark
    LaunchedEffect(darkIcons) {
        val style = if (darkIcons) {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    // Blur latar resmi Android 12+ (window background blur) saat laci/pengaturan terbuka.
    LaunchedEffect(screen, settings.blur) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                activity.window.setBackgroundBlurRadius(if (screen == Screen.DRAWER && settings.blur) 64 else 0)
            }
        }
    }

    val actions = remember(settings.favorites, settings.dock, settings.hidden) {
        AppMenuActions(
            isFavorite = { it.key in settings.favorites },
            isInDock = { it.key in settings.dock },
            isHidden = { it.key in settings.hidden },
            onToggleFavorite = { vm.toggleFavorite(it) },
            onToggleDock = { vm.toggleDock(it) },
            onToggleHidden = { vm.toggleHidden(it) },
            onInfo = { vm.openAppInfo(it) },
            onUninstall = { vm.uninstall(it) },
        )
    }

    val anim = settings.animations
    val homeAlpha by animateFloatAsState(
        targetValue = if (screen == Screen.HOME) 1f else 0f,
        animationSpec = tween(if (anim) 220 else 0),
        label = "homeAlpha",
    )

    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            apps = apps,
            settings = settings,
            actions = actions,
            onLaunch = { vm.launch(it) },
            onSwipeUp = { if (settings.swipeUp) vm.openDrawer(focusSearch = false) },
            onSwipeDown = { if (settings.swipeDown) vm.openDrawer(focusSearch = true) },
            onSearchClick = { vm.openDrawer(focusSearch = true) },
            onDoubleTap = {
                when (settings.doubleTap) {
                    DoubleTapAction.NONE -> Unit
                    DoubleTapAction.OPEN_DRAWER -> vm.openDrawer(false)
                    DoubleTapAction.OPEN_SEARCH -> vm.openDrawer(true)
                    DoubleTapAction.OPEN_SETTINGS -> vm.openSettings()
                }
            },
            onLongPress = { vm.openSettings() },
            modifier = Modifier.graphicsLayer {
                alpha = homeAlpha
                val s = 0.94f + 0.06f * homeAlpha
                scaleX = s
                scaleY = s
            },
        )

        AnimatedVisibility(
            visible = screen == Screen.DRAWER,
            enter = if (anim) slideInVertically(tween(260)) { it / 3 } + fadeIn(tween(200)) else EnterTransition.None,
            exit = if (anim) slideOutVertically(tween(220)) { it / 3 } + fadeOut(tween(180)) else ExitTransition.None,
        ) {
            AppDrawer(
                apps = apps,
                settings = settings,
                focusSearch = focusSearch,
                actions = actions,
                onLaunch = { vm.launch(it) },
                onWebSearch = { vm.webSearch(it) },
                onSetSort = { vm.set(Keys.SORT, it.name) },
                onSetGrid = { vm.set(Keys.DRAWER_GRID, it) },
                onClose = { vm.goHome() },
            )
        }

        AnimatedVisibility(
            visible = screen == Screen.SETTINGS,
            enter = if (anim) fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 6 } else EnterTransition.None,
            exit = if (anim) fadeOut(tween(180)) else ExitTransition.None,
        ) {
            CustomizationScreen(vm = vm, settings = settings, apps = apps, onBack = { vm.settingsBack() })
        }

        AnimatedVisibility(
            visible = screen == Screen.WALLPAPER,
            enter = if (anim) fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 6 } else EnterTransition.None,
            exit = if (anim) fadeOut(tween(180)) else ExitTransition.None,
        ) {
            WallpaperScreen(onBack = { vm.openSettings() })
        }
    }
}
