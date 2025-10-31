import androidx.compose.ui.window.ComposeUIViewController
import com.bitchat.bitchat.BluetoothManager
import com.bitchat.bitchat.App

fun MainViewController() = ComposeUIViewController {
    val bluetoothManager = BluetoothManager(this)
    App(bluetoothManager)
}
