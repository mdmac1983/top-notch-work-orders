@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.topnotchlock.workorder.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.data.CHANGELOG
import com.topnotchlock.workorder.data.ChangelogEntry
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.AdaptiveSheets
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.Gap
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.OdometerText
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.OrionIconButton
import com.topnotchlock.workorder.ui.components.PaperRow
import com.topnotchlock.workorder.ui.components.PaperRule
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.ScrollBody
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.SegmentedChoice
import com.topnotchlock.workorder.ui.components.StampBadge
import com.topnotchlock.workorder.ui.components.SwitchRow
import com.topnotchlock.workorder.ui.nav.Routes
import com.topnotchlock.workorder.ui.theme.AccentColor
import com.topnotchlock.workorder.ui.theme.Orion
import com.topnotchlock.workorder.ui.theme.TextSize
import com.topnotchlock.workorder.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(viewModel: MainViewModel, onEditCompany: (String) -> Unit) {
    val context = LocalContext.current
    val colors = Orion.colors
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val generator = viewModel.woNumberGenerator
    val appearance = viewModel.appearance
    val companies = viewModel.companies

    var prefix by rememberSaveable { mutableStateOf(generator.prefix) }
    var nextNumber by rememberSaveable { mutableStateOf(generator.nextNumber.toString()) }
    var showAllVersions by rememberSaveable { mutableStateOf(false) }

    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
            ?: CHANGELOG.firstOrNull()?.version ?: "?"
    }

    ClipboardScreen(title = "Settings") {
        ScrollBody {
            AdaptiveSheets(
                sheets = listOf(
                    // ---- Company profiles ----
                    {
                        PaperSheet(stacked = true) {
                            SectionLabel("Company profiles")
                            Gap()
                            Note(
                                "Each profile has its own name, phone, address and logo, and all of it prints in the " +
                                    "work order header. Pick the profile per work order on the Review screen. The " +
                                    "starred profile is the default for new work orders."
                            )
                            Gap(4.dp)
                            companies.forEach { company ->
                                val isDefault = company.id == viewModel.defaultCompanyId
                                PaperRow(
                                    title = company.name,
                                    subtitle = company.summary(),
                                    leading = {
                                        OrionIconButton(
                                            icon = if (isDefault) Icons.Filled.Star else Icons.Filled.StarBorder,
                                            contentDescription = if (isDefault) "${company.name} is the default" else "Make ${company.name} the default",
                                            onClick = { viewModel.setDefaultCompany(company.id) },
                                            tint = if (isDefault) colors.accent else colors.inkTertiary
                                        )
                                    },
                                    showChevron = true,
                                    onClick = { onEditCompany(company.id) }
                                )
                                PaperRule()
                            }
                            Gap(12.dp)
                            OrionButton(
                                text = "Add company profile",
                                onClick = { onEditCompany(Routes.NEW_COMPANY) },
                                style = OrionButtonStyle.Secondary,
                                icon = Icons.Filled.Add,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    // ---- Numbering ----
                    {
                        PaperSheet {
                            SectionLabel("Work order numbering")
                            Gap()
                            Note("Work orders are numbered PREFIX-NUMBER and count up automatically each time you start one.")
                            Gap()
                            Text("NEXT WORK ORDER #", style = Orion.type.label, color = colors.inkSecondary)
                            OdometerText(
                                listOf(prefix.trim(), nextNumber.ifBlank { "0" }).filter { it.isNotEmpty() }.joinToString("-")
                            )
                            FormField(label = "Prefix", value = prefix, onValueChange = { prefix = it.take(12) })
                            FormField(
                                label = "Next work order number",
                                value = nextNumber,
                                onValueChange = { text -> nextNumber = text.filter { it.isDigit() }.take(9) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Gap(10.dp)
                            val changed = prefix != generator.prefix || nextNumber != generator.nextNumber.toString()
                            OrionButton(
                                text = "Save numbering",
                                onClick = {
                                    generator.prefix = prefix.trim()
                                    nextNumber.toIntOrNull()?.let { generator.nextNumber = it }
                                    prefix = generator.prefix
                                    nextNumber = generator.nextNumber.toString()
                                    viewModel.refreshWoPreview()
                                    scope.launch { snackbar.showSnackbar("Numbering saved. Next: ${viewModel.nextWoNumberPreview}") }
                                },
                                enabled = changed && nextNumber.toIntOrNull() != null,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    // ---- Appearance ----
                    {
                        PaperSheet {
                            SectionLabel("Appearance")
                            Gap(10.dp)
                            Text("THEME", style = Orion.type.label, color = colors.inkSecondary)
                            Gap(6.dp)
                            SegmentedChoice(
                                options = ThemeMode.entries,
                                selected = appearance.themeMode,
                                label = { it.label },
                                onSelect = { viewModel.updateAppearance(appearance.copy(themeMode = it)) }
                            )
                            Gap(14.dp)
                            Text("ACCENT COLOR  •  ${appearance.accent.label.uppercase()}", style = Orion.type.label, color = colors.inkSecondary)
                            Gap(6.dp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AccentColor.entries.forEach { accent ->
                                    val isSelected = accent == appearance.accent
                                    val swatch = if (colors.isDark) accent.dark else accent.light
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .selectable(selected = isSelected, role = Role.RadioButton) {
                                                viewModel.updateAppearance(appearance.copy(accent = accent))
                                            }
                                            .semantics { contentDescription = accent.label },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            Modifier
                                                .size(if (isSelected) 40.dp else 34.dp)
                                                .background(swatch, CircleShape)
                                                .border(if (isSelected) 3.dp else 1.dp, if (isSelected) colors.ink else colors.rule, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            Gap(14.dp)
                            Text("TEXT SIZE", style = Orion.type.label, color = colors.inkSecondary)
                            Gap(6.dp)
                            SegmentedChoice(
                                options = TextSize.entries,
                                selected = appearance.textSize,
                                label = { it.label },
                                onSelect = { viewModel.updateAppearance(appearance.copy(textSize = it)) }
                            )
                            Gap()
                            SwitchRow(
                                title = "Animated background",
                                subtitle = "A slow sweep of light across the clipboard",
                                checked = appearance.ambientMotion,
                                onCheckedChange = { viewModel.updateAppearance(appearance.copy(ambientMotion = it)) }
                            )
                        }
                    },
                    // ---- About / What's new ----
                    {
                        PaperSheet {
                            SectionLabel("About", trailing = { StampBadge("v$versionName", color = colors.ink, rotation = 0f) })
                            Gap()
                            Note(
                                "Top Notch Lock Work Orders. Check the version here after installing an update to " +
                                    "confirm you're on the latest build."
                            )
                            Gap(10.dp)
                            Column(Modifier.animateContentSize()) {
                                val entries = if (showAllVersions) CHANGELOG else CHANGELOG.take(1)
                                entries.forEach { entry -> ChangelogBlock(entry) }
                            }
                            OrionButton(
                                text = if (showAllVersions) "Show latest only" else "What's new in earlier versions",
                                onClick = { showAllVersions = !showAllVersions },
                                style = OrionButtonStyle.Plain,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                ),
                minColumnWidth = 360.dp,
                maxColumns = 2
            )
        }
    }
}

@Composable
private fun ChangelogBlock(entry: ChangelogEntry) {
    val colors = Orion.colors
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Version ${entry.version}", style = Orion.type.bodyStrong, color = colors.ink, modifier = Modifier.weight(1f))
            Text(entry.date, style = Orion.type.typed.copy(fontSize = Orion.type.caption.fontSize), color = colors.inkSecondary)
        }
        entry.notes.forEach { note ->
            Row(Modifier.padding(top = 4.dp)) {
                Text("•  ", style = Orion.type.caption, color = colors.inkSecondary)
                Text(note, style = Orion.type.caption, color = colors.inkSecondary, modifier = Modifier.weight(1f))
            }
        }
    }
}
