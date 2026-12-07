package ua.krykhta.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.krykhta.domain.Celebration
import ua.krykhta.ui.theme.Crayon
import ua.krykhta.ui.theme.Nursery
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val DURATION_MS = 2200
private const val SECONDS = DURATION_MS / 1000f
private const val GRAVITY = 1.3f
private val CONFETTI_COLORS = listOf(Nursery.Mint, Nursery.Bubblegum, Nursery.Sun, Nursery.Lilac, Nursery.Peach, Color(0xFF8CC8FF))
private val HEARTS = listOf("💗", "💛", "💜", "💚")
private val STARS = listOf("⭐", "✨", "⭐", "✨", "🌙")

// Координати в частках екрана, швидкості — у частках за секунду.
private class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val delay: Float,
    val size: Float,
    val phase: Float,
    val color: Color,
    val glyph: String?,
)

@Composable
fun CelebrationOverlay(kind: Celebration, icon: String, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(DURATION_MS, easing = LinearEasing))
        onDone()
    }
    val particles = remember { particles(kind, icon, Random.Default) }
    val measurer = rememberTextMeasurer()
    val glyphs = remember(particles) { particles.map { p -> p.glyph?.let { measurer.measure(it, TextStyle(fontSize = p.size.sp)) } } }
    val bubbleFill = Nursery.Paper.copy(alpha = 0.35f)

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value * SECONDS
            val fade = if (progress.value > 0.8f) (1 - progress.value) / 0.2f else 1f
            particles.forEachIndexed { i, p ->
                val age = t - p.delay
                if (age < 0) return@forEachIndexed
                when (kind) {
                    Celebration.CONFETTI -> confetti(p, age, fade)
                    Celebration.BUBBLES -> bubble(p, age, fade, bubbleFill)
                    else -> glyph(kind, p, glyphs[i]!!, age, fade)
                }
            }
        }
        kind.text?.let { text ->
            Text(
                text,
                Modifier
                    .graphicsLayer {
                        val p = progress.value
                        val pop = min(1f, p * 5f)
                        val scale = 0.6f + 0.5f * pop - 0.1f * pop * pop
                        scaleX = scale
                        scaleY = scale
                        alpha = if (p > 0.8f) (1 - p) / 0.2f else min(1f, p * 8f)
                    }
                    .clip(RoundedCornerShape(50))
                    .background(Nursery.Paper)
                    .border(3.dp, Nursery.Sun, RoundedCornerShape(50))
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                fontFamily = Crayon,
                fontSize = 34.sp,
                color = Nursery.Ink,
            )
        }
    }
}

private fun DrawScope.confetti(p: Particle, age: Float, fade: Float) {
    val center = Offset(
        (p.x + p.vx * age) * size.width,
        (p.y + p.vy * age + GRAVITY * age * age / 2) * size.height,
    )
    val width = p.size.dp.toPx()
    rotate(p.phase + age * 420f, center) {
        drawRect(p.color, center - Offset(width / 2, width / 4), Size(width, width / 2), alpha = fade)
    }
}

private fun DrawScope.bubble(p: Particle, age: Float, fade: Float, fill: Color) {
    val center = Offset(
        (p.x + 0.03f * sin(age * 4 + p.phase)) * size.width,
        (p.y + p.vy * age) * size.height,
    )
    val radius = p.size.dp.toPx()
    drawCircle(fill, radius, center, alpha = fade)
    drawCircle(p.color, radius, center, alpha = 0.8f * fade, style = Stroke(2.dp.toPx()))
    drawCircle(Color.White, radius / 4, center - Offset(radius / 2.5f, radius / 2.5f), alpha = 0.8f * fade)
}

private fun DrawScope.glyph(kind: Celebration, p: Particle, layout: TextLayoutResult, age: Float, fade: Float) {
    val (center, alpha) = when (kind) {
        Celebration.HEARTS -> Offset(
            (p.x + 0.04f * sin(age * 3 + p.phase)) * size.width,
            (p.y + p.vy * age) * size.height,
        ) to min(1f, age * 6)
        Celebration.STARS -> Offset(p.x * size.width, (p.y + p.vy * age) * size.height) to
            (0.55f + 0.45f * sin(age * 6 + p.phase)) * min(1f, age * 4)
        else -> {
            val reach = min(size.width, size.height)
            Offset(size.width * p.x + p.vx * age * reach, size.height * p.y + (p.vy * age + GRAVITY * age * age / 4) * reach) to 1f
        }
    }
    drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = alpha * fade)
}

private fun particles(kind: Celebration, icon: String, random: Random): List<Particle> {
    fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
    fun phase() = between(0f, 2 * PI.toFloat())
    fun color() = CONFETTI_COLORS[random.nextInt(CONFETTI_COLORS.size)]
    return when (kind) {
        Celebration.CONFETTI -> List(70) {
            Particle(between(0.4f, 0.6f), 1.02f, between(-0.45f, 0.45f), between(-1.7f, -1f), between(0f, 0.25f), between(7f, 12f), phase(), color(), null)
        }
        Celebration.HEARTS -> List(16) {
            Particle(between(0.1f, 0.9f), 1.05f, 0f, between(-0.55f, -0.35f), between(0f, 0.7f), between(22f, 34f), phase(), Color.Unspecified, HEARTS[it % HEARTS.size])
        }
        Celebration.STARS -> List(18) {
            Particle(between(0.05f, 0.95f), between(-0.05f, 0.45f), 0f, 0.1f, between(0f, 0.6f), between(16f, 28f), phase(), Color.Unspecified, STARS[it % STARS.size])
        }
        Celebration.BUBBLES -> List(22) {
            Particle(between(0.05f, 0.95f), 1.05f, 0f, between(-0.6f, -0.35f), between(0f, 0.7f), between(8f, 24f), phase(), color(), null)
        }
        Celebration.BURST -> List(14) {
            val angle = it * 2 * PI.toFloat() / 14 + between(-0.15f, 0.15f)
            val speed = between(0.35f, 0.6f)
            Particle(0.5f, 0.45f, cos(angle) * speed, sin(angle) * speed, 0f, between(20f, 30f), 0f, Color.Unspecified, icon)
        }
    }
}
