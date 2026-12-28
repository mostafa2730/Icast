package com.example.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.data.model.AudioOutputDeviceInfo
import com.example.data.model.AudioOutputType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioOutputMonitor(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _devices = MutableStateFlow<List<AudioOutputDeviceInfo>>(emptyList())
    val devices: StateFlow<List<AudioOutputDeviceInfo>> = _devices.asStateFlow()

    private val _volumeFraction = MutableStateFlow(readVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _activeDeviceName = MutableStateFlow(resolveDeviceModelName())
    val activeDeviceName: StateFlow<String> = _activeDeviceName.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    fun start() {
        refresh()
        try {
            audioManager?.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            audioManager?.unregisterAudioDeviceCallback(deviceCallback)
        } catch (_: Exception) {
        }
    }

    fun refresh() {
        _volumeFraction.value = readVolumeFraction()
        val outputs = try {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        } catch (_: Exception) {
            emptyArray()
        }
        val deviceList = mutableListOf<AudioOutputDeviceInfo>()
        var primaryLabel = resolveDeviceModelName()

        val hasExternal = outputs.any { isExternalOutput(it.type) }
        val seenNames = mutableSetOf<String>()

        for (device in outputs) {
            val mapped = mapDevice(device) ?: continue
            val dedupeKey = "${mapped.type}_${mapped.name}"
            if (!seenNames.add(dedupeKey)) continue
            val active = when (mapped.type) {
                AudioOutputType.BLUETOOTH -> true
                AudioOutputType.WIRED_HEADSET -> !outputs.any { isBluetoothOutput(it.type) }
                AudioOutputType.USB -> !outputs.any { isBluetoothOutput(it.type) || isWiredOutput(it.type) }
                AudioOutputType.SPEAKER -> !hasExternal
                AudioOutputType.OTHER -> false
            }
            if (active) primaryLabel = mapped.name
            deviceList.add(mapped.copy(isActive = active))
        }

        if (deviceList.none { it.type == AudioOutputType.SPEAKER }) {
            deviceList.add(
                0,
                AudioOutputDeviceInfo(
                    id = -1,
                    name = resolveDeviceModelName(),
                    subtitle = if (!hasExternal) "Playing here" else "Built-in speaker",
                    type = AudioOutputType.SPEAKER,
                    isActive = !hasExternal,
                )
            )
        }

        _devices.value = deviceList.sortedByDescending { it.isActive }
        _activeDeviceName.value = primaryLabel
    }

    fun setVolumeFraction(fraction: Float) {
        val manager = audioManager ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max).toInt().coerceIn(0, max)
        try {
            manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
        }
        _volumeFraction.value = readVolumeFraction()
    }

    private fun readVolumeFraction(): Float {
        val manager = audioManager ?: return 0.5f
        return try {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0.5f
        }
    }

    private fun mapDevice(device: AudioDeviceInfo): AudioOutputDeviceInfo? {
        val productName = device.productName?.toString()?.trim().orEmpty()
        return when (device.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputDeviceInfo(
                id = device.id,
                name = resolveDeviceModelName(),
                subtitle = "Playing here",
                type = AudioOutputType.SPEAKER,
                isActive = false,
            )
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> AudioOutputDeviceInfo(
                id = device.id,
                name = productName.ifBlank { "Wired Headphones" },
                subtitle = "Connected via audio jack",
                type = AudioOutputType.WIRED_HEADSET,
                isActive = false,
            )
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> AudioOutputDeviceInfo(
                id = device.id,
                name = productName.ifBlank { "Bluetooth Audio" },
                subtitle = "Bluetooth output",
                type = AudioOutputType.BLUETOOTH,
                isActive = false,
            )
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioOutputDeviceInfo(
                id = device.id,
                name = productName.ifBlank { "Bluetooth LE Audio" },
                subtitle = "Bluetooth LE output",
                type = AudioOutputType.BLUETOOTH,
                isActive = false,
            )
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> AudioOutputDeviceInfo(
                id = device.id,
                name = productName.ifBlank { "USB Audio Device" },
                subtitle = "USB output",
                type = AudioOutputType.USB,
                isActive = false,
            )
            else -> null
        }
    }

    private fun isBluetoothOutput(type: Int): Boolean =
        type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            type == AudioDeviceInfo.TYPE_BLE_SPEAKER

    private fun isWiredOutput(type: Int): Boolean =
        type == AudioDeviceInfo.TYPE_WIRED_HEADSET || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES

    private fun isExternalOutput(type: Int): Boolean =
        isBluetoothOutput(type) || isWiredOutput(type) ||
            type == AudioDeviceInfo.TYPE_USB_HEADSET || type == AudioDeviceInfo.TYPE_USB_DEVICE

    private fun resolveDeviceModelName(): String {
        val model = Build.MODEL?.trim().orEmpty()
        return if (model.isNotBlank()) model else "This Phone"
    }
}
