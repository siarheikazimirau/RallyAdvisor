package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol
import com.kazimirau.rallyadvisor.liaison.BleButtonStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.CoreBluetooth.CBAdvertisementDataManufacturerDataKey
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBCentralManagerScanOptionAllowDuplicatesKey
import platform.CoreBluetooth.CBCharacteristic
import platform.CoreBluetooth.CBCharacteristicWriteWithResponse
import platform.CoreBluetooth.CBManagerStatePoweredOff
import platform.CoreBluetooth.CBManagerStatePoweredOn
import platform.CoreBluetooth.CBManagerStateUnauthorized
import platform.CoreBluetooth.CBManagerStateUnsupported
import platform.CoreBluetooth.CBPeripheral
import platform.CoreBluetooth.CBPeripheralDelegateProtocol
import platform.CoreBluetooth.CBService
import platform.CoreBluetooth.CBUUID
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.Foundation.create
import platform.darwin.NSObject
import platform.posix.arc4random_buf

/**
 * The iOS twin of Android's `BleButton`: the link to a RallyAdvisor Bluetooth button (`firmware/ble-button`), with the
 * same binding rules. It also works with the screen locked (the `bluetooth-central` background mode). Main thread only.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosBleButton(prefsName: String = "ble_button", private val onPress: () -> Unit) {
    private val prefs = NsPrefs(prefsName)
    private val scope = MainScope()
    private val service = CBUUID.UUIDWithString(BleButtonProtocol.SERVICE)
    private val pressField = CBUUID.UUIDWithString(BleButtonProtocol.PRESS)
    private val keyField = CBUUID.UUIDWithString(BleButtonProtocol.KEY)
    private val _status = MutableStateFlow(BleButtonStatus.Off)
    private var held = false
    private var restart: Job? = null

    // iOS does not keep the button while the app only talks to it: this field does.
    private var button: CBPeripheral? = null

    /** Made on the first use, because iOS asks for the permission at that moment. */
    private var central: CBCentralManager? = null

    /** This phone's key. Made once and kept, also by [forget], so the phone can always come back to its own button. */
    private val key: ByteArray by lazy {
        BleButtonProtocol.keyFromText(prefs.getString(KEY_KEY))
            ?: ByteArray(BleButtonProtocol.KEY_LENGTH).also { new ->
                new.usePinned { arc4random_buf(it.addressOf(0), new.size.toULong()) }
                prefs.putString(KEY_KEY, BleButtonProtocol.keyToText(new))
            }
    }

    private var hasButton: Boolean
        get() = prefs.getBoolean(KEY_HAS_BUTTON) ?: false
        set(value) = prefs.putBoolean(KEY_HAS_BUTTON, value)

    private val searchStatus get() = if (hasButton) BleButtonStatus.Searching else BleButtonStatus.Binding

    val status: StateFlow<BleButtonStatus> = _status.asStateFlow()

    /** Keeps the button connected while [on]. */
    fun hold(on: Boolean) {
        if (on == held) return
        held = on
        if (on && central == null) {
            // The answer arrives in centralManagerDidUpdateState.
            central = CBCentralManager(delegate = centralDelegate, queue = null)
        } else {
            reconnect()
        }
    }

    /** The next free button that is pressed becomes the one of this phone. */
    fun forget() {
        hasButton = false
    }

    private fun reconnect() {
        drop()
        _status.value = when {
            !held -> BleButtonStatus.Off
            else -> when (central?.state) {
                CBManagerStatePoweredOn -> searchStatus.also { search() }
                CBManagerStateUnauthorized -> BleButtonStatus.NoPermission
                CBManagerStatePoweredOff, CBManagerStateUnsupported -> BleButtonStatus.BluetoothOff
                // Not known yet, or Bluetooth restarts: the next centralManagerDidUpdateState tells.
                else -> searchStatus
            }
        }
    }

    private fun drop() {
        restart?.cancel()
        val old = button
        button = null
        old?.delegate = null
        // With Bluetooth off there is nothing left to stop.
        if (central?.state != CBManagerStatePoweredOn) return
        central?.stopScan()
        old?.let { central?.cancelPeripheralConnection(it) }
    }

    private fun search() {
        // Every advert is needed: a free button changes its advert when it is pressed.
        central?.scanForPeripheralsWithServices(listOf(service), mapOf<Any?, Any>(CBCentralManagerScanOptionAllowDuplicatesKey to true))
        retry(SCAN_RENEW)
    }

    private fun retry(after: Duration) {
        restart?.cancel()
        restart = scope.launch {
            delay(after)
            restart = null
            reconnect()
        }
    }

    /** A connection request has no time limit on iOS: it waits until the button comes back. */
    private fun lost(peripheral: CBPeripheral) {
        if (peripheral != button) return
        restart?.cancel()
        if (central?.state == CBManagerStatePoweredOn && hasButton) {
            _status.value = searchStatus
            central?.connectPeripheral(peripheral, options = null)
        } else {
            reconnect()
        }
    }

    // `delegate` is a weak reference: these fields keep the objects alive.
    private val centralDelegate = object : NSObject(), CBCentralManagerDelegateProtocol {
        override fun centralManagerDidUpdateState(central: CBCentralManager) = reconnect()

        override fun centralManager(
            central: CBCentralManager,
            didDiscoverPeripheral: CBPeripheral,
            advertisementData: Map<Any?, *>,
            RSSI: NSNumber,
        ) {
            if (button != null) return
            val advert = (advertisementData[CBAdvertisementDataManufacturerDataKey] as? NSData)?.toBytes()
            if (!BleButtonProtocol.isForMe(advert?.withoutCompany(), key, binding = !hasButton)) return
            central.stopScan()
            button = didDiscoverPeripheral
            didDiscoverPeripheral.delegate = buttonDelegate
            central.connectPeripheral(didDiscoverPeripheral, options = null)
            retry(CONNECT_TIMEOUT)
        }

        override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) {
            if (didConnectPeripheral != button) return
            retry(CONNECT_TIMEOUT)
            didConnectPeripheral.discoverServices(listOf(service))
        }

        @ObjCSignatureOverride
        override fun centralManager(central: CBCentralManager, didFailToConnectPeripheral: CBPeripheral, error: NSError?) {
            if (didFailToConnectPeripheral == button) retry(SCAN_RETRY)
        }

        @ObjCSignatureOverride
        override fun centralManager(central: CBCentralManager, didDisconnectPeripheral: CBPeripheral, error: NSError?) =
            lost(didDisconnectPeripheral)
    }

    private val buttonDelegate = object : NSObject(), CBPeripheralDelegateProtocol {
        override fun peripheral(peripheral: CBPeripheral, didDiscoverServices: NSError?) {
            if (peripheral != button) return
            val found = peripheral.services?.firstOrNull { (it as? CBService)?.UUID == service } as? CBService
            if (found == null) retry(SCAN_RETRY) else peripheral.discoverCharacteristics(listOf(pressField, keyField), forService = found)
        }

        @ObjCSignatureOverride
        override fun peripheral(peripheral: CBPeripheral, didDiscoverCharacteristicsForService: CBService, error: NSError?) {
            if (peripheral != button) return
            val press = didDiscoverCharacteristicsForService.field(pressField)
            if (press == null) retry(SCAN_RETRY) else peripheral.setNotifyValue(true, forCharacteristic = press)
        }

        @ObjCSignatureOverride
        override fun peripheral(peripheral: CBPeripheral, didUpdateNotificationStateForCharacteristic: CBCharacteristic, error: NSError?) {
            if (peripheral != button) return
            val field = didUpdateNotificationStateForCharacteristic.service?.field(keyField)
            // The button answers with Accepted or Refused.
            if (error != null || field == null) retry(SCAN_RETRY)
            else peripheral.writeValue(key.toData(), forCharacteristic = field, type = CBCharacteristicWriteWithResponse)
        }

        @ObjCSignatureOverride
        override fun peripheral(peripheral: CBPeripheral, didUpdateValueForCharacteristic: CBCharacteristic, error: NSError?) {
            if (peripheral != button || error != null) return
            when (didUpdateValueForCharacteristic.value?.toBytes()?.let(BleButtonProtocol::event)) {
                BleButtonProtocol.Event.Down -> if (_status.value == BleButtonStatus.Connected) onPress()
                BleButtonProtocol.Event.Accepted -> {
                    restart?.cancel()
                    hasButton = true
                    _status.value = BleButtonStatus.Connected
                }
                BleButtonProtocol.Event.Refused -> {
                    drop()
                    _status.value = searchStatus
                    retry(SCAN_RETRY)
                }
                BleButtonProtocol.Event.Up, null -> Unit
            }
        }
    }

    private fun CBService.field(id: CBUUID): CBCharacteristic? =
        characteristics?.firstOrNull { (it as? CBCharacteristic)?.UUID == id } as? CBCharacteristic

    /** iOS gives the advert data with the company number in front, low byte first. */
    private fun ByteArray.withoutCompany(): ByteArray? {
        if (size < 2) return null
        val company = (this[0].toInt() and 0xFF) or ((this[1].toInt() and 0xFF) shl 8)
        return if (company == BleButtonProtocol.COMPANY) copyOfRange(2, size) else null
    }

    private fun NSData.toBytes(): ByteArray = bytes?.readBytes(length.toInt()) ?: ByteArray(0)

    private fun ByteArray.toData(): NSData = memScoped { NSData.create(bytes = allocArrayOf(this@toData), length = size.toULong()) }

    private companion object {
        const val KEY_KEY = "key"
        const val KEY_HAS_BUTTON = "has_button"
        val CONNECT_TIMEOUT = 15.seconds
        val SCAN_RETRY = 10.seconds
        val SCAN_RENEW = 10.minutes
    }
}
