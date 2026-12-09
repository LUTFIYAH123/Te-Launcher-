package com.telauncher.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telauncher.data.AppInfo
import com.telauncher.data.AppRepository
import com.telauncher.data.IconShape
import com.telauncher.data.LauncherSettings

val LocalAppRepository = staticCompositionLocalOf<AppRepository> { error("AppRepository belum disediakan") }

fun IconShape.toShape(): Shape = when (this) {
    IconShape.ORIGINAL -> RectangleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(percent = 32)
    IconShape.ROUNDED -> RoundedCornerShape(percent = 20)
    IconShape.CIRCLE -> CircleShape
}

/** Ikon aplikasi yang dimuat malas di background thread dan di-cache. */
@Composable
fun AppIcon(app: AppInfo, size: Dp, shape: IconShape, modifier: Modifier = Modifier) {
    val repo = LocalAppRepository.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(initialValue = repo.cachedIcon(app, px), app.key, px) {
        if (value == null) value = repo.loadIcon(app, px)
    }
    Box(modifier.size(size).clip(shape.toShape())) {
        val b = bitmap
        if (b != null) {
            Image(
                bitmap = b,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.15f)))
        }
    }
}

/** Aksi yang tersedia saat ikon ditekan lama. */
class AppMenuActions(
    val isFavorite: (AppInfo) -> Boolean,
    val isInDock: (AppInfo) -> Boolean,
    val isHidden: (AppInfo) -> Boolean,
    val onToggleFavorite: (AppInfo) -> Unit,
    val onToggleDock: (AppInfo) -> Unit,
    val onToggleHidden: (AppInfo) -> Unit,
    val onInfo: (AppInfo) -> Unit,
    val onUninstall: (AppInfo) -> Unit,
)

@Composable
fun AppActionsMenu(expanded: Boolean, onDismiss: () -> Unit, app: AppInfo, actions: AppMenuActions) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(if (actions.isFavorite(app)) "Hapus dari home" else "Tambah ke home") },
            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
            onClick = { onDismiss(); actions.onToggleFavorite(app) },
        )
        DropdownMenuItem(
            text = { Text(if (actions.isInDock(app)) "Hapus dari dock" else "Tambah ke dock") },
            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
            onClick = { onDismiss(); actions.onToggleDock(app) },
        )
        DropdownMenuItem(
            text = { Text(if (actions.isHidden(app)) "Tampilkan lagi" else "Sembunyikan") },
            leadingIcon = { Icon(Icons.Filled.Clear, contentDescription = null) },
            onClick = { onDismiss(); actions.onToggleHidden(app) },
        )
        DropdownMenuItem(
            text = { Text("Info aplikasi") },
            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
            onClick = { onDismiss(); actions.onInfo(app) },
        )
        if (!app.isSystem) {
            DropdownMenuItem(
                text = { Text("Uninstall") },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = { onDismiss(); actions.onUninstall(app) },
            )
        }
    }
}

fun labelStyle(color: Color, sizeSp: Int, onWallpaper: Boolean): TextStyle = TextStyle(
    color = color,
    fontSize = sizeSp.sp,
    textAlign = TextAlign.Center,
    shadow = if (onWallpaper && color != Color(0xFF111111)) {
        Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1.5f), 6f)
    } else null,
)

/** Ikon + label untuk grid (home dan laci). Tekan lama membuka menu aksi. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppInfo,
    settings: LauncherSettings,
    labelColor: Color,
    onWallpaper: Boolean,
    onClick: () -> Unit,
    actions: AppMenuActions?,
    modifier: Modifier = Modifier,
    showLabel: Boolean = settings.showLabels,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (actions != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        }
                    },
                    onLongClickLabel = "Menu aplikasi",
                )
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(app, settings.iconSizeDp.dp, settings.iconShape)
            if (showLabel) {
                Text(
                    text = app.label,
                    style = labelStyle(labelColor, settings.labelSizeSp, onWallpaper),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
                )
            }
        }
        if (actions != null && menuOpen) {
            AppActionsMenu(true, { menuOpen = false }, app, actions)
        }
    }
}

/** Baris aplikasi untuk tampilan daftar (list) di laci. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    settings: LauncherSettings,
    textColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    actions: AppMenuActions,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app, 44.dp, settings.iconShape)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, color = textColor, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.category.label, color = secondaryColor, fontSize = 12.sp, maxLines = 1)
            }
        }
        if (menuOpen) AppActionsMenu(true, { menuOpen = false }, app, actions)
    }
}
