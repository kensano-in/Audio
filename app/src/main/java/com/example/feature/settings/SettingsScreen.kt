package com.example.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AutomationTrigger
import com.example.ui.VerlynViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerlynCard
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerlynElectricBlue
import com.example.ui.theme.VerlynError
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynTextSecondary

@Composable
fun SettingsScreen(
    viewModel: VerlynViewModel,
    onRequestBluetoothPermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val rules by viewModel.automationRules.collectAsStateWithLifecycle()

    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var ruleName by remember { mutableStateOf("") }
    var ruleTrigger by remember { mutableStateOf(AutomationTrigger.ON_CONNECT) }
    var ruleProfileId by remember { mutableStateOf("gaming") }
    var importJson by remember { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("PROFILES & SYSTEM", style = MaterialTheme.typography.labelSmall, color = VerlynElectricBlue)
                    Text("Settings", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            // Audio Usage Profiles
            item {
                SectionHeader(title = "Audio Profiles", subtitle = "Switch complete DSP + EQ setups in one tap")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { profile ->
                        val selected = profile.id == prefs.activeProfileId
                        val icon = when (profile.iconKey) {
                            "sports_esports" -> Icons.Rounded.SportsEsports
                            "movie" -> Icons.Rounded.Movie
                            "center_focus_strong" -> Icons.Rounded.CenterFocusStrong
                            "bedtime" -> Icons.Rounded.Bedtime
                            else -> Icons.Rounded.MusicNote
                        }
                        VerlynCard(
                            elevated = selected,
                            borderColor = if (selected) VerlynElectricBlue else VerlynOutline,
                            onClick = { viewModel.activateProfile(profile) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = if (selected) VerlynElectricBlue else VerlynTextSecondary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(profile.description, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                                }
                                if (selected) {
                                    StatusPill("ACTIVE", StatusTone.ACTIVE)
                                }
                            }
                        }
                    }
                }
            }

            // Smart Automation Rules
            item {
                SectionHeader(
                    title = "Smart Automation",
                    subtitle = "${rules.size} custom rule(s)",
                    trailing = {
                        IconButton(
                            onClick = {
                                ruleName = ""
                                showAddRuleDialog = true
                            },
                            modifier = Modifier.testTag("settings_add_rule_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add automation rule", tint = VerlynElectricBlue)
                        }
                    },
                )
            }
            if (rules.isEmpty()) {
                item {
                    VerlynCard {
                        Text(
                            "Add a rule to auto-select Music, Gaming, Movie, Focus, or Night mode when headphones connect, playback begins, or battery runs low.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VerlynTextSecondary,
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    VerlynCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${rule.triggerType.label} → ${rule.actionProfileId.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { viewModel.toggleAutomationRule(rule.id, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = VerlynElectricBlue),
                            )
                            IconButton(onClick = { viewModel.deleteAutomationRule(rule.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete rule", tint = VerlynError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Opt-in Permissions Center
            item {
                SectionHeader(title = "Permissions & Setup", subtitle = "Opt-in access with clear explanations")
            }
            item {
                VerlynCard {
                    PermissionRow(
                        title = "Bluetooth Nearby Devices",
                        description = "Reads paired JBL Tune 770NC state, profiles, and GATT services.",
                        granted = perms.bluetoothConnect && perms.bluetoothScan,
                        onAction = onRequestBluetoothPermissions,
                    )
                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 10.dp))
                    PermissionRow(
                        title = "Notifications",
                        description = "Used only for optional low-battery alerts and foreground monitor status.",
                        granted = perms.postNotifications,
                        onAction = onRequestNotificationPermission,
                    )
                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 10.dp))
                    PermissionRow(
                        title = "Notification Listener (Media)",
                        description = "Enables live track info and controls for Spotify, YouTube Music, and players.",
                        granted = perms.notificationListener,
                        onAction = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        },
                    )
                }
            }

            // Preferences & Background Service
            item { SectionHeader(title = "App Preferences", subtitle = "Stored locally via DataStore") }
            item {
                VerlynCard {
                    ToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile ticks on preset and control changes",
                        checked = prefs.hapticsEnabled,
                        onChange = { on -> viewModel.updateSettings { it.copy(hapticsEnabled = on) } },
                    )
                    ToggleRow(
                        title = "Smooth Animations",
                        subtitle = "Connection pulse halo and spring transitions",
                        checked = prefs.smoothAnimations,
                        onChange = { on -> viewModel.updateSettings { it.copy(smoothAnimations = on) } },
                    )
                    ToggleRow(
                        title = "Foreground Monitor Service",
                        subtitle = "Minimal connectedDevice service for ongoing state visibility",
                        checked = prefs.foregroundServiceEnabled,
                        onChange = viewModel::setForegroundServiceEnabled,
                    )
                    ToggleRow(
                        title = "Low-Battery Alerts",
                        subtitle = "Notify when headset reports low charge",
                        checked = prefs.lowBatteryAlertsEnabled,
                        onChange = { on -> viewModel.updateSettings { it.copy(lowBatteryAlertsEnabled = on) } },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Alert Threshold", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                        Text("${prefs.lowBatteryThreshold}%", style = MonoCodeStyle, color = VerlynElectricBlue)
                    }
                    Slider(
                        value = prefs.lowBatteryThreshold.toFloat(),
                        onValueChange = { v -> viewModel.updateSettings { it.copy(lowBatteryThreshold = v.toInt()) } },
                        valueRange = 5f..40f,
                        colors = SliderDefaults.colors(activeTrackColor = VerlynElectricBlue, thumbColor = Color.White),
                    )
                    ToggleRow(
                        title = "Redact MAC Address in Exports",
                        subtitle = "Protects device identifiers in reports and logs",
                        checked = prefs.redactExports,
                        onChange = { on -> viewModel.updateSettings { it.copy(redactExports = on) } },
                    )
                }
            }

            // Export / Import / Reset
            item {
                VerlynCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val json = viewModel.exportSettingsJson()
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "VERLYN Settings")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        },
                                        "Export Settings JSON",
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = {
                                importJson = ""
                                showImportDialog = true
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("settings_reset_all_btn"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = VerlynError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset All Settings", color = VerlynError)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "VERLYN 0.5.0 · SHINKEN AUDIO · Local-only processing, zero cloud telemetry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VerlynTextSecondary,
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddRuleDialog) {
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            title = { Text("New Automation Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { ruleName = it },
                        label = { Text("Rule name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Trigger", style = MaterialTheme.typography.labelSmall, color = VerlynTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AutomationTrigger.entries) { trig ->
                            FilterChip(
                                selected = ruleTrigger == trig,
                                onClick = { ruleTrigger = trig },
                                label = { Text(trig.label.replace("When ", ""), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VerlynElectricBlue, selectedLabelColor = Color.White),
                            )
                        }
                    }
                    Text("Activate Profile", style = MaterialTheme.typography.labelSmall, color = VerlynTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(profiles) { prof ->
                            FilterChip(
                                selected = ruleProfileId == prof.id,
                                onClick = { ruleProfileId = prof.id },
                                label = { Text(prof.name.replace(" Mode", ""), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VerlynElectricBlue, selectedLabelColor = Color.White),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addAutomationRule(ruleName, ruleTrigger, "", ruleProfileId, true)
                    showAddRuleDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRuleDialog = false }) { Text("Cancel") } },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Settings JSON") },
            text = {
                OutlinedTextField(
                    value = importJson,
                    onValueChange = { importJson = it },
                    label = { Text("Paste verlyn.settings.v1 JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importSettingsJson(importJson)
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset VERLYN Settings?") },
            text = { Text("This restores default EQ, profile, and privacy toggles. Custom saved presets stay intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllSettings()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerlynError),
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(description, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
        }
        if (granted) {
            StatusPill("GRANTED", StatusTone.CONNECTED)
        } else {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = VerlynElectricBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) { Text("Allow", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = VerlynElectricBlue),
        )
    }
}
