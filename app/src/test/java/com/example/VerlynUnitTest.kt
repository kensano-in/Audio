package com.example

import com.example.core.common.StandardBleUuids
import com.example.core.common.VerlynFormatters
import com.example.core.common.VerlynJsonSerializer
import com.example.domain.model.EqPreset
import com.example.domain.model.PresetCatalog
import com.example.domain.model.VerlynPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VerlynUnitTest {

    @Test
    fun resampleGains_tenToFiveAndBackPreservesBounds() {
        val bass = PresetCatalog.builtInPresets.first { it.id == "deep_bass" }.gainsDb
        val five = PresetCatalog.resampleGains(bass, 5)
        assertEquals(5, five.size)
        val back = PresetCatalog.resampleGains(five, 10)
        assertEquals(10, back.size)
        assertTrue(back.all { it in -15f..15f })
    }

    @Test
    fun applyTiltAndClarity_clampsToHardwareRange() {
        val flat = List(10) { 11f }
        val shaped = PresetCatalog.applyTiltAndClarity(
            gains = flat,
            trebleTilt = 1f,
            vocalClarity = 1f,
            minDb = -12f,
            maxDb = 12f,
        )
        assertTrue(shaped.all { it <= 12f && it >= -12f })
    }

    @Test
    fun presetJson_exportAndImportRoundTrip() {
        val preset = EqPreset(
            id = "custom_1",
            name = "Studio Warm",
            bandCount = 10,
            gainsDb = listOf(2f, 1.5f, 1f, 0f, 0f, 0.5f, 1f, 1.5f, 2f, 1f),
            preampDb = -1.5f,
            bassBoost = 0.2f,
            loudnessGainDb = 0.5f,
            virtualizerStrength = 0.1f,
            isBuiltIn = false,
        )
        val json = VerlynJsonSerializer.exportPreset(preset)
        val parsed = VerlynJsonSerializer.importPreset(json).getOrThrow()
        assertEquals("Studio Warm", parsed.name)
        assertEquals(10, parsed.gainsDb.size)
        assertEquals(-1.5f, parsed.preampDb, 0.01f)
    }

    @Test
    fun presetJson_rejectsInvalidBandCount() {
        val bad = """{"name":"Bad","gainsDb":[1,2,3]}"""
        assertTrue(VerlynJsonSerializer.importPreset(bad).isFailure)
    }

    @Test
    fun settingsJson_roundTripPreservesValues() {
        val prefs = VerlynPreferences(
            lowBatteryThreshold = 15,
            eqScrollCooldownMs = 1800L,
            redactExports = false,
        )
        val exported = VerlynJsonSerializer.exportSettings(prefs)
        val restored = VerlynJsonSerializer.importSettings(exported, VerlynPreferences()).getOrThrow()
        assertEquals(15, restored.lowBatteryThreshold)
        assertEquals(1800L, restored.eqScrollCooldownMs)
        assertEquals(false, restored.redactExports)
    }

    @Test
    fun macMasking_redactsMiddleOctets() {
        val masked = VerlynFormatters.maskMacAddress("AA:BB:CC:DD:EE:FF", redact = true)
        assertEquals("AA:••:••:••:••:FF", masked)
        assertEquals("AA:BB:CC:DD:EE:FF", VerlynFormatters.maskMacAddress("AA:BB:CC:DD:EE:FF", redact = false))
    }

    @Test
    fun batteryEstimator_matchesJblSpecBounds() {
        assertNull(VerlynFormatters.estimateRemainingHours(null, true))
        assertEquals(44f, VerlynFormatters.estimateRemainingHours(100, ancAssumedOn = true)!!, 0.01f)
        assertEquals(70f, VerlynFormatters.estimateRemainingHours(100, ancAssumedOn = false)!!, 0.01f)
        assertEquals(22f, VerlynFormatters.estimateRemainingHours(50, ancAssumedOn = true)!!, 0.01f)
    }

    @Test
    fun bleUuidLookup_identifiesBatteryService() {
        assertEquals("Battery Service", StandardBleUuids.lookupName(StandardBleUuids.BATTERY_SERVICE))
        assertNotNull(StandardBleUuids.shortUuid(StandardBleUuids.BATTERY_LEVEL_CHAR))
    }

    @Test
    fun companionMacNormalization_uppercasesLowercaseMac() {
        val raw = "aa:bb:cc:11:22:33"
        assertEquals("AA:BB:CC:11:22:33", com.example.core.bluetooth.CompanionDeviceHub.normalizeMacUppercase(raw))
    }

    @Test
    fun bleScanSorter_prioritizesJblTune770NcAndDeduplicates() {
        val other = com.example.domain.model.DiscoveredBleDevice(
            name = "Other Speaker",
            address = "11:22:33:44:55:66",
            rssiDbm = -45,
            isJblTune770Nc = false,
            isLeAudioHint = false,
            isConnectable = true,
            advertisedUuids = emptyList(),
            lastSeenAt = 1L,
        )
        val jbl = com.example.domain.model.DiscoveredBleDevice(
            name = "JBL Tune 770NC-LE",
            address = "aa:bb:cc:dd:ee:ff",
            rssiDbm = -68,
            isJblTune770Nc = true,
            isLeAudioHint = true,
            isConnectable = true,
            advertisedUuids = emptyList(),
            lastSeenAt = 2L,
        )
        val updatedJbl = jbl.copy(address = "AA:BB:CC:DD:EE:FF", rssiDbm = -59)
        val sorted = com.example.core.bluetooth.BleScanSorter.upsertAndSort(listOf(other, jbl), updatedJbl)
        assertEquals(2, sorted.size)
        assertEquals("AA:BB:CC:DD:EE:FF", sorted.first().address)
        assertEquals(-59, sorted.first().rssiDbm)
    }

    @Test
    fun parametricEq_logRoundTripAndBandInterpolation() {
        val norm = com.example.core.audio.ParametricEqHelper.freqToNormalized(1000f)
        val back = com.example.core.audio.ParametricEqHelper.normalizedToFreq(norm)
        assertEquals(1000f, back, 25f)

        val gains = com.example.core.audio.ParametricEqHelper.nodesToBandGains(
            nodes = com.example.core.audio.ParametricEqHelper.defaultBands(),
            targetFrequenciesHz = PresetCatalog.TEN_BAND_FREQUENCIES,
            minGainDb = -12f,
            maxGainDb = 12f,
        )
        assertEquals(10, gains.size)
        assertTrue(gains.all { it in -12f..12f })
    }
}
