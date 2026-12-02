package com.topnotchlock.workorder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.ui.theme.Orion
import com.topnotchlock.workorder.ui.theme.OrionColors

/*
 * Deadbolt navigation.
 *
 * The bar is a lock plate with one strike slot per tab. The selected tab is marked by a
 * bolt (in the accent color) that slides along the plate and seats into that tab's slot.
 * Its two ends are driven by springs of different stiffness, so the bolt stretches as it
 * throws and snaps short when it locks.
 *
 * Three forms, picked by the caller from the window width:
 *   DeadboltNavBar              - bottom bar, phones
 *   DeadboltNavRail(wide=false) - icon rail, small tablets / landscape phones
 *   DeadboltNavRail(wide=true)  - permanent side navigation with labels, tablets
 */

data class NavTab(val route: String, val label: String, val icon: ImageVector)

private fun DrawScope.screw(center: Offset, colors: OrionColors) {
    val radius = 4.dp.toPx()
    drawCircle(colors.metalShade, radius, center)
    drawCircle(colors.metal, radius * 0.78f, center)
    drawLine(colors.metalShade, Offset(center.x - radius * 0.6f, center.y - radius * 0.3f), Offset(center.x + radius * 0.6f, center.y + radius * 0.3f), 1.2.dp.toPx())
}

@Composable
private fun boltBrush(vertical: Boolean): Brush {
    val accent = Orion.colors.accent
    val lit = Color(
        red = accent.red + (1f - accent.red) * 0.28f,
        green = accent.green + (1f - accent.green) * 0.28f,
        blue = accent.blue + (1f - accent.blue) * 0.28f
    )
    return if (vertical) Brush.horizontalGradient(listOf(lit, accent)) else Brush.verticalGradient(listOf(lit, accent))
}

/** Bolt position along the plate: fast leading edge, slow trailing edge. */
@Composable
private fun boltEdges(target: Dp): Pair<Dp, Dp> {
    val fast by animateDpAsState(target, spring(dampingRatio = 0.62f, stiffness = 620f), label = "boltLead")
    val slow by animateDpAsState(target, spring(dampingRatio = 0.85f, stiffness = 210f), label = "boltTrail")
    return minOf(fast, slow) to maxOf(fast, slow)
}

@Composable
private fun TabGlyph(tab: NavTab, selected: Boolean, showLabel: Boolean, horizontal: Boolean) {
    val colors = Orion.colors
    val tint by animateColorAsState(if (selected) colors.onAccent else colors.onPlate, tween(220), label = "tabTint")
    // Small "click" when the bolt seats.
    val click = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            click.snapTo(0.78f)
            click.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
    }
    val iconModifier = Modifier.size(24.dp).graphicsLayer { scaleX = click.value; scaleY = click.value }
    if (horizontal) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
            Icon(tab.icon, contentDescription = null, tint = tint, modifier = iconModifier)
            Spacer(Modifier.width(12.dp))
            Text(tab.label, style = Orion.type.bodyStrong, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(tab.icon, contentDescription = null, tint = tint, modifier = iconModifier)
            if (showLabel) {
                Text(tab.label, style = Orion.type.nav, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Bottom deadbolt bar for compact (phone) widths. */
@Composable
fun DeadboltNavBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Orion.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp, top = 4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(10.dp, shape)
                .background(Brush.verticalGradient(listOf(colors.plateEdge, colors.plate)), shape)
                .border(1.dp, colors.plateEdge, shape)
                .drawBehind {
                    screw(Offset(11.dp.toPx(), size.height / 2f), colors)
                    screw(Offset(size.width - 11.dp.toPx(), size.height / 2f), colors)
                }
                .padding(horizontal = 22.dp, vertical = 8.dp)
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val slot: Dp = maxWidth / count
            val gap = 3.dp
            val (lead, trail) = boltEdges(slot * selectedIndex.coerceIn(0, count - 1))

            // Strike slots, one per tab.
            Box(
                Modifier.fillMaxSize().drawBehind {
                    repeat(count) { i ->
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.3f),
                            Offset(slot.toPx() * i + gap.toPx(), 0f),
                            Size(slot.toPx() - gap.toPx() * 2, size.height),
                            CornerRadius(12.dp.toPx())
                        )
                    }
                }
            )
            // The bolt.
            Box(
                Modifier
                    .offset(x = lead + gap)
                    .width(trail - lead + slot - gap * 2)
                    .fillMaxHeight()
                    .shadow(3.dp, RoundedCornerShape(12.dp))
                    .background(boltBrush(vertical = false), RoundedCornerShape(12.dp))
                    .drawBehind {
                        // Machined grooves near each end of the bolt.
                        val groove = Color.Black.copy(alpha = 0.18f)
                        val inset = 7.dp.toPx()
                        drawLine(groove, Offset(inset, 6.dp.toPx()), Offset(inset, size.height - 6.dp.toPx()), 1.5.dp.toPx())
                        drawLine(groove, Offset(size.width - inset, 6.dp.toPx()), Offset(size.width - inset, size.height - 6.dp.toPx()), 1.5.dp.toPx())
                    }
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = index == selectedIndex, role = Role.Tab) {
                                if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        TabGlyph(tab, selected = index == selectedIndex, showLabel = true, horizontal = false)
                    }
                }
            }
        }
    }
}

/**
 * Side deadbolt navigation. [wide] = false is the rail (medium widths); [wide] = true is
 * the permanent side navigation with labels (expanded widths).
 */
@Composable
fun DeadboltNavRail(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    wide: Boolean,
    modifier: Modifier = Modifier,
    title: String = ""
) {
    val colors = Orion.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(20.dp)
    val tabHeight = if (wide) 56.dp else 68.dp
    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .width(if (wide) 228.dp else 88.dp)
                .fillMaxHeight()
                .shadow(10.dp, shape)
                .background(Brush.horizontalGradient(listOf(colors.plateEdge, colors.plate)), shape)
                .border(1.dp, colors.plateEdge, shape)
                .drawBehind {
                    screw(Offset(size.width / 2f, 11.dp.toPx()), colors)
                    screw(Offset(size.width / 2f, size.height - 11.dp.toPx()), colors)
                }
                .padding(horizontal = 8.dp, vertical = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            if (wide && title.isNotBlank()) {
                Text(
                    title,
                    style = Orion.type.sheetTitle,
                    color = colors.onPlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
                Spacer(Modifier.height(6.dp))
            }
            val count = tabs.size.coerceAtLeast(1)
            val gap = 3.dp
            val (lead, trail) = boltEdges(tabHeight * selectedIndex.coerceIn(0, count - 1))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(tabHeight * count)
                    .drawBehind {
                        repeat(count) { i ->
                            drawRoundRect(
                                Color.Black.copy(alpha = 0.3f),
                                Offset(0f, tabHeight.toPx() * i + gap.toPx()),
                                Size(size.width, tabHeight.toPx() - gap.toPx() * 2),
                                CornerRadius(12.dp.toPx())
                            )
                        }
                    }
            ) {
                Box(
                    Modifier
                        .offset(y = lead + gap)
                        .fillMaxWidth()
                        .height(trail - lead + tabHeight - gap * 2)
                        .shadow(3.dp, RoundedCornerShape(12.dp))
                        .background(boltBrush(vertical = true), RoundedCornerShape(12.dp))
                        .drawBehind {
                            val groove = Color.Black.copy(alpha = 0.18f)
                            val inset = 7.dp.toPx()
                            drawLine(groove, Offset(6.dp.toPx(), inset), Offset(size.width - 6.dp.toPx(), inset), 1.5.dp.toPx())
                            drawLine(groove, Offset(6.dp.toPx(), size.height - inset), Offset(size.width - 6.dp.toPx(), size.height - inset), 1.5.dp.toPx())
                        }
                )
                Column(Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, tab ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(tabHeight)
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(selected = index == selectedIndex, role = Role.Tab) {
                                    if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                },
                            contentAlignment = if (wide) Alignment.CenterStart else Alignment.Center
                        ) {
                            TabGlyph(tab, selected = index == selectedIndex, showLabel = true, horizontal = wide)
                        }
                    }
                }
            }
        }
    }
}
