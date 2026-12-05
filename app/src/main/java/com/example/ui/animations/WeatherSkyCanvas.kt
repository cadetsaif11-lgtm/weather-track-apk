package com.example.ui.animations

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.model.WeatherCondition
import com.example.ui.theme.ClearDayBottom
import com.example.ui.theme.ClearDayDarkBottom
import com.example.ui.theme.ClearDayDarkMid
import com.example.ui.theme.ClearDayDarkTop
import com.example.ui.theme.ClearDayMid
import com.example.ui.theme.ClearDayTop
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightMid
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.CloudyDarkBottom
import com.example.ui.theme.CloudyDarkMid
import com.example.ui.theme.CloudyDarkTop
import com.example.ui.theme.CloudyLightBottom
import com.example.ui.theme.CloudyLightMid
import com.example.ui.theme.CloudyLightTop
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RainDarkBottom
import com.example.ui.theme.RainDarkMid
import com.example.ui.theme.RainDarkTop
import com.example.ui.theme.RainLightBottom
import com.example.ui.theme.RainLightMid
import com.example.ui.theme.RainLightTop
import com.example.ui.theme.SnowDarkBottom
import com.example.ui.theme.SnowDarkMid
import com.example.ui.theme.SnowDarkTop
import com.example.ui.theme.SnowLightBottom
import com.example.ui.theme.SnowLightMid
import com.example.ui.theme.SnowLightTop
import com.example.ui.theme.StormBottom
import com.example.ui.theme.StormMid
import com.example.ui.theme.StormTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    var x: Float,
    var y: Float,
    var speed: Float,
    var size: Float,
    var alpha: Float,
    var phase: Float
)

private data class TapRipple(
    val x: Float,
    val y: Float,
    var radius: Float,
    var alpha: Float
)

/**
 * Interactive atmospheric weather backdrop.
 * Tap anywhere on the sky to trigger ripples, sun flares, shooting stars, or lightning flashes;
 * drag horizontally to steer wind, clouds, rain, and snow particles.
 */
@Composable
fun InteractiveWeatherBackdrop(
    condition: WeatherCondition,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val (targetTop, targetMid, targetBottom) = remember(condition, isDay, isDarkTheme) {
        skyColorsFor(condition, isDay, isDarkTheme)
    }

    val topColor by animateColorAsState(targetTop, tween(900), label = "sky_top")
    val midColor by animateColorAsState(targetMid, tween(900), label = "sky_mid")
    val bottomColor by animateColorAsState(targetBottom, tween(900), label = "sky_bottom")

    val infiniteTransition = rememberInfiniteTransition(label = "sky_ambient")
    val ambientPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    var windOffset by remember { mutableFloatStateOf(0f) }
    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var lightningFlashAlpha by remember { mutableFloatStateOf(0f) }
    var lightningSeed by remember { mutableLongStateOf(0L) }
    val ripples = remember { mutableStateListOf<TapRipple>() }

    val particles = remember {
        List(72) {
            Particle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 0.25f + Random.nextFloat() * 0.75f,
                size = 0.5f + Random.nextFloat() * 1.5f,
                alpha = 0.25f + Random.nextFloat() * 0.65f,
                phase = Random.nextFloat() * (2f * PI).toFloat()
            )
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(condition, isDay) {
        // Yield briefly so the initial window SurfaceSyncGroup transaction commits cleanly
        kotlinx.coroutines.delay(250L)
        var lastTime = 0L
        var lastDrawTime = 0L
        while (true) {
            withFrameNanos { timeNanos ->
                if (lastDrawTime != 0L && (timeNanos - lastDrawTime) < 32_000_000L) {
                    return@withFrameNanos
                }
                lastDrawTime = timeNanos
                val dt = if (lastTime == 0L) 0.032f else ((timeNanos - lastTime) / 1_000_000_000f).coerceAtMost(0.05f)
                lastTime = timeNanos

                // Gently decay interactive wind offset back toward calm
                windOffset *= 0.94f
                lightningFlashAlpha = (lightningFlashAlpha - dt * 2.4f).coerceAtLeast(0f)

                if (condition == WeatherCondition.THUNDERSTORM && Random.nextFloat() < dt * 0.16f) {
                    lightningFlashAlpha = 0.65f
                    lightningSeed = timeNanos
                }

                // Update particles based on condition
                particles.forEach { p ->
                    when (condition) {
                        WeatherCondition.RAIN, WeatherCondition.THUNDERSTORM -> {
                            p.y += dt * (0.85f + p.speed * 0.95f)
                            p.x += dt * (windOffset * 0.35f + 0.04f)
                        }
                        WeatherCondition.DRIZZLE -> {
                            p.y += dt * (0.45f + p.speed * 0.5f)
                            p.x += dt * (windOffset * 0.28f + 0.02f)
                        }
                        WeatherCondition.SNOW -> {
                            p.y += dt * (0.09f + p.speed * 0.14f)
                            p.x += dt * (sin(p.phase + frameTick * 0.06f) * 0.04f + windOffset * 0.22f)
                        }
                        WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY, WeatherCondition.FOG -> {
                            p.x += dt * (0.018f + p.speed * 0.025f + windOffset * 0.12f)
                        }
                        WeatherCondition.CLEAR_SKY -> {
                            p.y -= dt * (0.015f + p.speed * 0.02f)
                            p.x += dt * (cos(p.phase + frameTick * 0.03f) * 0.012f + windOffset * 0.10f)
                        }
                    }
                    if (p.y > 1.05f) p.y = -0.05f
                    if (p.y < -0.05f) p.y = 1.05f
                    if (p.x > 1.05f) p.x = -0.05f
                    if (p.x < -0.05f) p.x = 1.05f
                }

                // Update tap ripples
                val iterator = ripples.listIterator()
                while (iterator.hasNext()) {
                    val ripple = iterator.next()
                    ripple.radius += dt * 420f
                    ripple.alpha -= dt * 1.15f
                    if (ripple.alpha <= 0f) {
                        iterator.remove()
                    }
                }

                frameTick++
            }
        }
    }

    val gestureModifier = if (interactive) {
        Modifier
            .pointerInput(condition) {
                detectTapGestures { offset ->
                    ripples.add(TapRipple(offset.x, offset.y, radius = 12f, alpha = 0.65f))
                    touchPoint = offset
                    if (condition == WeatherCondition.THUNDERSTORM) {
                        lightningFlashAlpha = 0.8f
                        lightningSeed = System.nanoTime()
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { touchPoint = null },
                    onDragCancel = { touchPoint = null }
                ) { change, dragAmount ->
                    touchPoint = change.position
                    windOffset = (windOffset + dragAmount.x * 0.012f).coerceIn(-2.2f, 2.2f)
                }
            }
    } else {
        Modifier
    }

    val skyBrush = remember(topColor, midColor, bottomColor) {
        Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor))
    }

    Box(modifier = modifier.fillMaxSize().then(gestureModifier)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose redraws Canvas each animation frame
            val tick = frameTick

            // Atmospheric sky base gradient
            drawRect(brush = skyBrush)

            // Celestial / atmospheric glow orb
            when {
                condition == WeatherCondition.CLEAR_SKY && isDay -> {
                    drawSolarCorona(ambientPhase, touchPoint)
                }
                condition == WeatherCondition.CLEAR_SKY && !isDay -> {
                    drawMoonAndStars(ambientPhase, particles, tick)
                }
                condition == WeatherCondition.PARTLY_CLOUDY -> {
                    if (isDay) drawSolarCorona(ambientPhase, touchPoint, muted = true)
                    else drawMoonAndStars(ambientPhase, particles.take(28), tick)
                    drawDriftingClouds(particles.take(10), windOffset, isDarkTheme)
                }
                condition == WeatherCondition.CLOUDY -> {
                    drawDriftingClouds(particles.take(14), windOffset, isDarkTheme)
                }
                condition == WeatherCondition.FOG -> {
                    drawFogWaves(ambientPhase, windOffset, isDarkTheme)
                }
                condition == WeatherCondition.DRIZZLE || condition == WeatherCondition.RAIN -> {
                    drawDriftingClouds(particles.take(8), windOffset, true)
                    drawRainDrops(particles, windOffset, heavy = condition == WeatherCondition.RAIN)
                }
                condition == WeatherCondition.THUNDERSTORM -> {
                    drawDriftingClouds(particles.take(10), windOffset, true)
                    drawRainDrops(particles, windOffset, heavy = true)
                    if (lightningFlashAlpha > 0.02f) {
                        drawRect(color = Color.White.copy(alpha = lightningFlashAlpha * 0.25f))
                        drawLightningBolt(lightningSeed, lightningFlashAlpha)
                    }
                }
                condition == WeatherCondition.SNOW -> {
                    drawSnowFlakes(particles, touchPoint)
                }
            }

            // Clear-day floating luminous dust motes
            if (condition == WeatherCondition.CLEAR_SKY && isDay) {
                particles.take(28).forEach { p ->
                    val px = p.x * size.width
                    val py = p.y * size.height
                    drawCircle(
                        color = Color(0xFFFFF7D6).copy(alpha = p.alpha * 0.35f),
                        radius = p.size * 3.5f,
                        center = Offset(px, py)
                    )
                }
            }

            // Interactive tap ripples
            ripples.forEach { ripple ->
                drawCircle(
                    color = Color.White.copy(alpha = ripple.alpha * 0.45f),
                    radius = ripple.radius,
                    center = Offset(ripple.x, ripple.y),
                    style = Stroke(width = 2.5f)
                )
            }
        }
    }
}

private fun DrawScope.drawSolarCorona(
    phase: Float,
    touchPoint: Offset?,
    muted: Boolean = false
) {
    val baseCenter = Offset(size.width * 0.78f, size.height * 0.17f)
    val center = if (touchPoint != null) {
        Offset(
            baseCenter.x + (touchPoint.x - size.width * 0.5f) * 0.04f,
            baseCenter.y + (touchPoint.y - size.height * 0.3f) * 0.04f
        )
    } else {
        baseCenter
    }
    val pulse = 1f + sin(phase) * 0.06f
    val maxR = size.minDimension * (if (muted) 0.42f else 0.55f) * pulse

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF3B0).copy(alpha = if (muted) 0.45f else 0.78f),
                Color(0xFFFBBF24).copy(alpha = if (muted) 0.16f else 0.28f),
                Color.Transparent
            ),
            center = center,
            radius = maxR
        ),
        radius = maxR,
        center = center
    )

    // Subtle geometric sun rays
    val rayCount = 12
    for (i in 0 until rayCount) {
        val angle = phase * 0.35f + (i * (2f * PI / rayCount)).toFloat()
        val innerR = size.minDimension * 0.11f
        val outerR = size.minDimension * (if (i % 2 == 0) 0.24f else 0.18f) * pulse
        drawLine(
            color = Color(0xFFFFF8DC).copy(alpha = if (muted) 0.14f else 0.28f),
            start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR),
            end = Offset(center.x + cos(angle) * outerR, center.y + sin(angle) * outerR),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMoonAndStars(
    phase: Float,
    stars: List<Particle>,
    tick: Long
) {
    val moonCenter = Offset(size.width * 0.76f, size.height * 0.17f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE0F2FE).copy(alpha = 0.60f),
                Color(0xFF60A5FA).copy(alpha = 0.15f),
                Color.Transparent
            ),
            center = moonCenter,
            radius = size.minDimension * 0.34f
        ),
        radius = size.minDimension * 0.34f,
        center = moonCenter
    )
    drawCircle(
        color = Color(0xFFF1F5F9).copy(alpha = 0.85f),
        radius = size.minDimension * 0.065f,
        center = moonCenter
    )

    stars.forEachIndexed { idx, p ->
        val twinkle = (0.35f + 0.65f * ((sin(phase * 2f + p.phase + tick * 0.03f) + 1f) * 0.5f))
        drawCircle(
            color = Color.White.copy(alpha = p.alpha * twinkle),
            radius = (1.5f + (idx % 3) * 0.9f),
            center = Offset(p.x * size.width, p.y * size.height * 0.62f)
        )
    }
}

private fun DrawScope.drawDriftingClouds(
    clouds: List<Particle>,
    windOffset: Float,
    darkMode: Boolean
) {
    val cloudColor = if (darkMode) Color(0xFFCBD5E1) else Color.White
    clouds.forEachIndexed { index, p ->
        val cx = p.x * size.width + windOffset * 18f
        val cy = size.height * (0.10f + (index % 5) * 0.085f)
        val radius = size.minDimension * (0.16f + (index % 3) * 0.055f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cloudColor.copy(alpha = 0.20f * p.alpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawFogWaves(
    phase: Float,
    windOffset: Float,
    darkMode: Boolean
) {
    val mistColor = if (darkMode) Color(0xFF94A3B8) else Color.White
    for (layer in 0..4) {
        val baseY = size.height * (0.20f + layer * 0.16f)
        val path = Path()
        path.moveTo(0f, baseY)
        val steps = 16
        for (i in 0..steps) {
            val x = (i.toFloat() / steps) * size.width
            val wave = sin(phase + layer * 1.1f + i * 0.55f + windOffset) * 28f
            path.lineTo(x, baseY + wave)
        }
        drawPath(
            path = path,
            color = mistColor.copy(alpha = 0.14f),
            style = Stroke(width = 48f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawRainDrops(
    particles: List<Particle>,
    windOffset: Float,
    heavy: Boolean
) {
    val slant = 12f + windOffset * 32f
    val dropLen = if (heavy) 34f else 20f
    particles.forEach { p ->
        val sx = p.x * size.width
        val sy = p.y * size.height
        drawLine(
            color = Color(0xFFBAE6FD).copy(alpha = p.alpha * (if (heavy) 0.55f else 0.40f)),
            start = Offset(sx, sy),
            end = Offset(sx + slant, sy + dropLen),
            strokeWidth = if (heavy) 2.6f else 1.8f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightningBolt(seed: Long, alpha: Float) {
    val rng = Random(seed)
    var x = size.width * (0.25f + rng.nextFloat() * 0.5f)
    var y = size.height * 0.04f
    val path = Path().apply { moveTo(x, y) }
    val segments = 7
    for (i in 0 until segments) {
        x += (rng.nextFloat() - 0.5f) * size.width * 0.14f
        y += size.height * 0.075f
        path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = Color(0xFFFEF08A).copy(alpha = alpha),
        style = Stroke(width = 5.5f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = alpha),
        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSnowFlakes(
    particles: List<Particle>,
    touchPoint: Offset?
) {
    particles.forEach { p ->
        var sx = p.x * size.width
        var sy = p.y * size.height
        if (touchPoint != null) {
            val dx = sx - touchPoint.x
            val dy = sy - touchPoint.y
            val distSq = dx * dx + dy * dy
            if (distSq < 36000f && distSq > 1f) {
                sx += (dx / 180f) * 18f
                sy += (dy / 180f) * 18f
            }
        }
        drawCircle(
            color = Color.White.copy(alpha = p.alpha * 0.85f),
            radius = p.size * 3.2f,
            center = Offset(sx, sy)
        )
    }
}

private fun skyColorsFor(
    condition: WeatherCondition,
    isDay: Boolean,
    isDarkTheme: Boolean
): Triple<Color, Color, Color> {
    return when (condition) {
        WeatherCondition.CLEAR_SKY -> when {
            !isDay -> Triple(ClearNightTop, ClearNightMid, ClearNightBottom)
            isDarkTheme -> Triple(ClearDayDarkTop, ClearDayDarkMid, ClearDayDarkBottom)
            else -> Triple(ClearDayTop, ClearDayMid, ClearDayBottom)
        }
        WeatherCondition.PARTLY_CLOUDY -> when {
            !isDay -> Triple(ClearNightTop, ClearNightMid, CloudyDarkBottom)
            isDarkTheme -> Triple(ClearDayDarkTop, CloudyDarkMid, CloudyDarkBottom)
            else -> Triple(ClearDayMid, CloudyLightMid, CloudyLightBottom)
        }
        WeatherCondition.CLOUDY, WeatherCondition.FOG -> if (isDarkTheme || !isDay) {
            Triple(CloudyDarkTop, CloudyDarkMid, CloudyDarkBottom)
        } else {
            Triple(CloudyLightTop, CloudyLightMid, CloudyLightBottom)
        }
        WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> if (isDarkTheme || !isDay) {
            Triple(RainDarkTop, RainDarkMid, RainDarkBottom)
        } else {
            Triple(RainLightTop, RainLightMid, RainLightBottom)
        }
        WeatherCondition.THUNDERSTORM -> Triple(StormTop, StormMid, StormBottom)
        WeatherCondition.SNOW -> if (isDarkTheme || !isDay) {
            Triple(SnowDarkTop, SnowDarkMid, SnowDarkBottom)
        } else {
            Triple(SnowLightTop, SnowLightMid, SnowLightBottom)
        }
    }
}
