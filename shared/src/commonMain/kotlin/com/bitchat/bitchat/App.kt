package com.bitchat.bitchat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun App(bluetoothManager: BluetoothManager) {
    val viewModel = remember { MainViewModel(bluetoothManager) }
    val devices by viewModel.devices.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("BitChat - ${connectionStatus.name}") })
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row {
                    Button(onClick = { viewModel.startScan() }) {
                        Text("Start Scan")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { viewModel.startServer() }) {
                        Text("Start Server")
                    }
                }


                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(devices) { device ->
                        DeviceItem(device = device, onClick = { viewModel.connectToDevice(device) })
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                MessageInput(onSendMessage = { viewModel.sendMessage(it) })

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(messages) { message ->
                        Text(text = message)
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceItem(device: BluetoothDevice, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = device.name, modifier = Modifier.weight(1f))
            Button(onClick = onClick) {
                Text("Connect")
            }
        }
    }
}

@Composable
fun MessageInput(onSendMessage: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            label = { Text("Message") }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = {
            onSendMessage(text)
            text = ""
        }) {
            Text("Send")
        }
    }
}
