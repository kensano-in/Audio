package com.example.feature.equalizer

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.VerlynFormatters
import com.example.domain.model.EqPreset
import com.example.ui.VerlynViewModel
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.DarkOutlinedPillButton
import com.example.ui.components.HardwareGainSlider
import com.example.ui.components.IndustrialModuleCard
import com.example.ui.components.ParametricEqGraph
import com.example.ui.components.RotaryArcDial
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.VerlynCard
import com.example.ui.components.VerticalStripedEqFader
import com.example.ui.components.WhitePillButton
import com.example.ui.theme.HardwareKeyStyle
import com.example.ui.theme.VerlynElevated
import com.example.ui.theme.VerlynEmerald
import com.example.ui.theme.VerlynEmeraldBright
import com.example.ui.theme.VerlynError
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynPillWhiteText
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynWarning
import kotlin.math.roundToInt

@Composable
fun AudioScreen(
    viewModel: VerlynViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val gains by viewModel.currentGains.collectAsStateWithLifecycle()
    val freqs by viewModel.activeFrequencies.collectAsStateWithLifecycle()
    val parametricNodes by viewModel.parametricBands.collectAsStateWithLifecycle()
    val cap by viewModel.dspCapabilities.collectAsStateWithLifecycle()
    val media by viewModel.mediaState.collectAsStateWithLifecycle()
    val dspError by viewModel.dspError.collectAsStateWithLifecycle()

    val activePreset = remember(presets, prefs.activePresetId) {
        presets.firstOrNull { it.id == prefs.activePresetId } ?: presets.firstOrNull()
    }

    var consoleTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Equalizer, 1 = Compressor/Dynamics
    var eqViewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Faders (Screenshot 4), 1 = Curve+Knobs (Screenshot 3)
    var showSaveDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<EqPreset?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var dialogText by remember { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar matching Screenshot 3: Equalizer | Compressor + Power Icon
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("DYNAMICS ENGINE", style = HardwareKeyStyle, color = VerlynEmerald)
                        Text(
                            text = if (consoleTab == 0) "Equalizer" else "Compressor",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = "${freqs.size}-BAND",
                            tone = if (cap.hasDynamicsProcessing) StatusTone.CONNECTED else StatusTone.ACTIVE,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (prefs.eqEnabled) VerlynEmerald.copy(alpha = 0.16f) else VerlynElevated)
                                .border(1.dp, if (prefs.eqEnabled) VerlynEmeraldBright else VerlynOutline, CircleShape)
                                .clickable { viewModel.toggleEqEnabled(!prefs.eqEnabled) }
                                .testTag("audio_master_switch"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Toggle DSP engine",
                                tint = if (prefs.eqEnabled) VerlynEmeraldBright else VerlynTextSecondary,
                            )
                        }
                    }
                }
            }

            // Equalizer | Compressor segmented switch
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = consoleTab == 0,
                        onClick = { consoleTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("audio_tab_eq"),
                    ) { Text("Equalizer") }
                    SegmentedButton(
                        selected = consoleTab == 1,
                        onClick = { consoleTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("audio_tab_dynamics"),
                    ) { Text("Compressor") }
                }
            }

            if (consoleTab == 0) {
                // Faders vs. Curve + Knobs mode toggle + 5/10 band selector
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DarkOutlinedPillButton(
                            text = "Faders",
                            active = eqViewMode == 0,
                            onClick = { eqViewMode = 0 },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f).testTag("eq_view_faders"),
                        )
                        DarkOutlinedPillButton(
                            text = "Curve + Knobs",
                            active = eqViewMode == 1,
                            onClick = { eqViewMode = 1 },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f).testTag("eq_view_parametric"),
                        )
                        DarkOutlinedPillButton(
                            text = if (prefs.preferTenBand) "10B" else "5B",
                            active = prefs.preferTenBand,
                            onClick = { viewModel.setPreferTenBand(!prefs.preferTenBand) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("eq_band_toggle"),
                        )
                    }
                }

                // Preset Dropdown-style Strip
                item {
                    VerlynCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Preset: ${activePreset?.name ?: "Balanced"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row {
                                IconButton(onClick = viewModel::resetEqFlat, modifier = Modifier.testTag("eq_reset_flat")) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset flat", tint = VerlynTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    dialogText = ""
                                    showImportDialog = true
                                }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Import preset JSON", tint = VerlynTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                if (activePreset != null) {
                                    IconButton(onClick = {
                                        val json = viewModel.buildPresetExportJson(activePreset)
                                        context.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "VERLYN EQ: ${activePreset.name}")
                                                    putExtra(Intent.EXTRA_TEXT, json)
                                                },
                                                "Share EQ Preset",
                                            ),
                                        )
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Export preset", tint = VerlynTextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets, key = { it.id }) { preset ->
                                FilterChip(
                                    selected = preset.id == prefs.activePresetId,
                                    onClick = { viewModel.selectPreset(preset) },
                                    label = { Text(preset.name, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = VerlynPillWhiteText,
                                    ),
                                )
                            }
                        }
                        if (activePreset != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DarkOutlinedPillButton(
                                    text = "Duplicate",
                                    onClick = { viewModel.duplicatePreset(activePreset) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                )
                                if (!activePreset.isBuiltIn) {
                                    IconButton(onClick = {
                                        dialogText = activePreset.name
                                        showRenameDialog = activePreset
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = VerlynTextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.deleteCustomPreset(activePreset) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = VerlynError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (eqViewMode == 0) {
                    // === MODE A: VERTICAL STRIPED FADERS + 3 CIRCULAR DIALS (Screenshot 4) ===
                    item {
                        VerlynCard {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                items(gains.indices.toList()) { idx ->
                                    val hz = freqs.getOrElse(idx) { 1000 }
                                    VerticalStripedEqFader(
                                        freqLabel = VerlynFormatters.formatFrequency(hz),
                                        valueDb = gains[idx],
                                        minDb = cap.minGainDb,
                                        maxDb = cap.maxGainDb,
                                        enabled = prefs.eqEnabled,
                                        onValueChange = { viewModel.updateBandGain(idx, it) },
                                        height = 196.dp,
                                        testTag = "eq_band_slider_$idx",
                                        modifier = Modifier.padding(horizontal = if (gains.size <= 5) 14.dp else 1.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            // Slim Volume Bar
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = VerlynEmeraldBright, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                HardwareGainSlider(
                                    value = media.musicVolume.toFloat() / media.musicMaxVolume.coerceAtLeast(1),
                                    onValueChange = { f -> viewModel.setMusicVolume((f * media.musicMaxVolume).roundToInt()) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            // 3 Circular Ring Dials: Bass / Treble / Vocal
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                RotaryArcDial(
                                    label = "Bass",
                                    valueText = "${(prefs.bassBoost * 100).roundToInt()}%",
                                    fraction = prefs.bassBoost,
                                    showKnobCap = false,
                                    sizeDp = 68.dp,
                                    enabled = prefs.eqEnabled,
                                    onFractionChange = { v -> viewModel.updateDspParameters { it.copy(bassBoost = v) } },
                                )
                                RotaryArcDial(
                                    label = "Treble",
                                    valueText = VerlynFormatters.formatDb(prefs.trebleTilt * 4f),
                                    fraction = (prefs.trebleTilt + 1f) / 2f,
                                    showKnobCap = false,
                                    sizeDp = 68.dp,
                                    enabled = prefs.eqEnabled,
                                    onFractionChange = { f -> viewModel.updateDspParameters { it.copy(trebleTilt = f * 2f - 1f) } },
                                )
                                RotaryArcDial(
                                    label = "Vocal",
                                    valueText = "${(prefs.vocalClarity * 100).roundToInt()}%",
                                    fraction = prefs.vocalClarity,
                                    showKnobCap = false,
                                    sizeDp = 68.dp,
                                    enabled = prefs.eqEnabled,
                                    onFractionChange = { v -> viewModel.updateDspParameters { it.copy(vocalClarity = v) } },
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            // Crisp White Full-Width Save Preset Pill Button
                            WhitePillButton(
                                text = "Save preset",
                                onClick = {
                                    dialogText = ""
                                    showSaveDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("eq_save_preset_btn"),
                            )
                        }
                    }
                } else {
                    // === MODE B: DRAGGABLE PARAMETRIC CURVE + 4 ROTARY KNOB COLUMNS (Screenshot 3) ===
                    item {
                        ParametricEqGraph(
                            nodes = parametricNodes,
                            minGainDb = cap.minGainDb,
                            maxGainDb = cap.maxGainDb,
                            enabled = prefs.eqEnabled,
                            onNodeDrag = { id, freq, gain ->
                                viewModel.updateParametricBand(id, freqHz = freq, gainDb = gain)
                            },
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            parametricNodes.forEach { node ->
                                val freqNorm = ((node.freqHz - node.minFreqHz) / (node.maxFreqHz - node.minFreqHz)).coerceIn(0f, 1f)
                                val gainNorm = ((node.gainDb - cap.minGainDb) / (cap.maxGainDb - cap.minGainDb)).coerceIn(0f, 1f)
                                VerlynCard(
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = node.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        RotaryArcDial(
                                            label = "Freq.",
                                            valueText = VerlynFormatters.formatFrequency(node.freqHz.roundToInt()),
                                            fraction = freqNorm,
                                            sizeDp = 50.dp,
                                            showKnobCap = true,
                                            enabled = prefs.eqEnabled,
                                            onFractionChange = { f ->
                                                val hz = node.minFreqHz + f * (node.maxFreqHz - node.minFreqHz)
                                                viewModel.updateParametricBand(node.id, freqHz = hz)
                                            },
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        RotaryArcDial(
                                            label = "Gain",
                                            valueText = String.format(java.util.Locale.US, "%.1f", node.gainDb),
                                            fraction = gainNorm,
                                            sizeDp = 50.dp,
                                            showKnobCap = true,
                                            enabled = prefs.eqEnabled,
                                            onFractionChange = { f ->
                                                val g = cap.minGainDb + f * (cap.maxGainDb - cap.minGainDb)
                                                viewModel.updateParametricBand(node.id, gainDb = g)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        WhitePillButton(
                            text = "Save custom curve",
                            onClick = {
                                dialogText = ""
                                showSaveDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                // === COMPRESSOR / DYNAMICS TAB ===
                item {
                    IndustrialModuleCard(
                        keyLabel = "DYNAMICS_RACK",
                        icon = Icons.Rounded.Tune,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            RotaryArcDial(
                                label = "Preamp",
                                valueText = VerlynFormatters.formatDb(prefs.preampDb),
                                fraction = (prefs.preampDb + 12f) / 24f,
                                sizeDp = 64.dp,
                                onFractionChange = { f -> viewModel.updateDspParameters { it.copy(preampDb = f * 24f - 12f) } },
                            )
                            RotaryArcDial(
                                label = "Loudness",
                                valueText = VerlynFormatters.formatDb(prefs.loudnessGainDb),
                                fraction = (prefs.loudnessGainDb + 6f) / 12f,
                                sizeDp = 64.dp,
                                onFractionChange = { f -> viewModel.updateDspParameters { it.copy(loudnessGainDb = f * 12f - 6f) } },
                            )
                            RotaryArcDial(
                                label = "Spatial",
                                valueText = "${(prefs.virtualizerStrength * 100).roundToInt()}%",
                                fraction = prefs.virtualizerStrength,
                                sizeDp = 64.dp,
                                onFractionChange = { f -> viewModel.updateDspParameters { it.copy(virtualizerStrength = f) } },
                            )
                        }
                        HorizontalDivider(color = VerlynOutline, modifier = Modifier.padding(vertical = 12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Clipping Limiter", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    text = if (cap.supportsLimiter) "Active via DynamicsProcessing" else "Requires API 28+ DynamicsProcessing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerlynTextSecondary,
                                )
                            }
                            Switch(
                                checked = prefs.limiterEnabled,
                                onCheckedChange = { on -> viewModel.updateDspParameters { it.copy(limiterEnabled = on) } },
                                colors = SwitchDefaults.colors(checkedTrackColor = VerlynEmerald),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Stereo L/R Balance", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            CapabilityBadge(text = "OS Accessibility", supported = false)
                        }
                    }
                }
            }

            if (dspError != null) {
                item {
                    VerlynCard {
                        Text(dspError!!, style = MaterialTheme.typography.bodySmall, color = VerlynError)
                    }
                }
            }

            item {
                VerlynCard(elevated = true) {
                    Text("ENGINE STATUS", style = HardwareKeyStyle, color = VerlynWarning)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${cap.engineMode.label} · ${cap.sessionLabel}. ${cap.statusNote}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VerlynTextSecondary,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = dialogText,
                    onValueChange = { dialogText = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCustomPreset(dialogText)
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
        )
    }

    showRenameDialog?.let { target ->
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Rename Preset") },
            text = {
                OutlinedTextField(
                    value = dialogText,
                    onValueChange = { dialogText = it },
                    label = { Text("New name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameCustomPreset(target, dialogText)
                    showRenameDialog = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = null }) { Text("Cancel") } },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Preset JSON") },
            text = {
                OutlinedTextField(
                    value = dialogText,
                    onValueChange = { dialogText = it },
                    label = { Text("Paste verlyn.eq_preset.v1 JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importPresetJson(dialogText)
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } },
        )
    }
}
