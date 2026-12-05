package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass surface primitive featuring layered translucent fills,
 * specular top-left rim highlights, subtle refractive sheen, and tactile spring press physics.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    highlightTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_glass_press_scale"
    )

    val fillBrush = remember(isDark, highlightTint) {
        if (isDark) {
            val top = highlightTint?.copy(alpha = 0.22f) ?: Color(0x2EFFFFFF)
            val mid = Color(0x1C1E293B)
            val bottom = Color(0x24090F1E)
            Brush.linearGradient(
                colors = listOf(top, mid, bottom),
                start = Offset(0f, 0f),
                end = Offset(800f, 900f)
            )
        } else {
            val top = highlightTint?.copy(alpha = 0.28f) ?: Color(0xB8FFFFFF)
            val mid = Color(0x8AF4F8FD)
            val bottom = Color(0x6CE2ECF7)
            Brush.linearGradient(
                colors = listOf(top, mid, bottom),
                start = Offset(0f, 0f),
                end = Offset(800f, 900f)
            )
        }
    }

    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x73FFFFFF),
                    Color(0x26FFFFFF),
                    Color(0x1438BDF8),
                    Color(0x38FFFFFF)
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 900f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xF2FFFFFF),
                    Color(0x66FFFFFF),
                    Color(0x3394A3B8),
                    Color(0xBFFFFFFF)
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 900f)
            )
        }
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .drawWithContent {
            drawContent()
            // Subtle top liquid specular gleam
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.24f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.35f
                )
            )
        }

    val clickableModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = MaterialTheme.colorScheme.primary),
            onClick = onClick
        )
    } else {
        baseModifier
    }

    Box(
        modifier = clickableModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val tint = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)
    } else {
        null
    }
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        onClick = onClick,
        contentPadding = 0.dp,
        highlightTint = tint,
        content = content
    )
}
