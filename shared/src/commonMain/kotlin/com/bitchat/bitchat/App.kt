package com.bitchat.bitchat

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// Modern Color Palette
private val PrimaryColor = Color(0xFF6C63FF)
private val PrimaryDark = Color(0xFF5A52D5)
private val SecondaryColor = Color(0xFF4ECDC4)
private val BackgroundLight = Color(0xFFF7F7FC)
private val SurfaceColor = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF2D3142)
private val TextSecondary = Color(0xFF9E9E9E)
private val AccentColor = Color(0xFFFF6B9D)
private val SuccessColor = Color(0xFF4CAF50)
private val MessageSent = Color(0xFF6C63FF)
private val MessageReceived = Color(0xFFE8E8F5)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun App(bluetoothManager: BluetoothManager) {
    val viewModel = remember { MainViewModel(bluetoothManager) }
    val devices by viewModel.devices.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()

    MaterialTheme(
        colors = lightColors(
            primary = PrimaryColor,
            primaryVariant = PrimaryDark,
            secondary = SecondaryColor,
            background = BackgroundLight,
            surface = SurfaceColor
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BackgroundLight
        ) {
            AnimatedContent(
                targetState = connectionStatus == ConnectionStatus.CONNECTED,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) with
                            fadeOut(animationSpec = tween(300))
                }
            ) { isConnected ->
                if (isConnected) {
                    ChatScreen(
                        messages = messages,
                        onSendMessage = { viewModel.sendMessage(it) },
                        onDisconnect = { viewModel.disconnect() }
                    )
                } else {
                    DeviceListScreen(
                        devices = devices,
                        connectionStatus = connectionStatus,
                        onStartScan = { viewModel.startScan() },
                        onStartServer = { viewModel.startServer() },
                        onConnectToDevice = { viewModel.connectToDevice(it) }
                    )
                }
            }
        }
    }
}


@Composable
fun DeviceListScreen(
    devices: List<BluetoothDevice>,
    connectionStatus: ConnectionStatus,
    onStartScan: () -> Unit,
    onStartServer: () -> Unit,
    onConnectToDevice: (BluetoothDevice) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // Modern Header with Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryColor, PrimaryDark)
                    )
                )
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "BitChat",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusIndicator(connectionStatus)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (connectionStatus) {
                            ConnectionStatus.DISCONNECTED -> "Ready to connect"
                            ConnectionStatus.CONNECTING -> "Connecting..."
                            ConnectionStatus.CONNECTED -> "Connected"
                        },
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModernButton(
                text = "Scan Devices",
                onClick = onStartScan,
                modifier = Modifier.weight(1f)
            )
            ModernButton(
                text = "Be Discoverable",
                onClick = onStartServer,
                modifier = Modifier.weight(1f),
                color = SecondaryColor
            )
        }

        // Devices Header
        if (devices.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(TextSecondary.copy(alpha = 0.2f))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Available Devices (${devices.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
            }
        }

        // Device List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (devices.isEmpty() && connectionStatus == ConnectionStatus.DISCONNECTED) {
                item {
                    EmptyStateView()
                }
            }
            
            items(devices) { device ->
                ModernDeviceItem(
                    device = device,
                    onClick = { onConnectToDevice(device) }
                )
            }
            
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun StatusIndicator(status: ConnectionStatus) {
    val color = when (status) {
        ConnectionStatus.DISCONNECTED -> Color.White.copy(alpha = 0.5f)
        ConnectionStatus.CONNECTING -> AccentColor
        ConnectionStatus.CONNECTED -> SuccessColor
    }
    
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        )
    )
    
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = if (status == ConnectionStatus.CONNECTING) alpha else 1f))
    )
}

@Composable
fun EmptyStateView() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(TextSecondary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "📱",
                fontSize = 40.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No devices found",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tap 'Scan Devices' to find nearby devices\nor 'Be Discoverable' to let others find you",
            fontSize = 14.sp,
            color = TextSecondary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
fun ModernButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = PrimaryColor,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = color.copy(alpha = 0.3f)
            ),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = color,
            disabledBackgroundColor = color.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.elevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        enabled = enabled
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ModernDeviceItem(device: BluetoothDevice, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = PrimaryColor.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(20.dp),
        backgroundColor = SurfaceColor,
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Device Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PrimaryColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "📲",
                    fontSize = 24.sp
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Device Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = device.address,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Connect Button
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = PrimaryColor
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Connect",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}


@Composable
fun ChatScreen(
    messages: List<String>,
    onSendMessage: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // Chat Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryColor, PrimaryDark)
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SuccessColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        fontSize = 24.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Connected",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Bluetooth Chat Active",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                
                Button(
                    onClick = onDisconnect,
                    modifier = Modifier
                        .height(40.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = Color.White.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Disconnect",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyChatView()
                }
            }
            
            items(messages) { message ->
                MessageBubble(message = message)
            }
        }

        // Message Input Area
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SurfaceColor,
            elevation = 8.dp
        ) {
            MessageInput(onSendMessage = onSendMessage)
        }
    }
}

@Composable
fun EmptyChatView() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(TextSecondary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "💬",
                fontSize = 40.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No messages yet",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Start the conversation!",
            fontSize = 14.sp,
            color = TextSecondary.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun MessageBubble(message: String) {
    val isSentByMe = message.startsWith("Me:")
    val cleanMessage = message.removePrefix("Me: ").removePrefix("Other: ")
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSentByMe) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isSentByMe) 20.dp else 4.dp,
                        bottomEnd = if (isSentByMe) 4.dp else 20.dp
                    )
                ),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isSentByMe) 20.dp else 4.dp,
                bottomEnd = if (isSentByMe) 4.dp else 20.dp
            ),
            backgroundColor = if (isSentByMe) MessageSent else MessageReceived,
            elevation = 0.dp
        ) {
            Text(
                text = cleanMessage,
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
                color = if (isSentByMe) Color.White else TextPrimary,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun MessageInput(onSendMessage: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(24.dp),
            backgroundColor = BackgroundLight,
            elevation = 0.dp
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Type a message...",
                        color = TextSecondary.copy(alpha = 0.6f)
                    )
                },
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    textColor = TextPrimary
                ),
                maxLines = 4
            )
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // Send Button
        FloatingActionButton(
            onClick = {
                if (text.isNotBlank()) {
                    onSendMessage(text)
                    text = ""
                }
            },
            modifier = Modifier.size(56.dp),
            backgroundColor = if (text.isBlank()) TextSecondary.copy(alpha = 0.3f) else PrimaryColor,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 4.dp
            )
        ) {
            Text(
                text = "➤",
                fontSize = 24.sp,
                color = Color.White
            )
        }
    }
}

