package com.topnotchlock.workorder.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------------------
// Odometer roll
// ---------------------------------------------------------------------------------------

/**
 * Shows [text] one character per wheel; when a character changes it rolls vertically
 * (up when the new character is "higher"), like a mechanical counter.
 */
@Composable
fun OdometerText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Orion.type.typedLarge,
    color: Color = Orion.colors.ink
) {
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { index, char ->
            // Keyed from the right so the last digits keep their wheels if the length changes.
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val up = targetState >= initialState
                        (slideInVertically(spring(dampingRatio = 0.7f, stiffness = 260f)) { h -> if (up) h else -h } + fadeIn(tween(120)))
                            .togetherWith(slideOutVertically(tween(260)) { h -> if (up) -h else h } + fadeOut(tween(160)))
                    },
                    label = "wheel"
                ) { c ->
                    Text(c.toString(), style = style, color = color)
                }
            }
        }
    }
}

/**
 * Work order number that rolls up to [number] from the one before it the first time it
 * appears (TNL-1041 -> TNL-1042), then follows later edits.
 */
@Composable
fun RollingWoNumber(
    number: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Orion.type.typedLarge,
    color: Color = Orion.colors.ink
) {
    var rolled by rememberSaveable { mutableStateOf(false) }
    var shown by remember { mutableStateOf(if (rolled) number else previousNumber(number)) }
    LaunchedEffect(number) {
        if (!rolled) {
            delay(280)
            rolled = true
        }
        shown = number
    }
    OdometerText(shown, modifier, style, color)
}

/** "TNL-1042" -> "TNL-1041": the trailing run of digits minus one, same width. */
internal fun previousNumber(number: String): String {
    val digits = number.takeLastWhile { it.isDigit() }
    if (digits.isEmpty() || digits.length > 9) return number
    val value = digits.toInt()
    if (value <= 0) return number
    return number.dropLast(digits.length) + (value - 1).toString().padStart(digits.length, '0')
}

// ---------------------------------------------------------------------------------------
// Skeleton shimmer
// ---------------------------------------------------------------------------------------

@Composable
private fun shimmerBrush(): Brush {
    val colors = Orion.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shift"
    )
    val base = colors.rule.copy(alpha = 0.55f)
    val glint = colors.paper.copy(alpha = 0.95f)
    return Brush.linearGradient(listOf(base, glint, base), start = Offset(shift, 0f), end = Offset(shift + 320f, 0f))
}

/** One shimmering bar. Width comes from the caller (fraction or weight), never fixed. */
@Composable
fun SkeletonBar(modifier: Modifier = Modifier) {
    Box(modifier.height(14.dp).clip(RoundedCornerShape(3.dp)).background(shimmerBrush()))
}

/** Placeholder for one form line while the request is being read. */
@Composable
fun SkeletonField(modifier: Modifier = Modifier, valueFraction: Float = 0.7f) {
    val colors = Orion.colors
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        SkeletonBar(Modifier.fillMaxWidth(0.28f).height(10.dp))
        Spacer(Modifier.height(16.dp))
        SkeletonBar(Modifier.fillMaxWidth(valueFraction))
        Spacer(Modifier.height(11.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.ink.copy(alpha = 0.3f)))
    }
}

// ---------------------------------------------------------------------------------------
// ISSUED stamp
// ---------------------------------------------------------------------------------------

/**
 * A rubber stamp slamming onto the page: drops in oversized, lands with a short bounce
 * and a haptic thump, and stays. Plays once each time it enters composition.
 */
@Composable
fun IssuedStamp(modifier: Modifier = Modifier, text: String = "ISSUED", detail: String? = null) {
    val colors = Orion.colors
    val haptics = LocalHapticFeedback.current
    val scale = remember { Animatable(2.6f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120)
        alpha.animateTo(0.92f, tween(90))
    }
    LaunchedEffect(Unit) {
        delay(120)
        scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
    }
    LaunchedEffect(Unit) {
        delay(230)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                rotationZ = -11f
            }
            .border(3.dp, colors.stampRed, RoundedCornerShape(6.dp))
            .padding(3.dp)
            .border(1.dp, colors.stampRed, RoundedCornerShape(4.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = if (detail != null) "$text $detail" else text }
    ) {
        Text(
            text,
            color = colors.stampRed,
            style = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = 26.sp, letterSpacing = 4.sp)
        )
        if (detail != null) {
            Text(detail, color = colors.stampRed, style = Orion.type.stamp)
        }
    }
}
