package com.example.service.bluetooth

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.companion.DevicePresenceEvent
import android.os.Build
import com.example.core.bluetooth.CompanionDeviceHub

/**
 * Handles system-managed device presence callbacks for associated JBL Tune 770NC headsets.
 * Uses onDevicePresenceEvent on API 36+ and legacy appearance callbacks on API 31-35.
 */
class VerlynCompanionService : CompanionDeviceService() {

    override fun onDevicePresenceEvent(event: DevicePresenceEvent) {
        super.onDevicePresenceEvent(event)
        val label = when (event.event) {
            DevicePresenceEvent.EVENT_BLE_APPEARED -> "BLE device appeared in range"
            DevicePresenceEvent.EVENT_BLE_DISAPPEARED -> "BLE device left range"
            DevicePresenceEvent.EVENT_BT_CONNECTED -> "Bluetooth profile connected"
            DevicePresenceEvent.EVENT_BT_DISCONNECTED -> "Bluetooth profile disconnected"
            else -> "Presence event (${event.event})"
        }
        val appeared = event.event == DevicePresenceEvent.EVENT_BLE_APPEARED ||
            event.event == DevicePresenceEvent.EVENT_BT_CONNECTED
        CompanionDeviceHub.onPresenceEvent(
            associationId = event.associationId,
            address = null,
            present = appeared,
            description = label,
        )
    }

    @Deprecated("Legacy callback for API 33-35")
    @Suppress("DEPRECATION")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        super.onDeviceAppeared(associationInfo)
        val mac = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            associationInfo.deviceMacAddress?.toString()
        } else null
        CompanionDeviceHub.onPresenceEvent(
            associationId = associationInfo.id,
            address = mac,
            present = true,
            description = "${associationInfo.displayName ?: "Headset"} appeared",
        )
    }

    @Deprecated("Legacy callback for API 33-35")
    @Suppress("DEPRECATION")
    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        super.onDeviceDisappeared(associationInfo)
        val mac = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            associationInfo.deviceMacAddress?.toString()
        } else null
        CompanionDeviceHub.onPresenceEvent(
            associationId = associationInfo.id,
            address = mac,
            present = false,
            description = "${associationInfo.displayName ?: "Headset"} left range",
        )
    }
}
