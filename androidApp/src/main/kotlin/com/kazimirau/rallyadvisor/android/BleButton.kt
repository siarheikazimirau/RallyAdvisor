package com.kazimirau.rallyadvisor.android

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.util.Log
import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol
import com.kazimirau.rallyadvisor.liaison.BleButtonStatus
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The link to a RallyAdvisor Bluetooth button (`firmware/ble-button`). The app talks to it directly, so a press arrives
 * with any app in front and the screen off, and music is not involved. It is not paired in the phone's settings.
 *
 * The button belongs to one phone, see [BleButtonProtocol]. Until this phone has one, a free button is bound by pressing
 * it; [forget] starts that again. A press made while there is no connection is lost on purpose: a reset that comes late
 * would be wrong.
 *
 * Call it on the main thread. Every Bluetooth call is behind [allowed].
 */
@SuppressLint("MissingPermission")
class BleButton(private val context: Context, private val onPress: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val prefs = context.getSharedPreferences("ble_button", Context.MODE_PRIVATE)
    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private val _status = MutableStateFlow(BleButtonStatus.Off)
    private var held = false
    private var scan: ScanCallback? = null
    private var gatt: BluetoothGatt? = null

    /** This phone's key. Made once and kept, also by [forget], so the phone can always come back to its own button. */
    private val key: ByteArray by lazy {
        val saved = prefs.all[KEY_KEY] as? String
        saved?.chunked(2)?.mapNotNull { it.toIntOrNull(16)?.toByte() }?.toByteArray()?.takeIf { it.size == BleButtonProtocol.KEY_LENGTH }
            ?: ByteArray(BleButtonProtocol.KEY_LENGTH).also { new ->
                SecureRandom().nextBytes(new)
                prefs.edit().putString(KEY_KEY, new.joinToString("") { "%02x".format(it) }).apply()
            }
    }

    private var hasButton: Boolean
        get() = prefs.all[KEY_HAS_BUTTON] as? Boolean ?: false
        set(value) = prefs.edit().putBoolean(KEY_HAS_BUTTON, value).apply()

    private val searchStatus get() = if (hasButton) BleButtonStatus.Searching else BleButtonStatus.Binding
    private val restart = Runnable { reconnect() }

    val status: StateFlow<BleButtonStatus> = _status.asStateFlow()

    private val bluetoothSwitch = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON, BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> reconnect()
            }
        }
    }

    /** Keeps the button connected while [on]. */
    fun hold(on: Boolean) {
        if (on == held) return
        held = on
        if (on) {
            context.registerReceiver(bluetoothSwitch, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        } else {
            context.unregisterReceiver(bluetoothSwitch)
        }
        reconnect()
    }

    /** Starts again from the search, for example after the permission was given. */
    fun reconnect() {
        drop()
        _status.value = when {
            !held -> BleButtonStatus.Off
            !allowed() -> BleButtonStatus.NoPermission
            adapter?.isEnabled != true -> BleButtonStatus.BluetoothOff
            else -> searchStatus.also { search() }
        }
    }

    /** The next free button that is pressed becomes the one of this phone. */
    fun forget() {
        hasButton = false
    }

    fun allowed(): Boolean = PERMISSIONS.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun drop() {
        handler.removeCallbacks(restart)
        // With Bluetooth off or the permission taken away there is nothing left to stop.
        try {
            scan?.let { adapter?.bluetoothLeScanner?.stopScan(it) }
            gatt?.disconnect()
            gatt?.close()
        } catch (e: SecurityException) {
            Log.i(TAG, "no permission to stop")
        } catch (e: IllegalStateException) {
            Log.i(TAG, "Bluetooth is off")
        }
        scan = null
        gatt = null
    }

    private fun search() {
        val scanner = adapter?.bluetoothLeScanner ?: return
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (scan !== this) return
                val advert = result.scanRecord?.getManufacturerSpecificData(BleButtonProtocol.COMPANY)
                if (!BleButtonProtocol.isForMe(advert, key, binding = !hasButton)) return
                scanner.stopScan(this)
                scan = null
                handler.removeCallbacks(restart)
                Log.i(TAG, "found")
                connect(result.device, wait = false)
            }

            override fun onScanFailed(errorCode: Int) {
                Log.w(TAG, "scan failed: $errorCode")
                if (scan === this) retry(SCAN_RETRY_MS)
            }
        }
        scan = callback
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid.fromString(BleButtonProtocol.SERVICE)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED).build()
        scanner.startScan(listOf(filter), settings, callback)
        // Android quietly weakens a scan that runs for 30 minutes.
        retry(SCAN_RENEW_MS)
    }

    private fun retry(delayMs: Long) {
        handler.removeCallbacks(restart)
        handler.postDelayed(restart, delayMs)
    }

    /** [wait] true: the phone connects whenever the button comes back, for as long as it takes. */
    private fun connect(device: BluetoothDevice, wait: Boolean) {
        gatt = device.connectGatt(context, wait, callback, BluetoothDevice.TRANSPORT_LE)
        if (!wait) retry(CONNECT_TIMEOUT_MS)
    }

    private fun lost(device: BluetoothDevice) {
        handler.removeCallbacks(restart)
        gatt?.close()
        _status.value = searchStatus
        connect(device, wait = true)
    }

    private val callback = object : BluetoothGattCallback() {
        private fun onMain(from: BluetoothGatt, action: () -> Unit) {
            handler.post { if (from === gatt) action() }
        }

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) = onMain(g) {
            Log.i(TAG, "state $newState, status $status")
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                retry(CONNECT_TIMEOUT_MS)
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                // Waiting for this very button makes sense only once it is ours.
                if (adapter?.isEnabled == true && hasButton) lost(g.device) else reconnect()
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) = onMain(g) {
            val press = g.getService(UUID.fromString(BleButtonProtocol.SERVICE))
                ?.getCharacteristic(UUID.fromString(BleButtonProtocol.PRESS))
            val switch = press?.getDescriptor(NOTIFY_SWITCH)
            if (switch == null) {
                Log.w(TAG, "not a RallyAdvisor button")
                retry(SCAN_RETRY_MS)
                return@onMain
            }
            g.setCharacteristicNotification(press, true)
            if (Build.VERSION.SDK_INT >= 33) {
                g.writeDescriptor(switch, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                switch.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                g.writeDescriptor(switch)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) = onMain(g) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                retry(SCAN_RETRY_MS)
                return@onMain
            }
            // The button answers with Accepted or Refused.
            val keyField = g.getService(UUID.fromString(BleButtonProtocol.SERVICE))?.getCharacteristic(UUID.fromString(BleButtonProtocol.KEY))
            if (keyField == null) {
                retry(SCAN_RETRY_MS)
            } else if (Build.VERSION.SDK_INT >= 33) {
                g.writeCharacteristic(keyField, key, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
            } else {
                @Suppress("DEPRECATION")
                keyField.value = key
                @Suppress("DEPRECATION")
                g.writeCharacteristic(keyField)
            }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            val event = BleButtonProtocol.event(value) ?: return
            onMain(g) {
                when (event) {
                    BleButtonProtocol.Event.Down -> if (_status.value == BleButtonStatus.Connected) onPress()
                    BleButtonProtocol.Event.Up -> Unit
                    BleButtonProtocol.Event.Accepted -> {
                        handler.removeCallbacks(restart)
                        hasButton = true
                        _status.value = BleButtonStatus.Connected
                        Log.i(TAG, "connected")
                    }
                    BleButtonProtocol.Event.Refused -> {
                        Log.i(TAG, "refused: the button has another owner")
                        drop()
                        _status.value = searchStatus
                        retry(SCAN_RETRY_MS)
                    }
                }
            }
        }

        // Android 12 and older call only this one.
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < 33) c.value?.let { onCharacteristicChanged(g, c, it) }
        }
    }

    companion object {
        /** Asked at run time. Before Android 12 the location permission, which tracking needs anyway, covers the search. */
        val PERMISSIONS: Array<String> =
            if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

        private const val TAG = "BleButton"
        private const val KEY_KEY = "key"
        private const val KEY_HAS_BUTTON = "has_button"
        private const val CONNECT_TIMEOUT_MS = 15_000L
        private const val SCAN_RETRY_MS = 10_000L
        private const val SCAN_RENEW_MS = 10 * 60_000L
        private val NOTIFY_SWITCH: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
