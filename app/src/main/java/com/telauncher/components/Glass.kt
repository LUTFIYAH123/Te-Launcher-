package com.telauncher.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.telauncher.themes.GlassStyle

/** Permukaan kaca ringan: isian transparan + tepi berkilau dari atas ke bawah. */
fun Modifier.glass(style: GlassStyle, shape: Shape, strong: Boolean = false): Modifier =
    this
        .clip(shape)
        .background(if (strong) style.strongFill else style.fill, shape)
        .then(
            if (style.borderWidth.value > 0f) Modifier.border(
                BorderStroke(
                    style.borderWidth,
                    Brush.verticalGradient(listOf(style.border, style.border.copy(alpha = 0.04f))),
                ),
                shape,
            ) else Modifier
        )
