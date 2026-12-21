package com.read4deen.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------------------------
// Colours: dark green and gold in dark mode, cream, deep gold and deep green text in light mode.
// ---------------------------------------------------------------------------------------------

@Immutable
class AppColors(
    val dark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val navBg: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDeep: Color,
    val text: Color,
    val onGold: Color,
) {
    val goldGradient: Brush get() = Brush.linearGradient(listOf(goldLight, gold, goldDeep))
    val fieldBg: Color get() = gold.copy(alpha = 0.08f)
}

val DarkColors = AppColors(
    dark = true,
    bgTop = Color(0xFF03150F),
    bgBottom = Color(0xFF082B20),
    cardTop = Color(0xD9103C2E),
    cardBottom = Color(0xD90A2A20),
    navBg = Color(0xFF05201A),
    gold = Color(0xFFD4AF37),
    goldLight = Color(0xFFF4DC8A),
    goldDeep = Color(0xFFA8801F),
    text = Color(0xFFF6EDD2),
    onGold = Color(0xFF1B1405),
)

val LightColors = AppColors(
    dark = false,
    bgTop = Color(0xFFFBF6E6),
    bgBottom = Color(0xFFF1E8C9),
    cardTop = Color(0xE6FFFCF2),
    cardBottom = Color(0xE6FBF3DA),
    navBg = Color(0xFFF7F0D8),
    gold = Color(0xFF946B0E),
    goldLight = Color(0xFFB88A1E),
    goldDeep = Color(0xFF6F500A),
    text = Color(0xFF0F3D2E),
    onGold = Color(0xFFFFFAE8),
)

val LocalAppColors = staticCompositionLocalOf { DarkColors }

object Theme {
    val c: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

fun serif(size: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(fontFamily = FontFamily.Serif, fontSize = size.sp, fontWeight = weight)

/** Arabic text: the serif family maps to Naskh on Android, which suits the Uthmani script. */
fun arabicStyle(sizeSp: Float, lineHeightFactor: Float = 1.8f): TextStyle =
    TextStyle(fontFamily = FontFamily.Serif, fontSize = sizeSp.sp, lineHeight = (sizeSp * lineHeightFactor).sp)

// ---------------------------------------------------------------------------------------------
// Backgrounds, cards and buttons
// ---------------------------------------------------------------------------------------------

@Composable
fun LuxuryBackground() {
    val c = Theme.c
    val transition = rememberInfiniteTransition(label = "glow")
    val pulse = transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
            .drawBehind {
                val topGlow = Offset(size.width * 0.9f, 0f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.gold.copy(alpha = (if (c.dark) 0.18f else 0.14f) * pulse.value), Color.Transparent),
                        center = topGlow,
                        radius = size.width * 0.95f,
                    ),
                    radius = size.width * 0.95f,
                    center = topGlow,
                )
                val bottomGlow = Offset(0f, size.height)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.gold.copy(alpha = 0.08f * pulse.value), Color.Transparent),
                        center = bottomGlow,
                        radius = size.width * 0.8f,
                    ),
                    radius = size.width * 0.8f,
                    center = bottomGlow,
                )
            }
    )
}

/** Every screen sits on the luxury background. */
@Composable
fun Screen(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        LuxuryBackground()
        content()
    }
}

@Composable
fun Modifier.luxuryCard(radius: Dp = 22.dp): Modifier {
    val c = Theme.c
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)), shape)
        .border(
            1.dp,
            Brush.verticalGradient(listOf(c.gold.copy(alpha = 0.5f), c.gold.copy(alpha = 0.14f))),
            shape,
        )
}

/** Springy press feedback (the counterpart of PressableStyle). */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    return this
        .scale(scale)
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

/** Fades in and slides up a little the first time it appears. */
@Composable
fun Modifier.fadeUp(delayMs: Int = 0): Modifier {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val a by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(480, delayMs, FastOutSlowInEasing),
        label = "fadeUpAlpha",
    )
    val y by animateFloatAsState(
        targetValue = if (shown) 0f else 18f,
        animationSpec = tween(480, delayMs, FastOutSlowInEasing),
        label = "fadeUpY",
    )
    return this.graphicsLayer {
        alpha = a
        translationY = y * density
    }
}

@Composable
fun GoldButton(title: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Theme.c
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .pressable(enabled, onClick)
            .clip(CircleShape)
            .background(c.goldGradient)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, style = serif(16, FontWeight.SemiBold), color = c.onGold)
    }
}

@Composable
fun GoldRule(modifier: Modifier = Modifier) {
    val c = Theme.c
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val y = this.size.height / 2
        val w = this.size.width
        val mid = w / 2
        val gap = 10.dp.toPx()
        val stroke = 1.dp.toPx()
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, c.gold.copy(alpha = 0.65f)), startX = 0f, endX = mid - gap),
            Offset(0f, y), Offset(mid - gap, y), strokeWidth = stroke,
        )
        drawLine(
            Brush.horizontalGradient(listOf(c.gold.copy(alpha = 0.65f), Color.Transparent), startX = mid + gap, endX = w),
            Offset(mid + gap, y), Offset(w, y), strokeWidth = stroke,
        )
        val d = 4.dp.toPx()
        val diamond = Path().apply {
            moveTo(mid, y - d)
            lineTo(mid + d, y)
            lineTo(mid, y + d)
            lineTo(mid - d, y)
            close()
        }
        drawPath(diamond, c.gold, style = Fill)
    }
}

/** The ornamental eight-pointed ayah/surah number badge. */
@Composable
fun NumberBadge(number: Int, box: Dp = 38.dp) {
    val c = Theme.c
    Box(Modifier.size(box), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val side = this.size.minDimension * 0.68f
            val center = Offset(this.size.width / 2, this.size.height / 2)
            drawCircle(c.gold.copy(alpha = 0.10f), radius = side * 0.5f, center = center)
            for (angle in listOf(0f, 45f)) {
                rotate(angle, center) {
                    drawRoundRect(
                        color = c.gold.copy(alpha = 0.9f),
                        topLeft = Offset(center.x - side / 2, center.y - side / 2),
                        size = Size(side, side),
                        cornerRadius = CornerRadius(side * 0.12f),
                        style = Stroke(1.3.dp.toPx()),
                    )
                }
            }
        }
        Text(
            number.toString(),
            color = c.gold,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (number > 99) 10.sp else 12.sp,
        )
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = c.gold)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = serif(24, FontWeight.Bold),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** Round gold-outlined icon button: the whole circle springs when pressed. */
@Composable
fun Modifier.roundGoldButton(size: Dp = 46.dp, onClick: () -> Unit): Modifier {
    val c = Theme.c
    return this
        .pressable(onClick = onClick)
        .size(size)
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)), CircleShape)
        .border(1.dp, c.gold.copy(alpha = 0.4f), CircleShape)
}
