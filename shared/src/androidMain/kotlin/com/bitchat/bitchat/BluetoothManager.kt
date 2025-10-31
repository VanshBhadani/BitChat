package com.bitchat.bitchat

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice as AndroidBluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.*

private const val NAME = "BitChat"
private val MY_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

actual class BluetoothManager actual constructor(private val context: Any) {
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private val androidContext = context as Context

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    actual val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    actual val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus

    private val _receivedMessages = MutableStateFlow<List<String>>(emptyList())
    actual val receivedMessages: StateFlow<List<String>> = _receivedMessages

    private var connectedThread: ConnectedThread? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action: String = intent.action!!
            when (action) {
                AndroidBluetoothDevice.ACTION_FOUND -> {
                    val device: AndroidBluetoothDevice? =
                        intent.getParcelableExtra(AndroidBluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        val bluetoothDevice = BluetoothDevice(it, androidContext)
                        if (_discoveredDevices.value.find { it.address == bluetoothDevice.address } == null) {
                            _discoveredDevices.value = _discoveredDevices.value + bluetoothDevice
                        }
                    }
                }
            }
        }
    }

    actual fun startDiscovery() {
        if (ActivityCompat.checkSelfPermission(
                androidContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        _discoveredDevices.value = emptyList()
        val filter = IntentFilter(AndroidBluetoothDevice.ACTION_FOUND)
        androidContext.registerReceiver(receiver, filter)
        bluetoothAdapter?.startDiscovery()
    }

    actual fun stopDiscovery() {
        if (ActivityCompat.checkSelfPermission(
                androidContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        bluetoothAdapter?.cancelDiscovery()
        androidContext.unregisterReceiver(receiver)
    }

    actual fun connect(device: BluetoothDevice) {
        ConnectThread(device).start()
    }

    actual fun disconnect() {
        connectedThread?.cancel()
    }

    actual fun sendMessage(message: String) {
        connectedThread?.write(message.toByteArray())
    }

    actual fun startServer() {
        AcceptThread().start()
    }

    actual fun stopServer() {
        // Not implemented
    }

    private inner class AcceptThread : Thread() {
        private val serverSocket: BluetoothServerSocket? by lazy(LazyThreadSafetyMode.NONE) {
            if (ActivityCompat.checkSelfPermission(
                    androidContext,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return@lazy null
            }
            bluetoothAdapter?.listenUsingInsecureRfcommWithServiceRecord(NAME, MY_UUID)
        }

        override fun run() {
            var shouldLoop = true
            while (shouldLoop) {
                val socket: BluetoothSocket? = try {
                    serverSocket?.accept()
                } catch (e: IOException) {
                    shouldLoop = false
                    null
                }
                socket?.also {
                    manageMyConnectedSocket(it)
                    serverSocket?.close()
                    shouldLoop = false
                }
            }
        }

        fun cancel() {
            try {
                serverSocket?.close()
            } catch (e: IOException) {
            }
        }
    }

    private inner class ConnectThread(private val device: BluetoothDevice) : Thread() {
        private val mmSocket: BluetoothSocket? by lazy(LazyThreadSafetyMode.NONE) {
            if (ActivityCompat.checkSelfPermission(
                    androidContext,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return@lazy null
            }
            val androidDevice = bluetoothAdapter?.getRemoteDevice(device.address)
            androidDevice?.createInsecureRfcommSocketToServiceRecord(MY_UUID)
        }

        public override fun run() {
            if (ActivityCompat.checkSelfPermission(
                    androidContext,
                    Manifest.permission.BLUETOOTH_SCAN
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            bluetoothAdapter?.cancelDiscovery()

            mmSocket?.let { socket ->
                if (ActivityCompat.checkSelfPermission(
                        androidContext,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
                socket.connect()
                manageMyConnectedSocket(socket)
            }
        }

        fun cancel() {
            try {
                mmSocket?.close()
            } catch (e: IOException) {
            }
        }
    }

    private inner class ConnectedThread(private val mmSocket: BluetoothSocket) : Thread() {
        private val mmInStream: InputStream = mmSocket.inputStream
        private val mmOutStream: OutputStream = mmSocket.outputStream
        private val mmBuffer: ByteArray = ByteArray(1024)

        override fun run() {
            var numBytes: Int
            while (true) {
                numBytes = try {
                    mmInStream.read(mmBuffer)
                } catch (e: IOException) {
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                    break
                }
                val incomingMessage = String(mmBuffer, 0, numBytes)
                _receivedMessages.value = _receivedMessages.value + incomingMessage
            }
        }

        fun write(bytes: ByteArray) {
            try {
                mmOutStream.write(bytes)
            } catch (e: IOException) {
            }
        }

        fun cancel() {
            try {
                mmSocket.close()
            } catch (e: IOException) {
            }
        }
    }

    private fun manageMyConnectedSocket(socket: BluetoothSocket) {
        _connectionStatus.value = ConnectionStatus.CONNECTED
        connectedThread = ConnectedThread(socket)
        connectedThread?.start()
    }
}

actual class BluetoothDevice actual constructor(private val device: Any, private val context: Any) {
    internal val androidDevice = device as AndroidBluetoothDevice
    private val androidContext = context as Context
    actual val name: String
        get() = if (ActivityCompat.checkSelfPermission(
                androidContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            "Unknown"
        } else {
            androidDevice.name ?: "Unknown"
        }
    actual val address: String
        get() = androidDevice.address
}
