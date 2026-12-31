package com.example.feature.device

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.StandardBleUuids
import com.example.core.common.VerlynFormatters
import com.example.domain.model.ConnectionState
import com.example.ui.VerlynViewModel
import com.example.ui.components.DarkOutlinedPillButton
import com.example.ui.components.HardwareLinearBar
import com.example.ui.components.IndustrialModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerlynCard
import com.example.ui.components.WhitePillButton
import com.example.ui.theme.HardwareKeyStyle
import com.example.ui.theme.HeroReadoutStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerlynEmerald
import com.example.ui.theme.VerlynEmeraldBright
import com.example.ui.theme.VerlynError
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynWarning

@Composable
fun DeviceScreen(
    viewModel: VerlynViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0 = Overview/CDM, 1 = Discovery, 2 = GATT Inspector
    val bt by viewModel.bluetoothState.collectAsStateWithLifecycle()
    val cdm by viewModel.companionState.collectAsStateWithLifecycle()
    val discovery by viewModel.discoveryState.collectAsStateWithLifecycle()
    val gatt by viewModel.gattState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val batteryHistory by viewModel.batteryHistory.collectAsStateWithLifecycle()
    val connectionEvents by viewModel.connectionEvents.collectAsStateWithLifecycle()
    val gattLogs by viewModel.gattLogs.collectAsStateWithLifecycle()

    val expandedServices = remember { mutableStateMapOf<String, Boolean>() }

    val cdmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) {
        viewModel.refreshSystemState()
    }

    // Auto-stop BLE scan when leaving Device screen
    DisposableEffect(Unit) {
        onDispose { viewModel.stopBleScan() }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("BLUETOOTH & HARDWARE INSPECTOR", style = HardwareKeyStyle, color = VerlynEmerald)
                    Text("Device", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Overview", "Discovery", "GATT").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3),
                            modifier = Modifier.testTag("device_tab_$idx"),
                        ) { Text(label, maxLines = 1) }
                    }
                }
            }

            when (tab) {
                0 -> {
                    // === OVERVIEW + COMPANION DEVICE MANAGER ===
                    item {
                        IndustrialModuleCard(
                            keyLabel = "COMPANION_DEVICE_MANAGER",
                            icon = Icons.Rounded.Link,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (cdm.associations.isNotEmpty()) "${cdm.associations.size} Linked" else "Not Associated",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                                StatusPill(
                                    label = if (cdm.isObservingPresence) "OBSERVING" else if (cdm.associations.isNotEmpty()) "LINKED" else "IDLE",
                                    tone = if (cdm.isObservingPresence) StatusTone.CONNECTED else if (cdm.associations.isNotEmpty()) StatusTone.ACTIVE else StatusTone.NEUTRAL,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Last event: ${cdm.lastPresenceEvent} (${VerlynFormatters.formatShortTime(cdm.lastEventAt)})",
                                style = MonoCodeStyle,
                                color = VerlynTextSecondary,
                            )
                            if (cdm.lastError != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(cdm.lastError!!, style = MaterialTheme.typography.bodySmall, color = VerlynError)
                            }
                            if (cdm.associations.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                cdm.associations.forEach { assoc ->
                                    HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(assoc.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(
                                                VerlynFormatters.maskMacAddress(assoc.macAddressUpper, prefs.redactExports),
                                                style = MonoCodeStyle,
                                                color = VerlynTextSecondary,
                                            )
                                        }
                                        StatusPill(
                                            label = if (assoc.isPresent) "IN RANGE" else "AWAY",
                                            tone = if (assoc.isPresent) StatusTone.CONNECTED else StatusTone.NEUTRAL,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DarkOutlinedPillButton(
                                            text = "OBSERVE",
                                            active = cdm.isObservingPresence,
                                            onClick = { viewModel.startObservingPresence(assoc.associationId, assoc.macAddressUpper) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        DarkOutlinedPillButton(
                                            text = "REMOVE",
                                            onClick = { viewModel.removeCompanionAssociation(assoc.associationId, assoc.macAddressUpper) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            WhitePillButton(
                                text = "ASSOCIATE JBL 770NC",
                                onClick = {
                                    viewModel.startCompanionAssociation { sender ->
                                        cdmLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("device_cdm_associate_btn"),
                            )
                        }
                    }

                    // Active Hardware Telemetry & DIS Info
                    item {
                        IndustrialModuleCard(
                            keyLabel = "CORE_SYSTEM",
                            icon = Icons.Rounded.Terminal,
                        ) {
                            InfoLine("Target Headset", bt.activeDevice?.name ?: prefs.associatedDeviceName ?: "JBL Tune 770NC")
                            InfoLine(
                                "Address",
                                VerlynFormatters.maskMacAddress(
                                    bt.activeDevice?.address ?: prefs.associatedDeviceAddress,
                                    prefs.redactExports,
                                ),
                            )
                            InfoLine("Profiles", bt.activeProfiles.joinToString(" · ").ifBlank { "None active" })
                            InfoLine("Manufacturer", gatt.deviceInfo.manufacturer ?: "Unread (open GATT)")
                            InfoLine("Model Number", gatt.deviceInfo.modelNumber ?: "Unread")
                            InfoLine("Firmware Rev", gatt.deviceInfo.firmwareRevision ?: "Unread")
                            InfoLine("Hardware Rev", gatt.deviceInfo.hardwareRevision ?: "Unread")
                            InfoLine("MTU / RSSI", "${gatt.mtuBytes?.let { "$it B" } ?: "—"} / ${gatt.rssiDbm?.let { "$it dBm" } ?: "—"}")
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WhitePillButton(
                                    text = "REFRESH",
                                    onClick = viewModel::refreshSystemState,
                                    modifier = Modifier.weight(1f),
                                )
                                DarkOutlinedPillButton(
                                    text = "EXPORT",
                                    onClick = {
                                        val report = viewModel.buildDeviceReport()
                                        context.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "VERLYN Device Report")
                                                    putExtra(Intent.EXTRA_TEXT, report)
                                                },
                                                "Export Device Report",
                                            ),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                DarkOutlinedPillButton(
                                    text = "CLEAR",
                                    onClick = viewModel::clearCachedTelemetry,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    // Battery & Telemetry Chart (Dyson exposure-chart aesthetic with emerald gradient)
                    item {
                        IndustrialModuleCard(
                            keyLabel = "POWER_SUPPLY",
                            icon = Icons.Rounded.BatteryFull,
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
                                Text(
                                    text = bt.batterySource.label.uppercase(),
                                    style = HardwareKeyStyle,
                                    color = VerlynEmerald,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            HardwareLinearBar(fraction = (bt.batteryPercent ?: 0) / 100f)
                            Spacer(modifier = Modifier.height(12.dp))
                            if (batteryHistory.isEmpty()) {
                                Text(
                                    "No battery samples logged yet. Connect via Bluetooth or GATT BAS (0x180F) to record real history.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerlynTextSecondary,
                                )
                            } else {
                                val pts = batteryHistory.reversed().map { it.percent.toFloat() }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF070A09)),
                                ) {
                                    val pad = 10.dp.toPx()
                                    val w = (size.width - pad * 2).coerceAtLeast(1f)
                                    val h = (size.height - pad * 2).coerceAtLeast(1f)
                                    if (pts.size == 1) {
                                        val y = pad + (1f - pts[0] / 100f) * h
                                        drawCircle(VerlynEmeraldBright, 5.dp.toPx(), Offset(size.width / 2f, y))
                                    } else {
                                        val path = Path()
                                        pts.forEachIndexed { idx, p ->
                                            val x = pad + (idx.toFloat() / (pts.size - 1)) * w
                                            val y = pad + (1f - (p / 100f).coerceIn(0f, 1f)) * h
                                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                        }
                                        val fill = Path().apply {
                                            addPath(path)
                                            lineTo(pad + w, pad + h)
                                            lineTo(pad, pad + h)
                                            close()
                                        }
                                        drawPath(
                                            fill,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(VerlynEmeraldBright.copy(alpha = 0.25f), Color.Transparent),
                                            ),
                                        )
                                        drawPath(path, VerlynEmeraldBright, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }
                    }

                    // Connection Event Log
                    item { SectionHeader(title = "Connection History", subtitle = "${connectionEvents.size} logged event(s)") }
                    if (connectionEvents.isEmpty()) {
                        item {
                            VerlynCard {
                                Text("No Bluetooth or CDM presence events logged yet.", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                            }
                        }
                    } else {
                        items(connectionEvents.take(20), key = { it.id }) { ev ->
                            VerlynCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ev.eventType} · ${ev.deviceName}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(VerlynFormatters.formatShortTime(ev.timestamp), style = MonoCodeStyle, color = VerlynEmerald)
                                }
                                Text("${ev.detail} (${ev.maskedAddress})", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                            }
                        }
                    }
                }

                1 -> {
                    // === DISCOVERY TAB (Bounded BLE Scan + Paired Devices) ===
                    item {
                        IndustrialModuleCard(
                            keyLabel = "BLE_DISCOVERY",
                            icon = Icons.Rounded.BluetoothSearching,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (discovery.isScanning) "Scanning (${discovery.scanElapsedSec}s / 12s)" else "Ready to Scan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                StatusPill(
                                    label = "${discovery.devices.size} FOUND",
                                    tone = if (discovery.isScanning) StatusTone.CONNECTED else StatusTone.NEUTRAL,
                                )
                            }
                            if (discovery.isScanning) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { discovery.scanElapsedSec / 12f },
                                    color = VerlynEmeraldBright,
                                    trackColor = Color(0xFF1F2623),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                                )
                            }
                            if (discovery.lastError != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(discovery.lastError!!, style = MaterialTheme.typography.bodySmall, color = VerlynError)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (discovery.isScanning) {
                                    DarkOutlinedPillButton(
                                        text = "STOP SCAN",
                                        active = true,
                                        onClick = viewModel::stopBleScan,
                                        modifier = Modifier.weight(1f).testTag("discovery_stop_btn"),
                                    )
                                } else {
                                    WhitePillButton(
                                        text = "START BLE SCAN",
                                        onClick = viewModel::startBleScan,
                                        modifier = Modifier.weight(1f).testTag("discovery_start_btn"),
                                    )
                                }
                                DarkOutlinedPillButton(
                                    text = "CDM LINK",
                                    onClick = {
                                        viewModel.startCompanionAssociation { sender ->
                                            cdmLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (discovery.devices.isNotEmpty()) {
                        item { SectionHeader(title = "Nearby BLE Devices", subtitle = "JBL Tune 770NC prioritized first") }
                        items(discovery.devices, key = { it.address }) { dev ->
                            VerlynCard(borderColor = if (dev.isJblTune770Nc) VerlynEmerald else VerlynOutline) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            VerlynFormatters.maskMacAddress(dev.address, prefs.redactExports),
                                            style = MonoCodeStyle,
                                            color = VerlynTextSecondary,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = if (dev.rssiDbm > -70) VerlynEmeraldBright else VerlynWarning, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${dev.rssiDbm} dBm", style = MonoCodeStyle, color = Color.White)
                                    }
                                }
                                if (dev.isJblTune770Nc || dev.isLeAudioHint) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (dev.isJblTune770Nc) StatusPill("JBL TARGET", StatusTone.CONNECTED)
                                        if (dev.isLeAudioHint) StatusPill("LE AUDIO", StatusTone.ACTIVE)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WhitePillButton(
                                        text = "INSPECT GATT",
                                        onClick = {
                                            viewModel.stopBleScan()
                                            viewModel.connectGattToDevice(dev.address)
                                            tab = 2
                                        },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                    DarkOutlinedPillButton(
                                        text = "REMEMBER",
                                        onClick = { viewModel.associateDevice(dev.name, dev.address) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "Paired Classic & Dual-Mode", subtitle = "${bt.pairedDevices.size} bonded device(s)") }
                    if (bt.pairedDevices.isEmpty()) {
                        item {
                            VerlynCard {
                                Text(bt.statusMessage, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                            }
                        }
                    } else {
                        items(bt.pairedDevices, key = { it.address }) { dev ->
                            VerlynCard(borderColor = if (dev.isJblTune770Nc) VerlynEmerald else VerlynOutline) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "${VerlynFormatters.maskMacAddress(dev.address, prefs.redactExports)} · ${dev.transportLabel}",
                                            style = MonoCodeStyle,
                                            color = VerlynTextSecondary,
                                        )
                                    }
                                    StatusPill(
                                        label = if (dev.isConnected) "ONLINE" else if (dev.isJblTune770Nc) "JBL" else "BONDED",
                                        tone = if (dev.isConnected) StatusTone.CONNECTED else StatusTone.ACTIVE,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DarkOutlinedPillButton(
                                        text = "REMEMBER",
                                        onClick = { viewModel.associateDevice(dev.name, dev.address) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                    WhitePillButton(
                                        text = "INSPECT GATT",
                                        onClick = {
                                            viewModel.connectGattToDevice(dev.address)
                                            tab = 2
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // === READ-ONLY GATT HARDWARE INSPECTOR ===
                    item {
                        IndustrialModuleCard(
                            keyLabel = "GATT_HARDWARE_INSPECTOR",
                            icon = Icons.Rounded.Memory,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (gatt.connectedAddress != null) {
                                            VerlynFormatters.maskMacAddress(gatt.connectedAddress, prefs.redactExports)
                                        } else "No active GATT link",
                                        style = MonoCodeStyle,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Read-only safety mode · Undocumented firmware writes blocked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VerlynTextSecondary,
                                    )
                                }
                                StatusPill(
                                    label = gatt.state.name,
                                    tone = when (gatt.state) {
                                        ConnectionState.CONNECTED -> StatusTone.CONNECTED
                                        ConnectionState.CONNECTING -> StatusTone.ACTIVE
                                        ConnectionState.DISCONNECTED -> StatusTone.NEUTRAL
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("MTU: ${gatt.mtuBytes?.let { "$it B" } ?: "—"}", style = MonoCodeStyle, color = VerlynEmerald)
                                Text("RSSI: ${gatt.rssiDbm?.let { "$it dBm" } ?: "—"}", style = MonoCodeStyle, color = VerlynEmerald)
                                Text("SVC: ${gatt.services.size}", style = MonoCodeStyle, color = Color.White)
                            }
                            if (gatt.lastError != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(gatt.lastError!!, style = MaterialTheme.typography.bodySmall, color = VerlynError)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            val targetAddr = bt.activeDevice?.address
                                ?: prefs.associatedDeviceAddress
                                ?: bt.pairedDevices.firstOrNull()?.address
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (gatt.state == ConnectionState.DISCONNECTED) {
                                    WhitePillButton(
                                        text = "CONNECT GATT",
                                        onClick = {
                                            if (!targetAddr.isNullOrBlank()) viewModel.connectGattToDevice(targetAddr)
                                            else viewModel.emitMessage("Pick a device from Discovery first")
                                        },
                                        modifier = Modifier.weight(1f).testTag("gatt_connect_btn"),
                                    )
                                } else {
                                    DarkOutlinedPillButton(
                                        text = "DISCONNECT",
                                        onClick = viewModel::disconnectGatt,
                                        modifier = Modifier.weight(1f),
                                    )
                                    WhitePillButton(
                                        text = "READ RSSI",
                                        onClick = viewModel::refreshRssi,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    if (gatt.services.isNotEmpty()) {
                        items(gatt.services, key = { it.uuid }) { svc ->
                            val isExpanded = expandedServices[svc.uuid] ?: (svc.uuid.contains("180f", true) || svc.uuid.contains("180a", true))
                            VerlynCard(borderColor = if (isExpanded) VerlynEmerald.copy(alpha = 0.5f) else VerlynOutline) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedServices[svc.uuid] = !isExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(svc.name, style = MaterialTheme.typography.titleSmall, color = VerlynEmeraldBright)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(StandardBleUuids.shortUuid(svc.uuid), style = MonoCodeStyle, color = VerlynTextSecondary)
                                        }
                                        Text(svc.uuid, style = MonoCodeStyle, color = VerlynTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle service details",
                                        tint = VerlynTextSecondary,
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Column {
                                        svc.characteristics.forEach { ch ->
                                            HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ch.name, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                                    Text(
                                                        "${StandardBleUuids.shortUuid(ch.uuid)} · ${ch.properties.joinToString("/")}",
                                                        style = MonoCodeStyle,
                                                        color = VerlynTextSecondary,
                                                    )
                                                    if (ch.descriptors.isNotEmpty()) {
                                                        Text(
                                                            "DESC: ${ch.descriptors.joinToString()}",
                                                            style = MonoCodeStyle,
                                                            color = VerlynTextSecondary,
                                                        )
                                                    }
                                                    if (ch.lastValueHex != null) {
                                                        Text("HEX: ${ch.lastValueHex}", style = MonoCodeStyle, color = VerlynEmeraldBright)
                                                    }
                                                    if (!ch.lastValueUtf8.isNullOrBlank()) {
                                                        Text("TXT: ${ch.lastValueUtf8}", style = MonoCodeStyle, color = Color.White)
                                                    }
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (ch.isReadable) {
                                                        DarkOutlinedPillButton(
                                                            text = "READ",
                                                            onClick = { viewModel.readGattCharacteristic(svc.uuid, ch.uuid) },
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                    if (ch.isNotifiable) {
                                                        IconButton(onClick = { viewModel.toggleGattNotify(svc.uuid, ch.uuid, !ch.isSubscribed) }) {
                                                            Icon(
                                                                Icons.Rounded.Notifications,
                                                                contentDescription = "Subscribe notifications",
                                                                tint = if (ch.isSubscribed) VerlynEmeraldBright else VerlynTextSecondary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                    if (ch.isWritable) {
                                                        Icon(
                                                            Icons.Rounded.Lock,
                                                            contentDescription = "Writes disabled for firmware protection",
                                                            tint = VerlynWarning,
                                                            modifier = Modifier.padding(start = 4.dp).size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Protocol Research Console
                    item {
                        SectionHeader(
                            title = "Protocol Research Console",
                            subtitle = "${gattLogs.size} timestamped packet(s)",
                            trailing = {
                                Row {
                                    IconButton(onClick = viewModel::clearCachedTelemetry) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs", tint = VerlynTextSecondary)
                                    }
                                    IconButton(onClick = {
                                        val export = viewModel.buildGattLogExport()
                                        context.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "VERLYN GATT Research Log")
                                                    putExtra(Intent.EXTRA_TEXT, export)
                                                },
                                                "Export GATT Log",
                                            ),
                                        )
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Export GATT log", tint = VerlynEmeraldBright)
                                    }
                                }
                            },
                        )
                    }
                    if (gattLogs.isEmpty()) {
                        item {
                            VerlynCard {
                                Text("No GATT events logged yet. Connect to inspect services, descriptors, and live values.", style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
                            }
                        }
                    } else {
                        items(gattLogs.take(40), key = { it.id }) { log ->
                            VerlynCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.operation, style = HardwareKeyStyle, color = VerlynEmeraldBright)
                                    Text(VerlynFormatters.formatShortTime(log.timestamp), style = MonoCodeStyle, color = VerlynTextSecondary)
                                }
                                Text("HEX: ${log.hexPayload}", style = MonoCodeStyle, color = Color.White)
                                if (log.utf8Preview.isNotBlank()) {
                                    Text(log.utf8Preview, style = MonoCodeStyle, color = VerlynTextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VerlynTextSecondary)
        Text(value, style = MonoCodeStyle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
