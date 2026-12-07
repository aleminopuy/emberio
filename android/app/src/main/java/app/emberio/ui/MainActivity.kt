package app.emberio.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.emberio.EmberioApp
import app.emberio.service.MugService

class MainActivity : ComponentActivity() {
    private val repository get() = (application as EmberioApp).repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status bar icons over the coloured top, like the watch's status bar.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            EmberioTheme {
                MainScreen(repository)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        repository.refreshPermissions()
        MugService.startIfReady(this)
    }
}
