package com.bitchat.bitchat

import kotlinx.coroutines.flow.StateFlow

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

expect class BluetoothManager(context: Any) {
    val discoveredDevices: StateFlow<List<BluetoothDevice>>
    val connectionStatus: StateFlow<ConnectionStatus>
    val receivedMessages: StateFlow<List<String>>

    fun startDiscovery()
    fun stopDiscovery()
    fun connect(device: BluetoothDevice)
    fun disconnect()
    fun sendMessage(message: String)
    fun startServer()
    fun stopServer()
}

expect class BluetoothDevice(device: Any, context: Any) {
    val name: String
    val address: String
}
