package com.uju.pocketedit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.uju.pocketedit.ui.EditorScreen

private val ClassicDarkScheme = darkColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    secondary = Color(0xFF23A7D6),
    onSecondary = Color.White,
    background = Color(0xFF111111),
    onBackground = Color.White,
    surface = Color(0xFF222222),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF333333),
    onSurfaceVariant = Color(0xFFBEBEBE),
    outline = Color(0xFF444444)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = ClassicDarkScheme) {
                EditorScreen()
            }
        }
    }
}
