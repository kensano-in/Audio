package com.example.core.bluetooth

import android.bluetooth.le.ScanFilter
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.companion.ObservingDevicePresenceRequest
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.util.Log
import com.example.domain.model.CompanionAssociationInfo
import com.example.domain.model.CompanionSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.regex.Pattern

object CompanionDeviceHub {
    private const val TAG = "VerlynCdm"

    private val _state = MutableStateFlow(CompanionSnapshot())
    val state: StateFlow<CompanionSnapshot> = _state.asStateFlow()

    private var presenceCallback: ((String, Boolean, String) -> Unit)? = null

    fun setPresenceCallback(listener: (address: String, present: Boolean, detail: String) -> Unit) {
        presenceCallback = listener
    }

    fun normalizeMacUppercase(raw: String?): String =
        raw?.trim()?.uppercase(Locale.ROOT).orEmpty()

    fun refresh(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            _state.update { it.copy(isSupported = false, lastError = "Requires Android 8.0+") }
            return
        }
        val manager = context.getSystemService(CompanionDeviceManager::class.java)
        if (manager == null) {
            _state.update { it.copy(isSupported = false, lastError = "CompanionDeviceManager unavailable") }
            return
        }

        val currentPresence = _state.value.associations.associate { it.associationId to it.isPresent }
        val items = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                manager.myAssociations.map { info ->
                    CompanionAssociationInfo(
                        associationId = info.id,
                        displayName = info.displayName?.toString()?.ifBlank { "Associated Headset" } ?: "Associated Headset",
                        macAddressUpper = normalizeMacUppercase(info.deviceMacAddress?.toString()),
                        isPresent = currentPresence[info.id] ?: false,
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                manager.associations.mapIndexed { idx, addr ->
                    CompanionAssociationInfo(
                        associationId = idx + 1,
                        displayName = "Associated Headset",
                        macAddressUpper = normalizeMacUppercase(addr),
                        isPresent = false,
                    )
                }
            }.getOrDefault(emptyList())
        }

        _state.update {
            it.copy(
                isSupported = true,
                associations = items,
                lastError = null,
            )
        }
    }

    fun requestAssociation(
        context: Context,
        targetNamePattern: String? = ".*(770NC|JBL|Tune).*",
        onLauncherReady: (IntentSender) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onError("CompanionDeviceManager requires Android 8.0+")
            return
        }
        val manager = context.getSystemService(CompanionDeviceManager::class.java) ?: run {
            onError("CompanionDeviceManager unavailable on this device")
            return
        }

        val builder = AssociationRequest.Builder().setSingleDevice(false)
        val classicFilterBuilder = BluetoothDeviceFilter.Builder()
        val leFilterBuilder = BluetoothLeDeviceFilter.Builder()

        if (!targetNamePattern.isNullOrBlank()) {
            val pattern = Pattern.compile(targetNamePattern, Pattern.CASE_INSENSITIVE)
            classicFilterBuilder.setNamePattern(pattern)
            leFilterBuilder.setNamePattern(pattern)
        }
        leFilterBuilder.setScanFilter(ScanFilter.Builder().build())

        builder.addDeviceFilter(classicFilterBuilder.build())
        builder.addDeviceFilter(leFilterBuilder.build())

        val request = builder.build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.associate(
                    request,
                    context.mainExecutor,
                    object : CompanionDeviceManager.Callback() {
                        override fun onAssociationPending(intentSender: IntentSender) {
                            onLauncherReady(intentSender)
                        }

                        override fun onAssociationCreated(associationInfo: android.companion.AssociationInfo) {
                            val mac = normalizeMacUppercase(associationInfo.deviceMacAddress?.toString())
                            refresh(context)
                            startObserving(context, associationInfo.id, mac)
                        }

                        override fun onFailure(error: CharSequence?) {
                            val msg = error?.toString() ?: "Association cancelled or failed"
                            _state.update { it.copy(lastError = msg) }
                            onError(msg)
                        }
                    },
                )
            } else {
                @Suppress("DEPRECATION")
                manager.associate(
                    request,
                    object : CompanionDeviceManager.Callback() {
                        override fun onDeviceFound(chooserLauncher: IntentSender) {
                            onLauncherReady(chooserLauncher)
                        }

                        override fun onFailure(error: CharSequence?) {
                            val msg = error?.toString() ?: "Association cancelled or failed"
                            _state.update { it.copy(lastError = msg) }
                            onError(msg)
                        }
                    },
                    null,
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "CDM associate failed", e)
            val msg = e.message ?: "Unable to launch device chooser"
            _state.update { it.copy(lastError = msg) }
            onError(msg)
        }
    }

    fun startObserving(context: Context, associationId: Int, macAddress: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val manager = context.getSystemService(CompanionDeviceManager::class.java) ?: return
        val normalized = normalizeMacUppercase(macAddress)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                val req = ObservingDevicePresenceRequest.Builder()
                    .setAssociationId(associationId)
                    .build()
                manager.startObservingDevicePresence(req)
            } else if (normalized.isNotBlank()) {
                @Suppress("DEPRECATION")
                manager.startObservingDevicePresence(normalized)
            }
            _state.update {
                it.copy(
                    isObservingPresence = true,
                    lastPresenceEvent = "Observing presence",
                    lastEventAt = System.currentTimeMillis(),
                    lastError = null,
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "startObservingDevicePresence failed", e)
            _state.update { it.copy(lastError = "Presence observe unavailable: ${e.message}") }
        }
    }

    fun disassociate(context: Context, associationId: Int, macAddress: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(CompanionDeviceManager::class.java) ?: return
        val normalized = normalizeMacUppercase(macAddress)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.disassociate(associationId)
            } else if (normalized.isNotBlank()) {
                @Suppress("DEPRECATION")
                manager.disassociate(normalized)
            }
            _state.update { it.copy(isObservingPresence = false, lastPresenceEvent = "Association removed") }
            refresh(context)
        }.onFailure { e ->
            Log.w(TAG, "disassociate failed", e)
            _state.update { it.copy(lastError = e.message) }
        }
    }

    fun onPresenceEvent(
        associationId: Int,
        address: String?,
        present: Boolean,
        description: String,
    ) {
        val norm = normalizeMacUppercase(address)
        _state.update { snap ->
            snap.copy(
                isObservingPresence = true,
                lastPresenceEvent = description,
                lastEventAt = System.currentTimeMillis(),
                associations = snap.associations.map { assoc ->
                    val matches = assoc.associationId == associationId ||
                        (norm.isNotBlank() && assoc.macAddressUpper == norm)
                    if (matches) assoc.copy(isPresent = present) else assoc
                },
            )
        }
        presenceCallback?.invoke(norm, present, description)
    }
}
