package com.topnotchlock.workorder.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.ui.theme.LocalAppearance
import com.topnotchlock.workorder.ui.theme.Orion
import kotlin.random.Random

/*
 * Orion design system, paper-and-clipboard edition.
 *
 * Everything on screen is one of three layers:
 *   board  - the brown clipboard backing (ClipboardBackground)
 *   paper  - sheets clipped to it (PaperSheet) holding form-line fields and rows
 *   metal  - the clip at the top and the deadbolt navigation (DeadboltNav.kt)
 *
 * Rules every component here follows: no fixed widths (callers size with weights or
 * fillMaxWidth), every tappable thing is at least 48dp tall, text is in sp.
 */

enum class OrionButtonStyle { Primary, Secondary, Destructive, Plain }

// ---------------------------------------------------------------------------------------
// Board
// ---------------------------------------------------------------------------------------

/** The clipboard: pressed-board gradient, a fixed speckle texture and a slow light sweep. */
@Composable
fun ClipboardBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = Orion.colors
    val ambient = LocalAppearance.current.ambientMotion
    val sweep = if (ambient) {
        val transition = rememberInfiniteTransition(label = "board")
        val value by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
            label = "sweep"
        )
        value
    } else {
        0.3f
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val base = Brush.verticalGradient(listOf(colors.board, colors.boardShade))
                // Fixed seed: the grain never changes between frames or recompositions.
                val random = Random(1983)
                val speckles = List(520) {
                    Triple(
                        Offset(random.nextFloat() * size.width, random.nextFloat() * size.height),
                        1f + random.nextFloat() * 2.2f,
                        random.nextBoolean()
                    )
                }
                val light = Color.White.copy(alpha = if (colors.isDark) 0.035f else 0.07f)
                val shade = Color.Black.copy(alpha = if (colors.isDark) 0.16f else 0.08f)
                onDrawBehind {
                    drawRect(base)
                    speckles.forEach { (at, length, isLight) ->
                        drawRect(if (isLight) light else shade, at, Size(length * 2.4f, 1.2f))
                    }
                    val x = size.width * sweep
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = if (colors.isDark) 0.035f else 0.08f), Color.Transparent),
                            start = Offset(x - size.width * 0.35f, 0f),
                            end = Offset(x + size.width * 0.35f, size.height)
                        )
                    )
                }
            }
    ) { content() }
}

/** The spring clip at the top of a clipboard, drawn in metal. Decorative. */
@Composable
fun ClipboardClip(modifier: Modifier = Modifier) {
    val colors = Orion.colors
    Canvas(modifier = modifier.size(width = 132.dp, height = 30.dp)) {
        val body = Brush.verticalGradient(listOf(colors.metal, colors.metalShade))
        // Base bar
        drawRoundRect(body, Offset(0f, size.height * 0.42f), Size(size.width, size.height * 0.58f), CornerRadius(8.dp.toPx()))
        // Raised handle
        val handleWidth = size.width * 0.44f
        drawRoundRect(
            body,
            Offset((size.width - handleWidth) / 2f, 0f),
            Size(handleWidth, size.height * 0.7f),
            CornerRadius(10.dp.toPx())
        )
        // Hanging hole
        drawCircle(colors.boardShade, radius = 4.dp.toPx(), center = Offset(size.width / 2f, size.height * 0.26f))
        // Top highlight
        drawLine(Color.White.copy(alpha = 0.45f), Offset(10.dp.toPx(), size.height * 0.5f), Offset(size.width - 10.dp.toPx(), size.height * 0.5f), 1.dp.toPx())
    }
}

// ---------------------------------------------------------------------------------------
// Screen scaffold
// ---------------------------------------------------------------------------------------

/**
 * Header shared by every screen: the metal clip, an optional back button, the title
 * written on the board and optional actions. Handles the status-bar inset itself.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = Orion.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.TopCenter) {
            ClipboardClip()
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = if (onBack != null) 4.dp else 20.dp, end = 8.dp, top = 2.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                OrionIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack, tint = colors.onBoard)
            }
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    title,
                    style = Orion.type.screenTitle,
                    color = colors.onBoard,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (subtitle != null) {
                    Text(subtitle, style = Orion.type.caption, color = colors.onBoard.copy(alpha = 0.8f))
                }
            }
            actions()
        }
    }
}

@Composable
fun OrionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Orion.colors.ink,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "icon")
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(interaction, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.35f), modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale })
    }
}

// ---------------------------------------------------------------------------------------
// Paper
// ---------------------------------------------------------------------------------------

/**
 * A sheet of paper on the board. With [stacked] a second sheet peeks out underneath,
 * slightly askew, the way forms sit on a real clipboard.
 */
@Composable
fun PaperSheet(
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Orion.colors
    val shape = RoundedCornerShape(3.dp)
    Box(modifier) {
        if (stacked) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = 3.dp)
                    .offset(y = 4.dp)
                    .rotate(0.6f)
                    .background(colors.paperEdge, shape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(if (colors.isDark) 2.dp else 4.dp, shape)
                .background(colors.paper, shape)
                .border(1.dp, colors.paperEdge, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

/** Printed-form section heading with a double rule under it. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    val colors = Orion.colors
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text.uppercase(),
                style = Orion.type.section,
                color = colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.ink))
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.ink.copy(alpha = 0.5f)))
    }
}

@Composable
fun PaperRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Orion.colors.rule))
}

/** Helper/explanatory text on paper. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = Orion.colors.inkSecondary) {
    Text(text, style = Orion.type.caption, color = color, modifier = modifier)
}

/**
 * A fill-in-the-blank form line: small printed label, typewriter value, ruled line under
 * it. [flagged] paints a highlighter stroke behind the value (used for fields the
 * extraction couldn't find).
 */
@Composable
fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    flagged: Boolean = false,
    placeholder: String = "",
    enabled: Boolean = true,
    textStyle: TextStyle = Orion.type.typed,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supporting: String? = null
) {
    val colors = Orion.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ruleColor = when {
        focused -> colors.accent
        flagged -> colors.warning
        else -> colors.ink.copy(alpha = 0.55f)
    }
    val ruleWidth by animateDpAsState(if (focused) 2.dp else 1.dp, label = "rule")
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label.uppercase(), style = Orion.type.label, color = if (flagged) colors.warning else colors.inkSecondary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            textStyle = textStyle.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboardOptions,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .drawBehind {
                            if (flagged) {
                                drawRoundRect(
                                    colors.marker.copy(alpha = if (colors.isDark) 0.55f else 0.45f),
                                    Offset(0f, 6.dp.toPx()),
                                    Size(size.width, size.height - 10.dp.toPx()),
                                    CornerRadius(2.dp.toPx())
                                )
                            }
                            val y = size.height - ruleWidth.toPx() / 2f
                            drawLine(ruleColor, Offset(0f, y), Offset(size.width, y), ruleWidth.toPx())
                        }
                        .padding(horizontal = if (flagged) 6.dp else 0.dp, vertical = 10.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = textStyle, color = colors.inkTertiary)
                    }
                    inner()
                }
            }
        )
        if (supporting != null) {
            Spacer(Modifier.height(3.dp))
            Text(supporting, style = Orion.type.caption, color = if (flagged) colors.warning else colors.inkTertiary)
        }
    }
}

/**
 * Looks like a [FormField] but opens a menu. The menu content is supplied by the caller
 * (DropdownMenuItem rows); call the provided `close` when one is picked.
 */
@Composable
fun FormPicker(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    placeholder: String = "Select",
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val colors = Orion.colors
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label.uppercase(), style = Orion.type.label, color = colors.inkSecondary)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.DropdownList, onClickLabel = "Choose $label") { expanded = true }
                    .drawBehind {
                        val y = size.height - 0.5.dp.toPx()
                        drawLine(colors.ink.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    value.ifBlank { placeholder },
                    style = Orion.type.typed,
                    color = if (value.isBlank()) colors.inkTertiary else colors.ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = colors.ink)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 240.dp).background(colors.paper)
            ) {
                menu { expanded = false }
            }
        }
    }
}

/** A tappable row on paper: title, optional subtitle, optional leading/trailing content. */
@Composable
fun PaperRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = Orion.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(if (selected) colors.fill else Color.Transparent)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Orion.type.bodyStrong, color = colors.ink)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = Orion.type.caption, color = colors.inkSecondary)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (showChevron) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary)
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val colors = Orion.colors
    PaperRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        onClick = if (enabled) ({ onCheckedChange(!checked) }) else null,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.accent,
                    checkedThumbColor = colors.onAccent,
                    uncheckedTrackColor = colors.fill,
                    uncheckedThumbColor = colors.inkTertiary,
                    uncheckedBorderColor = colors.rule
                )
            )
        }
    )
}

// ---------------------------------------------------------------------------------------
// Buttons, badges, segmented control
// ---------------------------------------------------------------------------------------

/** Springy button. Fills the width it is given; never sets its own width. */
@Composable
fun OrionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: OrionButtonStyle = OrionButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val colors = Orion.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    val shape = RoundedCornerShape(6.dp)
    val content = when (style) {
        OrionButtonStyle.Primary -> colors.onAccent
        OrionButtonStyle.Secondary -> colors.ink
        OrionButtonStyle.Destructive -> colors.stampRed
        OrionButtonStyle.Plain -> colors.accent
    }
    val alpha = if (enabled) 1f else 0.45f
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .defaultMinSize(minHeight = 52.dp)
            .then(
                when (style) {
                    OrionButtonStyle.Primary -> Modifier
                        .shadow(if (pressed) 0.dp else 2.dp, shape)
                        .background(colors.accent, shape)
                        .drawBehind {
                            // Darker lower edge: reads as a pressed-in stamp pad.
                            drawRoundRect(
                                Color.Black.copy(alpha = 0.16f),
                                Offset(0f, size.height - 4.dp.toPx()),
                                Size(size.width, 4.dp.toPx()),
                                CornerRadius(6.dp.toPx())
                            )
                        }
                    OrionButtonStyle.Secondary -> Modifier.border(1.5.dp, colors.ink, shape)
                    OrionButtonStyle.Destructive -> Modifier.border(1.5.dp, colors.stampRed, shape)
                    OrionButtonStyle.Plain -> Modifier
                }
            )
            .clip(shape)
            .clickable(interaction, LocalIndication.current, enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Orion.type.button, color = content, textAlign = TextAlign.Center)
    }
}

/** Rubber-stamp style badge: bordered, slightly rotated, all caps. */
@Composable
fun StampBadge(text: String, modifier: Modifier = Modifier, color: Color = Orion.colors.stampRed, rotation: Float = -3f) {
    Text(
        text.uppercase(),
        style = Orion.type.stamp,
        color = color,
        maxLines = 1,
        modifier = modifier
            .rotate(rotation)
            .border(1.5.dp, color, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

/** Sliding-pill segmented control. Each segment is an equal share of the available width. */
@Composable
fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Orion.colors
    val shape = RoundedCornerShape(8.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.fill, shape)
            .border(1.dp, colors.rule, shape)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segment: Dp = maxWidth / count
        val index = options.indexOf(selected).coerceAtLeast(0)
        val thumbX by animateDpAsState(segment * index, spring(dampingRatio = 0.75f, stiffness = 500f), label = "thumb")
        Box(
            Modifier
                .offset(x = thumbX)
                .width(segment)
                .height(42.dp)
                .shadow(1.dp, RoundedCornerShape(6.dp))
                .background(colors.paper, RoundedCornerShape(6.dp))
        )
        Row(Modifier.fillMaxSize()) {
            options.forEach { option ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.RadioButton) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label(option),
                        style = Orion.type.bodyStrong,
                        color = if (option == selected) colors.ink else colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Error line written in stamp red. */
@Composable
fun ErrorNote(text: String, modifier: Modifier = Modifier) {
    val colors = Orion.colors
    Row(
        modifier
            .fillMaxWidth()
            .border(1.dp, colors.stampRed, RoundedCornerShape(3.dp))
            .padding(10.dp)
    ) {
        Text(text, style = Orion.type.caption, color = colors.stampRed)
    }
}

/** Dashed tear-off line between parts of a form. */
@Composable
fun TearLine(modifier: Modifier = Modifier) {
    val color = Orion.colors.rule
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        var x = 0f
        val dash = 6.dp.toPx()
        while (x < size.width) {
            drawLine(color, Offset(x, 0f), Offset((x + dash).coerceAtMost(size.width), 0f), 1.dp.toPx())
            x += dash * 2
        }
    }
}

/** Outline used by empty states: a dashed "place stamp here" box. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    val colors = Orion.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    colors.rule,
                    style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = Orion.type.sheetTitle, color = colors.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = Orion.type.caption, color = colors.inkSecondary, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}
