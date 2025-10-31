package com.bitchat.bitchat

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.CoreBluetooth.*
import platform.Foundation.NSData
import platform.Foundation.NSObject
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding

private val SERVICE_UUID = CBUUID.UUIDWithString("00001101-0000-1000-8000-00805F9B34FB")
private val CHARACTERISTIC_UUID = CBUUID.UUIDWithString("00001102-0000-1000-8000-00805F9B34FB")

actual class BluetoothManager actual constructor(context: Any) {

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    actual val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    actual val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus

    private val _receivedMessages = MutableStateFlow<List<String>>(emptyList())
    actual val receivedMessages: StateFlow<List<String>> = _receivedMessages

    private val centralManagerDelegate = CentralManagerDelegate()
    private val peripheralManagerDelegate = PeripheralManagerDelegate()

    private val centralManager = CBCentralManager(centralManagerDelegate, null)
    private var peripheralManager: CBPeripheralManager? = null

    private var connectedPeripheral: CBPeripheral? = null

    actual fun startDiscovery() {
        _discoveredDevices.value = emptyList()
        centralManager.scanForPeripheralsWithServices(null, null)
    }

    actual fun stopDiscovery() {
        centralManager.stopScan()
    }

    actual fun connect(device: BluetoothDevice) {
        connectedPeripheral = device.peripheral
        connectedPeripheral?.delegate = centralManagerDelegate
        centralManager.connectPeripheral(connectedPeripheral!!, null)
    }

    actual fun disconnect() {
        connectedPeripheral?.let {
            centralManager.cancelPeripheralConnection(it)
        }
    }

    actual fun sendMessage(message: String) {
        val data = NSString.create(string = message).dataUsingEncoding(NSUTF8StringEncoding)
        connectedPeripheral?.let { peripheral ->
            peripheral.services?.forEach { service ->
                service.characteristics?.forEach { characteristic ->
                    if (characteristic.UUID == CHARACTERISTIC_UUID) {
                        peripheral.writeValue(data!!, forCharacteristic = characteristic, type = CBCharacteristicWriteWithResponse)
                    }
                }
            }
        }
    }

    actual fun startServer() {
        peripheralManager = CBPeripheralManager(peripheralManagerDelegate, null)
    }

    actual fun stopServer() {
        peripheralManager?.stopAdvertising()
        peripheralManager = null
    }

    private inner class CentralManagerDelegate : NSObject(), CBCentralManagerDelegateProtocol, CBPeripheralDelegateProtocol {
        override fun centralManagerDidUpdateState(central: CBCentralManager) {
            if (central.state == CBManagerStatePoweredOn) {
                startDiscovery()
            }
        }

        override fun centralManager(
            central: CBCentralManager,
            didDiscoverPeripheral: CBPeripheral,
            advertisementData: Map<*, *్రే,
            RSSI: NSNumber
        ) {
            val device = BluetoothDevice(didDiscoverPeripheral, Unit)
            if (_discoveredDevices.value.find { it.address == device.address } == null) {
                _discoveredDevices.value = _discoveredDevices.value + device
            }
        }

        override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) {
            _connectionStatus.value = ConnectionStatus.CONNECTED
            didConnectPeripheral.delegate = this
            didConnectPeripheral.discoverServices(null)
        }

        override fun centralManager(
            central: CBCentralManager,
            didDisconnectPeripheral: CBPeripheral,
            error: NSError?
        ) {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
        }

        override fun peripheral(peripheral: CBPeripheral, didDiscoverServices: NSError?) {
            didDiscoverServices?.let {
                return
            }
            peripheral.services?.forEach { service ->
                peripheral.discoverCharacteristics(null, forService = service as CBService)
            }
        }

        override fun peripheral(peripheral: CBPeripheral, didDiscoverCharacteristicsForService: CBService, error: NSError?) {
            error?.let {
                return
            }
            didDiscoverCharacteristicsForService.characteristics?.forEach { characteristic ->
                peripheral.setNotifyValue(true, forCharacteristic = characteristic as CBCharacteristic)
            }
        }

        override fun peripheral(peripheral: CBPeripheral, didUpdateValueForCharacteristic: CBCharacteristic, error: NSError?) {
            error?.let {
                return
            }
            val data = didUpdateValueForCharacteristic.value
            data?.let {
                val message = NSString.create(data = it, encoding = NSUTF8StringEncoding) as String
                _receivedMessages.value = _receivedMessages.value + message
            }
        }
    }

    private inner class PeripheralManagerDelegate : NSObject(), CBPeripheralManagerDelegateProtocol {
        override fun peripheralManagerDidUpdateState(peripheral: CBPeripheralManager) {
            if (peripheral.state == CBManagerStatePoweredOn) {
                val service = CBMutableService(SERVICE_UUID, true)
                val characteristic = CBMutableCharacteristic(
                    CHARACTERISTIC_UUID,
                    CBCharacteristicPropertyRead or CBCharacteristicPropertyWrite or CBCharacteristicPropertyNotify,
                    null,
                    CBAttributePermissionsReadable or CBAttributePermissionsWriteable
                )
                service.characteristics = listOf(characteristic)
                peripheralManager?.addService(service)
            }
        }

        override fun peripheralManager(peripheral: CBPeripheralManager, didAddService: CBService, error: NSError?) {
            error?.let {
                return
            }
            peripheralManager?.startAdvertising(mapOf(CBAdvertisementDataServiceUUIDsKey to listOf(SERVICE_UUID)))
        }
    }
}

actual class BluetoothDevice actual constructor(private val device: Any, context: Any) {
    internal val peripheral = device as CBPeripheral
    actual val name: String
        get() = peripheral.name ?: "Unknown"
    actual val address: String
        get() = peripheral.identifier.UUIDString
}
