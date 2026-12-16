package com.verse.music.presentation.components

import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.verse.music.domain.model.ThemeScene
import com.verse.music.presentation.theme.VerseColors
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

val LocalAtmosphereEffects = compositionLocalOf { true }

@Composable
fun Atmosphere(
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val time = rememberAtmosphereTime(active)
    Box(
        modifier.background(
            Brush.verticalGradient(listOf(VerseColors.SkyTop, VerseColors.SkyBottom)),
        ),
    ) {
        LightPools(time)
        Grain()
        AtmosphereParticles(time = time, visible = active)
    }
}

@Composable
fun AtmosphereParticles(
    modifier: Modifier = Modifier,
    time: FloatState = rememberAtmosphereTime(),
    visible: Boolean = true,
    strength: Float = 1f,
) {
    if (!LocalAtmosphereEffects.current) return
    Crossfade(
        targetState = if (visible) VerseColors.scene else null,
        animationSpec = tween(700),
        label = "particles",
        modifier = modifier.fillMaxSize(),
    ) { scene ->
        if (scene != null) ParticleField(scene, time, strength)
    }
}

@Composable
fun rememberAtmosphereTime(active: Boolean = true): FloatState {
    val context = LocalContext.current
    val moving = active && LocalAtmosphereEffects.current
    val time = remember { mutableFloatStateOf(STILL_FRAME_SECONDS) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(moving, lifecycleOwner) {
        if (!moving) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            if (scale == 0f) return@repeatOnLifecycle
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        time.floatValue += ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    }
                    last = now
                }
            }
        }
    }
    return time
}

@Composable
private fun LightPools(time: FloatState) {
    val glowA = VerseColors.GlowA
    val glowB = VerseColors.GlowB
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val radiusA = size.maxDimension * 0.62f
                val radiusB = size.maxDimension * 0.5f
                val brushA = Brush.radialGradient(
                    colors = listOf(glowA.copy(alpha = glowA.alpha * 0.42f), Color.Transparent),
                    center = Offset.Zero,
                    radius = radiusA,
                )
                val brushB = Brush.radialGradient(
                    colors = listOf(glowB.copy(alpha = glowB.alpha * 0.36f), Color.Transparent),
                    center = Offset.Zero,
                    radius = radiusB,
                )
                onDrawBehind {
                    val t = time.floatValue
                    translate(
                        left = size.width * (0.16f + 0.10f * sin(t * 0.05f)),
                        top = size.height * (0.08f + 0.05f * cos(t * 0.04f)),
                    ) {
                        drawCircle(brushA, radiusA, Offset.Zero)
                    }
                    translate(
                        left = size.width * (0.90f + 0.08f * cos(t * 0.045f)),
                        top = size.height * (0.56f + 0.07f * sin(t * 0.035f)),
                    ) {
                        drawCircle(brushB, radiusB, Offset.Zero)
                    }
                }
            },
    )
}

@Composable
private fun Grain() {
    val brush = remember {
        val side = 128
        val random = Random(42)
        val pixels = IntArray(side * side) {
            val alpha = random.nextInt(22)
            val tone = if (random.nextBoolean()) 255 else 0
            (alpha shl 24) or (tone shl 16) or (tone shl 8) or tone
        }
        val bitmap = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
    Spacer(Modifier.fillMaxSize().drawBehind { drawRect(brush) })
}

@Composable
private fun ParticleField(scene: ThemeScene, time: FloatState, strength: Float) {
    val field = remember(scene) { ParticleSeeds(countFor(scene), scene.ordinal + 11L) }
    val leaf = remember { leafPath() }
    val primary = VerseColors.Particle
    val accent = VerseColors.Brass
    val rose = VerseColors.Rose
    val halo = remember(primary) {
        Brush.radialGradient(
            colors = listOf(primary, primary.copy(alpha = 0f)),
            center = Offset.Zero,
            radius = HALO_UNIT,
        )
    }
    val isDark = VerseColors.isDark
    val ribbonA = remember(accent) { ribbonBrush(accent) }
    val ribbonB = remember(rose) { ribbonBrush(rose) }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.floatValue
        when (scene) {
            ThemeScene.RAIN -> drawRain(field, t, primary, strength)
            ThemeScene.AURORA ->
                drawAurora(field, t, primary, ribbonA, ribbonB, if (isDark) strength else strength * 0.5f)
            ThemeScene.COSMOS -> drawCosmos(field, t, primary, halo, strength)
            ThemeScene.WINTER -> drawSnow(field, t, primary, halo, strength)
            ThemeScene.SPRING -> drawBlossom(field, t, primary, accent, strength)
            ThemeScene.SUMMER -> drawFireflies(field, t, primary, halo, strength)
            ThemeScene.AUTUMN -> drawLeaves(field, t, leaf, primary, accent, rose, strength)
            ThemeScene.STUDIO, ThemeScene.AUTO -> drawMotes(field, t, primary, strength)
        }
    }
}

private class ParticleSeeds(val count: Int, seed: Long) {
    private val random = Random(seed)
    val x = FloatArray(count) { random.nextFloat() }
    val y = FloatArray(count) { random.nextFloat() }
    val depth = FloatArray(count) { random.nextFloat() }
    val phase = FloatArray(count) { random.nextFloat() * TWO_PI }
    val trait = FloatArray(count) { random.nextFloat() }
}

private fun countFor(scene: ThemeScene): Int = when (scene) {
    ThemeScene.WINTER -> 54
    ThemeScene.SPRING -> 30
    ThemeScene.SUMMER -> 18
    ThemeScene.AUTUMN -> 12
    ThemeScene.RAIN -> 38
    ThemeScene.AURORA -> 16
    ThemeScene.COSMOS -> 44
    ThemeScene.STUDIO, ThemeScene.AUTO -> 16
}

private fun wrap(value: Float, span: Float): Float {
    val r = value % span
    return if (r < 0f) r + span else r
}

private fun DrawScope.drawHalo(halo: Brush, center: Offset, radius: Float, alpha: Float) {
    withTransform({
        translate(center.x, center.y)
        scale(radius / HALO_UNIT, radius / HALO_UNIT, Offset.Zero)
    }) {
        drawCircle(brush = halo, radius = HALO_UNIT, center = Offset.Zero, alpha = alpha)
    }
}

private fun DrawScope.drawSnow(
    seeds: ParticleSeeds,
    t: Float,
    color: Color,
    halo: Brush,
    strength: Float,
) {
    val unit = 1.dp.toPx()
    val margin = 8f * unit
    val spanY = size.height + margin * 2f
    val spanX = size.width + margin * 2f
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i] * seeds.depth[i]
        val radius = (0.7f + 1.9f * depth) * unit
        val fall = (14f + 44f * depth) * unit
        val sway = (5f + 13f * (1f - depth)) * unit
        val px = wrap(
            seeds.x[i] * spanX + 7f * unit * depth * t +
                sway * sin(t * (0.35f + 0.5f * seeds.trait[i]) + seeds.phase[i]),
            spanX,
        ) - margin
        val py = wrap(seeds.y[i] * spanY + fall * t, spanY) - margin
        val alpha = (0.18f + 0.5f * depth) * strength
        val center = Offset(px, py)
        if (depth > 0.45f) drawHalo(halo, center, radius * 3.2f, alpha * 0.45f)
        drawCircle(color.copy(alpha = alpha), radius, center)
    }
}

private fun DrawScope.drawBlossom(
    seeds: ParticleSeeds,
    t: Float,
    petal: Color,
    pollen: Color,
    strength: Float,
) {
    val unit = 1.dp.toPx()
    val margin = 12f * unit
    val spanY = size.height + margin * 2f
    val spanX = size.width + margin * 2f
    val petals = seeds.count / 2
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val phase = seeds.phase[i]
        if (i < petals) {
            val length = (3.6f + 3.4f * depth) * unit
            val fall = (13f + 22f * depth) * unit
            val px = wrap(
                seeds.x[i] * spanX + 9f * unit * t + 18f * unit * sin(t * 0.42f + phase),
                spanX,
            ) - margin
            val py = wrap(seeds.y[i] * spanY + fall * t, spanY) - margin
            val turn = cos(t * (0.7f + seeds.trait[i]) + phase)
            withTransform({
                translate(px, py)
                rotate(phase * 57.3f + t * (16f + 30f * seeds.trait[i]), Offset.Zero)
                scale(0.35f + 0.65f * abs(turn), 1f, Offset.Zero)
            }) {
                drawOval(
                    color = petal.copy(alpha = (0.36f + 0.32f * depth) * strength),
                    topLeft = Offset(-length * 0.55f, -length),
                    size = Size(length * 1.1f, length * 2f),
                )
            }
        } else {
            val rise = (5f + 9f * depth) * unit
            val px = wrap(
                seeds.x[i] * spanX + 10f * unit * sin(t * 0.3f + phase),
                spanX,
            ) - margin
            val py = wrap(seeds.y[i] * spanY - rise * t, spanY) - margin
            val glow = 0.5f + 0.5f * sin(t * (0.5f + seeds.trait[i]) + phase)
            drawCircle(
                color = pollen.copy(alpha = (0.14f + 0.3f * glow) * strength),
                radius = (0.8f + 1.1f * depth) * unit,
                center = Offset(px, py),
            )
        }
    }
}

private fun DrawScope.drawFireflies(
    seeds: ParticleSeeds,
    t: Float,
    color: Color,
    halo: Brush,
    strength: Float,
) {
    val unit = 1.dp.toPx()
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val phase = seeds.phase[i]
        val pace = 0.5f + seeds.trait[i]
        val roam = (26f + 44f * depth) * unit
        val px = seeds.x[i] * size.width + roam * sin(t * 0.21f * pace + phase)
        val py = seeds.y[i] * size.height + roam * 0.6f * cos(t * 0.29f * pace + phase * 1.7f)
        val wave = 0.5f + 0.5f * sin(t * (0.55f + 0.9f * seeds.trait[i]) + phase)
        val pulse = wave * wave
        val core = (1.3f + 1.2f * depth) * unit
        val center = Offset(px, py)
        drawHalo(halo, center, core * 9f, (0.05f + 0.3f * pulse) * strength)
        drawCircle(color.copy(alpha = (0.1f + 0.58f * pulse) * strength), core, center)
    }
}

private fun DrawScope.drawLeaves(
    seeds: ParticleSeeds,
    t: Float,
    leaf: Path,
    first: Color,
    second: Color,
    third: Color,
    strength: Float,
) {
    val unit = 1.dp.toPx()
    val margin = 24f * unit
    val spanY = size.height + margin * 2f
    val spanX = size.width + margin * 2f
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val phase = seeds.phase[i]
        val length = (6f + 7f * depth) * unit
        val fall = (24f + 30f * depth) * unit
        val px = wrap(
            seeds.x[i] * spanX + 12f * unit * t +
                (24f + 30f * seeds.trait[i]) * unit * sin(t * 0.5f + phase),
            spanX,
        ) - margin
        val py = wrap(seeds.y[i] * spanY + fall * t, spanY) - margin
        val turn = cos(t * (0.8f + seeds.trait[i]) + phase)
        val flip = if (turn < 0f) -1f else 1f
        val color = when (i % 3) {
            0 -> first
            1 -> second
            else -> third
        }
        withTransform({
            translate(px, py)
            rotate(
                phase * 57.3f + t * (18f + 36f * seeds.trait[i]) + 34f * sin(t * 0.9f + phase),
                Offset.Zero,
            )
            scale(flip * (0.3f + 0.7f * abs(turn)) * length, length, Offset.Zero)
        }) {
            drawPath(leaf, color.copy(alpha = (0.42f + 0.26f * depth) * strength))
        }
    }
}

private fun DrawScope.drawMotes(seeds: ParticleSeeds, t: Float, color: Color, strength: Float) {
    val unit = 1.dp.toPx()
    val margin = 6f * unit
    val spanY = size.height + margin * 2f
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val phase = seeds.phase[i]
        val px = seeds.x[i] * size.width + 14f * unit * sin(t * 0.18f + phase)
        val py = wrap(seeds.y[i] * spanY - (3f + 7f * depth) * unit * t, spanY) - margin
        val glow = 0.5f + 0.5f * sin(t * (0.3f + 0.5f * seeds.trait[i]) + phase)
        drawCircle(
            color = color.copy(alpha = (0.06f + 0.2f * glow) * strength),
            radius = (0.8f + 1.2f * depth) * unit,
            center = Offset(px, py),
        )
    }
}

private fun ribbonBrush(color: Color): Brush = Brush.verticalGradient(
    0f to color.copy(alpha = 0f),
    0.72f to color,
    1f to color.copy(alpha = 0f),
    startY = 0f,
    endY = RIBBON_UNIT,
)

private fun DrawScope.drawRain(seeds: ParticleSeeds, t: Float, color: Color, strength: Float) {
    val unit = 1.dp.toPx()
    val margin = 40f * unit
    val spanY = size.height + margin * 2f
    val spanX = size.width + margin * 2f
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val length = (7f + 13f * depth) * unit
        val fall = (380f + 520f * depth) * unit
        val px = wrap(seeds.x[i] * spanX - fall * RAIN_SLANT * t, spanX) - margin
        val py = wrap(seeds.y[i] * spanY + fall * t, spanY) - margin
        drawLine(
            color = color.copy(alpha = (0.07f + 0.17f * depth) * strength),
            start = Offset(px, py),
            end = Offset(px - length * RAIN_SLANT, py + length),
            strokeWidth = (0.8f + 0.6f * depth) * unit,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRibbon(
    brush: Brush,
    t: Float,
    baseline: Float,
    phase: Float,
    alpha: Float,
) {
    val column = size.width / RIBBON_COLUMNS
    val band = size.height * 0.34f
    for (k in 0 until RIBBON_COLUMNS) {
        val u = k.toFloat() / RIBBON_COLUMNS
        val wave = sin(u * 10f + t * 0.11f + phase) + 0.5f * sin(u * 22f - t * 0.07f + phase)
        val shimmer = 0.6f + 0.4f * sin(u * 7.7f + t * 0.31f + phase * 1.7f)
        val left = floor(k * column)
        withTransform({
            translate(left, size.height * (baseline + 0.045f * wave))
            scale(1f, band / RIBBON_UNIT, Offset.Zero)
        }) {
            drawRect(
                brush = brush,
                topLeft = Offset.Zero,
                size = Size(floor((k + 1) * column) - left, RIBBON_UNIT),
                alpha = alpha * shimmer,
            )
        }
    }
}

private fun DrawScope.drawAurora(
    seeds: ParticleSeeds,
    t: Float,
    star: Color,
    ribbonA: Brush,
    ribbonB: Brush,
    strength: Float,
) {
    drawRibbon(ribbonA, t, 0.02f, 0f, 0.30f * strength)
    drawRibbon(ribbonB, t * 0.8f, 0.12f, 2.1f, 0.17f * strength)
    val unit = 1.dp.toPx()
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i]
        val glow = 0.5f + 0.5f * sin(t * (0.3f + 0.8f * seeds.trait[i]) + seeds.phase[i])
        drawCircle(
            color = star.copy(alpha = (0.10f + 0.4f * depth * glow) * strength),
            radius = (0.6f + 0.9f * depth) * unit,
            center = Offset(seeds.x[i] * size.width, seeds.y[i] * size.height),
        )
    }
}

private fun DrawScope.drawCosmos(
    seeds: ParticleSeeds,
    t: Float,
    color: Color,
    halo: Brush,
    strength: Float,
) {
    val unit = 1.dp.toPx()
    for (i in 0 until seeds.count) {
        val depth = seeds.depth[i] * seeds.depth[i]
        val glow = 0.5f + 0.5f * sin(t * (0.4f + 1.2f * seeds.trait[i]) + seeds.phase[i])
        val alpha = (0.14f + 0.5f * depth * glow) * strength
        val radius = (0.5f + 1.2f * depth) * unit
        val center = Offset(seeds.x[i] * size.width, seeds.y[i] * size.height)
        if (depth > 0.6f) drawHalo(halo, center, radius * 4f, alpha * 0.5f)
        drawCircle(color.copy(alpha = alpha), radius, center)
    }

    val cycle = floor(t / METEOR_PERIOD)
    val progress = (t - cycle * METEOR_PERIOD) / METEOR_SECONDS
    if (progress < 1f) {
        val startX = size.width * (0.35f + 0.6f * hash(cycle, 12.9898f))
        val startY = size.height * (0.04f + 0.28f * hash(cycle, 78.233f))
        val reach = size.width * 0.38f
        val headX = startX - reach * 0.87f * progress
        val headY = startY + reach * 0.5f * progress
        val tail = reach * 0.16f
        drawLine(
            color = color.copy(alpha = 0.6f * sin(progress * 3.1415927f) * strength),
            start = Offset(headX + tail * 0.87f, headY - tail * 0.5f),
            end = Offset(headX, headY),
            strokeWidth = 1.3f * unit,
            cap = StrokeCap.Round,
        )
    }
}

private fun hash(seed: Float, salt: Float): Float {
    val value = sin(seed * salt + 4.1f) * 43758.547f
    return value - floor(value)
}

private fun leafPath(): Path = Path().apply {
    moveTo(0f, -1f)
    cubicTo(0.72f, -0.55f, 0.62f, 0.45f, 0f, 1f)
    cubicTo(-0.62f, 0.45f, -0.72f, -0.55f, 0f, -1f)
    close()
}

private const val TWO_PI = 6.2831855f
private const val HALO_UNIT = 64f
private const val RIBBON_UNIT = 100f
private const val RIBBON_COLUMNS = 96
private const val RAIN_SLANT = 0.18f
private const val METEOR_PERIOD = 11f
private const val METEOR_SECONDS = 0.9f
private const val STILL_FRAME_SECONDS = 40f
