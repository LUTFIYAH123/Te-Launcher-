package com.telauncher.wallpaper

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Pilih wallpaper (galeri via Photo Picker atau gradient bawaan), geser/zoom untuk memotong,
 * atur blur, lalu terapkan ke Home / Kunci / Keduanya lewat WallpaperManager.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WallpaperScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (screenW, screenH) = remember { WallpaperHelper.screenSize(context) }

    var source by remember { mutableStateOf<Bitmap?>(null) }
    var blurLevel by remember { mutableFloatStateOf(0f) }
    var shownBlur by remember { mutableFloatStateOf(0f) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offX by remember { mutableFloatStateOf(0f) } // fraksi lebar kotak
    var offY by remember { mutableFloatStateOf(0f) } // fraksi tinggi kotak
    var target by remember { mutableStateOf(WallpaperTarget.BOTH) }
    var busy by remember { mutableStateOf(false) }
    val supported = remember { WallpaperHelper.isSupported(context) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val bmp = WallpaperHelper.loadBitmap(context, uri)
            busy = false
            if (bmp == null) {
                Toast.makeText(context, "Gambar tidak bisa dibuka", Toast.LENGTH_SHORT).show()
            } else {
                source = bmp; scale = 1f; offX = 0f; offY = 0f
            }
        }
    }

    // Pratinjau blur dihitung sekali saat slider dilepas, bukan tiap frame.
    LaunchedEffect(source, shownBlur) {
        val src = source
        preview = if (src == null) null else withContext(Dispatchers.Default) {
            WallpaperHelper.blur(src, shownBlur).asImageBitmap()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
            Text("Wallpaper", style = MaterialTheme.typography.titleLarge)
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // Kotak pratinjau berbentuk layar; geser & cubit untuk memotong.
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val boxH = minOf(maxHeight, 420.dp)
                Box(
                    Modifier
                        .height(boxH)
                        .aspectRatio(screenW / screenH.toFloat())
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF222222))
                        .pointerInput(source) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val src = source ?: return@detectTransformGestures
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                // Batas geser: sisa gambar di luar kotak setelah mode "crop"
                                val base = max(w / src.width, h / src.height)
                                val maxX = ((src.width * base * scale) - w).coerceAtLeast(0f) / 2f / w
                                val maxY = ((src.height * base * scale) - h).coerceAtLeast(0f) / 2f / h
                                offX = (offX + pan.x / w).coerceIn(-maxX, maxX)
                                offY = (offY + pan.y / h).coerceIn(-maxY, maxY)
                            }
                        },
                ) {
                    val p = preview
                    if (p != null) {
                        Image(
                            bitmap = p,
                            contentDescription = "Pratinjau wallpaper",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offX * size.width
                                translationY = offY * size.height
                            },
                        )
                    } else {
                        Text(
                            "Pilih gambar atau gradient",
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
            }
            if (source != null) {
                Text(
                    "Geser untuk memosisikan, cubit untuk zoom.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            FilledTonalButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Pilih dari galeri") }

            Spacer(Modifier.height(16.dp))
            Text("Wallpaper bawaan & gradient", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientPresets.forEach { preset ->
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(preset.colors.map { Color(it) }))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable {
                                scope.launch {
                                    busy = true
                                    source = withContext(Dispatchers.Default) {
                                        WallpaperHelper.gradientBitmap(preset, 540, (540f * screenH / screenW).toInt())
                                    }
                                    scale = 1f; offX = 0f; offY = 0f
                                    busy = false
                                }
                            },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Blur wallpaper", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text("${(blurLevel * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            }
            Slider(
                value = blurLevel,
                onValueChange = { blurLevel = it },
                onValueChangeFinished = { shownBlur = blurLevel },
                enabled = source != null,
            )

            Text("Terapkan ke", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperTarget.entries.forEach { t ->
                    FilterChip(selected = target == t, onClick = { target = t }, label = { Text(t.label) }, shape = RoundedCornerShape(50))
                }
            }
            if (!supported) {
                Text(
                    "Perangkat ini tidak mengizinkan penggantian wallpaper.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            enabled = source != null && !busy && supported,
            onClick = {
                val src = source ?: return@Button
                scope.launch {
                    busy = true
                    val result = withContext(Dispatchers.Default) {
                        val blurred = WallpaperHelper.blur(src, shownBlur)
                        WallpaperHelper.crop(blurred, screenW, screenH, scale, offX, offY)
                    }.let { WallpaperHelper.apply(context, it, target) }
                    busy = false
                    Toast.makeText(
                        context,
                        if (result.isSuccess) "Wallpaper diterapkan" else "Gagal menerapkan wallpaper",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (result.isSuccess) onBack()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text("Terapkan wallpaper") }
    }
}
