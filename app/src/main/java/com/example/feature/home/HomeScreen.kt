package com.example.feature.home

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.VerlynFormatters
import com.example.domain.model.ConnectionState
import com.example.ui.VerlynViewModel
import com.example.ui.components.DarkOutlinedPillButton
import com.example.ui.components.HardwareGainSlider
import com.example.ui.components.HardwareLinearBar
import com.example.ui.components.HeadphoneStudioView
import com.example.ui.components.IndustrialModuleCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerlynCard
import com.example.ui.components.WhitePillButton
import com.example.ui.theme.HardwareKeyStyle
import com.example.ui.theme.HeroReadoutStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerlynBlack
import com.example.ui.theme.VerlynElevated
import com.example.ui.theme.VerlynEmerald
import com.example.ui.theme.VerlynEmeraldBright
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynPillWhiteText
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynWarning
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: VerlynViewModel,
    onNavigateToAudio: () -> Unit,
    onNavigateToControls: () -> Unit,
    onNavigateToDevice: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bt by viewModel.bluetoothState.collectAsStateWithLifecycle()
    val gatt by viewModel.gattState.collectAsStateWithLifecycle()
    val cdm by viewModel.companionState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val media by viewModel.mediaState.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()

    val activePreset = remember(presets, prefs.activePresetId) {
        presets.firstOrNull { it.id == prefs.activePresetId } ?: presets.firstOrNull()
    }

    val cdmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) {
        viewModel.refreshSystemState()
    }

    var earcupSheet by remember { mutableStateOf<String?>(null) }
    var showPresetSheet by remember { mutableStateOf(false) }

    val estHours = remember(bt.batteryPercent, prefs.ancAssumedOnForEstimate) {
        VerlynFormatters.estimateRemainingHours(bt.batteryPercent, prefs.ancAssumedOnForEstimate)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1410), VerlynBlack, VerlynBlack),
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Minimal Industrial Header (matching Aventho 100 / Dyson OnTrac vibe)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "VERLYN 0.5.0",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = (bt.activeDevice?.name ?: prefs.associatedDeviceName ?: "JBL TUNE 770NC").uppercase(),
                            style = HardwareKeyStyle,
                            color = VerlynEmerald,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = when (bt.connectionState) {
                                ConnectionState.CONNECTED -> "ONLINE"
                                ConnectionState.CONNECTING -> "LINKING"
                                ConnectionState.DISCONNECTED -> "OFFLINE"
                            },
                            tone = when (bt.connectionState) {
                                ConnectionState.CONNECTED -> StatusTone.CONNECTED
                                ConnectionState.CONNECTING -> StatusTone.ACTIVE
                                ConnectionState.DISCONNECTED -> StatusTone.NEUTRAL
                            },
                        )
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = VerlynTextSecondary)
                        }
                    }
                }
            }

            // Studio 2D Hero Render + Slim Battery Bar directly underneath (Aventho 100 signature layout)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HeadphoneStudioView(
                        connectionState = bt.connectionState,
                        batteryPercent = bt.batteryPercent,
                        smoothAnimations = prefs.smoothAnimations,
                        onLeftEarcupTap = { earcupSheet = "left" },
                        onRightEarcupTap = { earcupSheet = "right" },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = bt.batteryPercent?.let { "$it%" } ?: "—",
                            style = MonoCodeStyle,
                            color = if (bt.batteryPercent != null) Color.White else VerlynTextSecondary,
                        )
                        Text(
                            text = if (estHours != null) VerlynFormatters.formatHoursEstimate(estHours) else "NOT EXPOSED",
                            style = MonoCodeStyle,
                            color = VerlynTextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HardwareLinearBar(
                        fraction = (bt.batteryPercent ?: 0) / 100f,
                        color = if ((bt.batteryPercent ?: 100) <= prefs.lowBatteryThreshold) VerlynWarning else VerlynEmeraldBright,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        height = 4.dp,
                    )
                }
            }

            // Honest Disconnected / Companion Association Banner
            if (bt.connectionState == ConnectionState.DISCONNECTED) {
                item {
                    IndustrialModuleCard(
                        keyLabel = "PAIRING_BRIDGE",
                        icon = Icons.Rounded.Bluetooth,
                    ) {
                        Text(
                            text = when {
                                !perms.bluetoothConnect -> "Bluetooth permission required to inspect your JBL Tune 770NC."
                                !perms.bluetoothEnabled -> "Turn on Bluetooth to detect paired headsets and live battery reports."
                                else -> "No headset connected. Pair via Bluetooth or link through CompanionDeviceManager for live presence monitoring."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = VerlynTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!perms.bluetoothConnect) {
                                WhitePillButton(
                                    text = "ALLOW BT",
                                    onClick = onRequestBluetoothPermissions,
                                    modifier = Modifier.weight(1f).testTag("home_grant_bt_button"),
                                )
                            } else {
                                WhitePillButton(
                                    text = "LINK 770NC",
                                    onClick = {
                                        viewModel.startCompanionAssociation { sender ->
                                            cdmLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("home_cdm_link_btn"),
                                )
                            }
                            DarkOutlinedPillButton(
                                text = "BT SETTINGS",
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                                },
                                modifier = Modifier.weight(1f).testTag("home_open_bt_settings_button"),
                            )
                        }
                    }
                }
            }

            // === EXACT INDUSTRIAL MODULE GRID (Screenshot 1: POWER_SUPPLY / AUDIO_MODE / OUTPUT_GAIN / CORE_SYSTEM) ===
            item {
                IndustrialModuleCard(
                    keyLabel = "POWER_SUPPLY",
                    icon = Icons.Rounded.BatteryStd,
                    onMoreClick = onNavigateToDevice,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = bt.batteryPercent?.let { "$it%" } ?: "—%",
                            style = HeroReadoutStyle,
                            color = Color.White,
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (bt.batteryPercent != null) "DISCHARGING" else "UNEXPOSED",
                                style = HardwareKeyStyle,
                                color = VerlynTextSecondary,
                            )
                            Text(
                                text = estHours?.let { "${it.roundToInt()}H EST" } ?: "NO REPORT",
                                style = MonoCodeStyle,
                                color = Color.White,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HardwareLinearBar(
                        fraction = (bt.batteryPercent ?: 0) / 100f,
                        color = if ((bt.batteryPercent ?: 100) <= prefs.lowBatteryThreshold) VerlynWarning else VerlynEmeraldBright,
                        height = 4.dp,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // AUDIO_MODE Card (matching Screenshot 1 dual ON/OFF white pill toggle)
                    IndustrialModuleCard(
                        keyLabel = "AUDIO_MODE",
                        icon = Icons.Rounded.GraphicEq,
                        onMoreClick = onNavigateToAudio,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "DSP ENGINE",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (prefs.eqEnabled) VerlynEmeraldBright else Color(0xFF4B5552)),
                            )
                        }
                        Text(
                            text = (activePreset?.name ?: "BALANCED").uppercase(),
                            style = HardwareKeyStyle,
                            color = VerlynTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (prefs.eqEnabled) {
                                WhitePillButton(
                                    text = "ON",
                                    onClick = { viewModel.toggleEqEnabled(true) },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).testTag("home_dsp_on_btn"),
                                )
                                DarkOutlinedPillButton(
                                    text = "OFF",
                                    onClick = { viewModel.toggleEqEnabled(false) },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).testTag("home_dsp_off_btn"),
                                )
                            } else {
                                DarkOutlinedPillButton(
                                    text = "ON",
                                    onClick = { viewModel.toggleEqEnabled(true) },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).testTag("home_dsp_on_btn"),
                                )
                                WhitePillButton(
                                    text = "OFF",
                                    onClick = { viewModel.toggleEqEnabled(false) },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).testTag("home_dsp_off_btn"),
                                )
                            }
                        }
                    }

                    // OUTPUT_GAIN Card (matching Screenshot 1 giant number + white bar thumb slider)
                    IndustrialModuleCard(
                        keyLabel = "OUTPUT_GAIN",
                        icon = Icons.Rounded.VolumeUp,
                        onMoreClick = onNavigateToControls,
                        modifier = Modifier.weight(1f),
                    ) {
                        val volPct = ((media.musicVolume.toFloat() / media.musicMaxVolume.coerceAtLeast(1)) * 100f).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "$volPct",
                                style = HeroReadoutStyle,
                                color = Color.White,
                            )
                            Text(
                                text = "%",
                                style = MonoCodeStyle,
                                color = VerlynTextSecondary,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HardwareGainSlider(
                            value = media.musicVolume.toFloat() / media.musicMaxVolume.coerceAtLeast(1),
                            onValueChange = { frac ->
                                viewModel.setMusicVolume((frac * media.musicMaxVolume).roundToInt())
                            },
                            testTag = "home_output_gain_slider",
                        )
                    }
                }
            }

            // CORE_SYSTEM & 2x2 Bento Shortcuts (matching Screenshots 1 & 6)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IndustrialModuleCard(
                        keyLabel = "CORE_SYSTEM",
                        icon = Icons.Rounded.Terminal,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = gatt.deviceInfo.firmwareRevision ?: if (cdm.associations.isNotEmpty()) "CDM LINKED" else "UNREAD",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = gatt.deviceInfo.modelNumber?.uppercase() ?: "FIRMWARE_REV",
                            style = HardwareKeyStyle,
                            color = VerlynTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DarkOutlinedPillButton(
                            text = "INSPECT GATT",
                            onClick = onNavigateToDevice,
                            active = gatt.state == ConnectionState.CONNECTED,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("home_inspect_gatt_btn"),
                        )
                    }

                    // Custom Key / ANC shortcut echoing Aventho dot-sequence bento card
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IndustrialModuleCard(
                            keyLabel = "CUSTOM_KEY",
                            icon = Icons.Rounded.Tune,
                            onClick = onNavigateToControls,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DotGroup(count = 1, active = true)
                                DotGroup(count = 2, active = prefs.eqScrollEnabled)
                                DotGroup(count = 3, active = prefs.commandModeEnabled)
                            }
                        }
                        IndustrialModuleCard(
                            keyLabel = "EQ_PRESET",
                            icon = Icons.Rounded.GraphicEq,
                            onClick = { showPresetSheet = true },
                        ) {
                            Text(
                                text = activePreset?.name ?: "Balanced",
                                style = MaterialTheme.typography.titleSmall,
                                color = VerlynEmeraldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HardwareLinearBar(fraction = if (prefs.eqEnabled) 0.72f else 0.0f, height = 3.dp)
                        }
                    }
                }
            }

            // Now Playing Compact Deck (matching Screenshot 2)
            item {
                VerlynCard(onClick = onNavigateToControls) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VerlynElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (media.isPlaying) VerlynEmeraldBright else VerlynTextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !media.hasNotificationAccess -> "Media Controls Locked"
                                    media.title.isNotBlank() -> media.title
                                    else -> "No Active Playback"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    !media.hasNotificationAccess -> "Enable Notification Listener in Controls"
                                    media.artist.isNotBlank() -> "${media.artist} · ${media.appLabel}"
                                    else -> "Spotify, YouTube Music & compatible players"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VerlynTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (media.hasNotificationAccess && media.activeSessionCount > 0) {
                            IconButton(onClick = viewModel::mediaTogglePlayPause) {
                                Icon(
                                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = viewModel::mediaNext) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = VerlynTextSecondary)
                            }
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Controls", tint = VerlynTextSecondary)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    if (earcupSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { earcupSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            if (earcupSheet == "right") {
                EarcupInfoSheetContent(
                    title = "Right Earcup — Physical Controls",
                    subtitle = "JBL Tune 770NC tactile button layout (hardware firmware controlled).",
                    rows = listOf(
                        Triple(Icons.Rounded.PowerSettingsNew, "Power / Pairing Slider", "Hold 2s: Power · Hold 5s: Pairing · Double-tap: Multipoint."),
                        Triple(Icons.Rounded.VolumeUp, "Volume + / −", "Tap: Volume step · Press & hold: Next / previous track."),
                        Triple(Icons.Rounded.PlayArrow, "Multi-Function Center", "1× Play/Pause · 2× Next · 3× Prev · Hold: Voice Assistant."),
                        Triple(Icons.Rounded.Tune, "ANC / Ambient Button", "Cycles ANC, Ambient Aware, TalkThru, or Off locally in headset."),
                    ),
                    note = "Android does not expose JBL proprietary ANC commands over standard Bluetooth. Use Controls for supported MediaSession mappings.",
                    onClose = { earcupSheet = null },
                )
            } else {
                EarcupInfoSheetContent(
                    title = "Left Earcup — Ports & Charging",
                    subtitle = "Charging and passive analog listening ports.",
                    rows = listOf(
                        Triple(Icons.Rounded.BatteryFull, "USB-C Speed Charge", "5 min charge ≈ 3h playback. Full rating: 44h ANC on / 70h off."),
                        Triple(Icons.Rounded.Cable, "3.5mm Aux Jack", "Passive wired playback works even when battery is empty."),
                    ),
                    note = "USB-C is charge-only on JBL Tune 770NC (no USB audio DAC exposed).",
                    onClose = { earcupSheet = null },
                )
            }
        }
    }

    if (showPresetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPresetSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text("Select EQ Preset", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = preset.id == prefs.activePresetId,
                            onClick = {
                                viewModel.selectPreset(preset)
                                showPresetSheet = false
                            },
                            label = { Text(preset.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = VerlynPillWhiteText,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                WhitePillButton(
                    text = "OPEN FULL EQUALIZER",
                    onClick = {
                        showPresetSheet = false
                        onNavigateToAudio()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun DotGroup(count: Int, active: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(count) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) VerlynEmeraldBright else Color(0xFF39423E)),
            )
        }
    }
}

@Composable
private fun EarcupInfoSheetContent(
    title: String,
    subtitle: String,
    rows: List<Triple<ImageVector, String, String>>,
    note: String,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
        HorizontalDivider(color = VerlynOutline)
        rows.forEach { (icon, name, desc) ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = VerlynEmeraldBright, modifier = Modifier.size(20.dp).padding(top = 2.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                }
            }
        }
        VerlynCard(elevated = true) {
            Text("HARDWARE HONESTY NOTE", style = HardwareKeyStyle, color = VerlynWarning)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = note, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
        }
        WhitePillButton(text = "DONE", onClick = onClose, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(20.dp))
    }
}
