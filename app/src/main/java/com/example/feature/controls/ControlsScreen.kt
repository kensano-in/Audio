package com.example.feature.controls

import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ButtonAction
import com.example.ui.VerlynViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerlynCard
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerlynElectricBlue
import com.example.ui.theme.VerlynElevated
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynWarning

@Composable
fun ControlsScreen(
    viewModel: VerlynViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val media by viewModel.mediaState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val artBitmap = remember(media.artBytes) {
        media.artBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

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
                    Text("MEDIA & INPUT", style = MaterialTheme.typography.labelSmall, color = VerlynElectricBlue)
                    Text("Controls", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            // Media Control Center
            item {
                VerlynCard(accentGlow = media.isPlaying) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Media Control Center", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        StatusPill(
                            label = if (media.hasNotificationAccess) {
                                if (media.isPlaying) "PLAYING" else "READY"
                            } else "ACCESS OFF",
                            tone = if (media.hasNotificationAccess && media.isPlaying) StatusTone.CONNECTED
                            else if (media.hasNotificationAccess) StatusTone.ACTIVE
                            else StatusTone.WARNING,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (!media.hasNotificationAccess) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = VerlynWarning, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable Notification Listener (Opt-In)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "Required by Android so VERLYN can read active media sessions (Spotify, YouTube Music, etc.) and send playback controls. No notifications are stored or transmitted.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerlynTextSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A0C0B)),
                            modifier = Modifier.testTag("controls_enable_media_listener"),
                        ) {
                            Text("Open Listener Settings")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VerlynElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (artBitmap != null) {
                                    Image(
                                        bitmap = artBitmap,
                                        contentDescription = "Album artwork",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VerlynElectricBlue)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = media.title.ifBlank { "No Track Playing" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = media.artist.ifBlank { "Start Spotify, YouTube Music, or any player" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerlynTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (media.appLabel.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(media.appLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = VerlynElectricBlue)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = viewModel::mediaPrevious,
                                modifier = Modifier.testTag("controls_prev_btn"),
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.width(18.dp))
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(VerlynElectricBlue),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconButton(
                                    onClick = viewModel::mediaTogglePlayPause,
                                    modifier = Modifier.fillMaxSize().testTag("controls_play_pause_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(18.dp))
                            IconButton(
                                onClick = viewModel::mediaNext,
                                modifier = Modifier.testTag("controls_next_btn"),
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 12.dp))

                    // System Media Volume Slider
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = VerlynTextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Media Volume", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("${media.musicVolume} / ${media.musicMaxVolume}", style = MonoCodeStyle, color = VerlynElectricBlue)
                    }
                    Slider(
                        value = media.musicVolume.toFloat(),
                        onValueChange = { viewModel.setMusicVolume(it.toInt()) },
                        valueRange = 0f..media.musicMaxVolume.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = VerlynElectricBlue,
                        ),
                        modifier = Modifier.testTag("controls_volume_slider"),
                    )
                }
            }

            // EQ Scroll Mode & Command Mode
            item {
                SectionHeader(title = "EQ Scroll & Command Mode", subtitle = "Debounced switching with accidental-tap guards")
            }
            item {
                VerlynCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EQ Scroll Mode", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Cycle saved EQ presets safely with cooldown guard.", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                        }
                        Switch(
                            checked = prefs.eqScrollEnabled,
                            onCheckedChange = { on -> viewModel.updateSettings { it.copy(eqScrollEnabled = on) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = VerlynElectricBlue),
                            modifier = Modifier.testTag("controls_eq_scroll_switch"),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Cooldown Guard", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                        Text("${prefs.eqScrollCooldownMs} ms", style = MonoCodeStyle, color = VerlynElectricBlue)
                    }
                    Slider(
                        value = prefs.eqScrollCooldownMs.toFloat(),
                        onValueChange = { ms -> viewModel.updateSettings { it.copy(eqScrollCooldownMs = ms.toLong()) } },
                        valueRange = 400f..3500f,
                        colors = SliderDefaults.colors(activeTrackColor = VerlynElectricBlue, thumbColor = Color.White),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = viewModel::triggerEqScrollCycle,
                        modifier = Modifier.fillMaxWidth().testTag("controls_eq_scroll_test"),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cycle Next EQ Preset Now")
                    }

                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Command Mode", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Assign quick software actions to supported media events.", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                        }
                        Switch(
                            checked = prefs.commandModeEnabled,
                            onCheckedChange = { on -> viewModel.updateSettings { it.copy(commandModeEnabled = on) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = VerlynElectricBlue),
                        )
                    }
                }
            }

            // Physical Button Mapping (Honest Android-interceptable subset)
            item {
                SectionHeader(title = "Button Mappings", subtitle = "Configurable actions for supported AVRCP / MediaSession events")
            }
            item {
                VerlynCard {
                    MappingRow(
                        label = "Double Press (Multi-Function)",
                        selected = prefs.doublePressAction,
                        onSelect = { act -> viewModel.updateSettings { it.copy(doublePressAction = act) } },
                        onTrigger = { viewModel.performButtonAction(prefs.doublePressAction) },
                    )
                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 10.dp))
                    MappingRow(
                        label = "Triple Press (Multi-Function)",
                        selected = prefs.triplePressAction,
                        onSelect = { act -> viewModel.updateSettings { it.copy(triplePressAction = act) } },
                        onTrigger = { viewModel.performButtonAction(prefs.triplePressAction) },
                    )
                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 10.dp))
                    MappingRow(
                        label = "Long Hold Command",
                        selected = prefs.longPressAction,
                        onSelect = { act -> viewModel.updateSettings { it.copy(longPressAction = act) } },
                        onTrigger = { viewModel.performButtonAction(prefs.longPressAction) },
                    )
                }
            }

            // Hardware Limitation Disclosure
            item {
                VerlynCard(elevated = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = VerlynWarning, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("FIRMWARE BOUNDARY", style = MaterialTheme.typography.labelSmall, color = VerlynWarning)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "The JBL Tune 770NC Power/Pairing slider and dedicated ANC/Ambient button run directly inside headset firmware and are not exposed to Android apps for remapping. Single-press Play/Pause and Volume +/- remain available via standard AVRCP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VerlynTextSecondary,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MappingRow(
    label: String,
    selected: ButtonAction,
    onSelect: (ButtonAction) -> Unit,
    onTrigger: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                text = "RUN",
                style = MaterialTheme.typography.labelSmall,
                color = VerlynElectricBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(VerlynElevated)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ButtonAction.entries) { action ->
                FilterChip(
                    selected = action == selected,
                    onClick = { onSelect(action) },
                    label = { Text(action.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VerlynElectricBlue,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = onTrigger, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Text("Test Action: ${selected.label}", style = MaterialTheme.typography.labelSmall)
        }
    }
}
