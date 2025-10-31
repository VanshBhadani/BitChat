package com.bitchat.bitchat

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

class MainViewModel(private val bluetoothManager: BluetoothManager) {

    private val _devices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val devices: StateFlow<List<BluetoothDevice>> = _devices

    private val _messages = MutableStateFlow<List<String>>(emptyList())
    val messages: StateFlow<List<String>> = _messages

    val connectionStatus: StateFlow<ConnectionStatus> = bluetoothManager.connectionStatus

    private val viewModelScope = CoroutineScope(Dispatchers.Main)

    init {
        bluetoothManager.discoveredDevices
            .onEach { _devices.value = it }
            .launchIn(viewModelScope)

        bluetoothManager.receivedMessages
            .onEach { _messages.value = it }
            .launchIn(viewModelScope)
    }

    fun startScan() {
        bluetoothManager.startDiscovery()
    }

    fun startServer() {
        bluetoothManager.startServer()
    }

    fun connectToDevice(device: BluetoothDevice) {
        bluetoothManager.connect(device)
    }

    fun disconnect() {
        bluetoothManager.disconnect()
    }

    fun sendMessage(message: String) {
        bluetoothManager.sendMessage(message)
    }
}