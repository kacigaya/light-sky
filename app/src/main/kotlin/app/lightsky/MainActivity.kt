package app.lightsky

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.lightsky.ui.LightSkyApp
import app.lightsky.ui.theme.LightSkyTheme

class mainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LightSkyTheme { LightSkyApp() } }
    }
}
