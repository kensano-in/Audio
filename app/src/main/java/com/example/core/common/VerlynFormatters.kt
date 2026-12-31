package com.example.core.common

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object VerlynFormatters {

    fun maskMacAddress(address: String?, redact: Boolean): String {
        if (address.isNullOrBlank()) return "Not linked"
        if (!redact) return address
        val parts = address.split(":")
        return if (parts.size == 6) {
            "${parts[0]}:••:••:••:••:${parts[5]}"
        } else {
            "••:••:••:${address.takeLast(4)}"
        }
    }

    fun hashAddress(address: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(address.toByteArray())
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }

    fun toHexString(bytes: ByteArray): String =
        if (bytes.isEmpty()) "(empty)" else bytes.joinToString(" ") { "%02X".format(it) }

    fun toPrintableUtf8(bytes: ByteArray): String =
        if (bytes.isEmpty()) "" else bytes.joinToString("") { b ->
            val c = b.toInt() and 0xFF
            if (c in 32..126) c.toChar().toString() else "."
        }

    fun formatTimestamp(timestamp: Long): String {
        if (timestamp <= 0L) return "Never"
        return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    fun formatShortTime(timestamp: Long): String {
        if (timestamp <= 0L) return "--:--"
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
    }

    fun formatFrequency(hz: Int): String =
        if (hz >= 1000) {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}k" else String.format(Locale.US, "%.1fk", khz)
        } else {
            "$hz"
        }

    fun formatDb(db: Float): String {
        val sign = if (db > 0.05f) "+" else ""
        return String.format(Locale.US, "%s%.1f dB", sign, db)
    }

    /**
     * Spec-based runtime estimate derived from JBL Tune 770NC published ratings:
     * up to 44h with ANC on, up to 70h with ANC off. Always labeled as an estimate.
     */
    fun estimateRemainingHours(percent: Int?, ancAssumedOn: Boolean): Float? {
        if (percent == null || percent !in 0..100) return null
        val maxHours = if (ancAssumedOn) 44f else 70f
        return (percent / 100f) * maxHours
    }

    fun formatHoursEstimate(hours: Float?): String {
        if (hours == null) return "Unavailable"
        return String.format(Locale.US, "~%.1f hrs", hours)
    }
}

object StandardBleUuids {
    private val known = mapOf(
        "00001800-0000-1000-8000-00805f9b34fb" to "Generic Access (GAP)",
        "00001801-0000-1000-8000-00805f9b34fb" to "Generic Attribute (GATT)",
        "0000180a-0000-1000-8000-00805f9b34fb" to "Device Information",
        "0000180f-0000-1000-8000-00805f9b34fb" to "Battery Service",
        "0000184e-0000-1000-8000-00805f9b34fb" to "Audio Stream Control (LE)",
        "0000184f-0000-1000-8000-00805f9b34fb" to "Broadcast Audio Scan (LE)",
        "00001850-0000-1000-8000-00805f9b34fb" to "Published Audio Capabilities",
        "00001853-0000-1000-8000-00805f9b34fb" to "Common Audio Service (LE)",
        "00001844-0000-1000-8000-00805f9b34fb" to "Volume Control Service (LE)",
        "00001845-0000-1000-8000-00805f9b34fb" to "Volume Offset Control (LE)",
        "00002a00-0000-1000-8000-00805f9b34fb" to "Device Name",
        "00002a01-0000-1000-8000-00805f9b34fb" to "Appearance",
        "00002a19-0000-1000-8000-00805f9b34fb" to "Battery Level",
        "00002a24-0000-1000-8000-00805f9b34fb" to "Model Number String",
        "00002a25-0000-1000-8000-00805f9b34fb" to "Serial Number String",
        "00002a26-0000-1000-8000-00805f9b34fb" to "Firmware Revision",
        "00002a27-0000-1000-8000-00805f9b34fb" to "Hardware Revision",
        "00002a28-0000-1000-8000-00805f9b34fb" to "Software Revision",
        "00002a29-0000-1000-8000-00805f9b34fb" to "Manufacturer Name",
        "00002902-0000-1000-8000-00805f9b34fb" to "Client Characteristic Config (CCCD)",
    )

    const val BATTERY_SERVICE = "0000180f-0000-1000-8000-00805f9b34fb"
    const val BATTERY_LEVEL_CHAR = "00002a19-0000-1000-8000-00805f9b34fb"
    const val CCCD_DESCRIPTOR = "00002902-0000-1000-8000-00805f9b34fb"

    fun lookupName(uuid: String): String {
        val lower = uuid.lowercase(Locale.US)
        known[lower]?.let { return it }
        return if (lower.startsWith("0000fe") || lower.startsWith("0000fd")) {
            "16-bit Vendor / SIG Registered"
        } else if (lower.endsWith("-0000-1000-8000-00805f9b34fb")) {
            "Bluetooth SIG Standard (${lower.substring(4, 8).uppercase(Locale.US)})"
        } else {
            "Vendor / Proprietary Service"
        }
    }

    fun isStandardReadSafe(uuid: String): Boolean {
        val lower = uuid.lowercase(Locale.US)
        return known.containsKey(lower)
    }

    fun shortUuid(uuid: String): String {
        val lower = uuid.lowercase(Locale.US)
        return if (lower.endsWith("-0000-1000-8000-00805f9b34fb")) {
            "0x${lower.substring(4, 8).uppercase(Locale.US)}"
        } else {
            "${uuid.take(8)}…${uuid.takeLast(4)}"
        }
    }
}
