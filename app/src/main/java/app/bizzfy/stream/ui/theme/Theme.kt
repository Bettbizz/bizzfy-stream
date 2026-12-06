package app.bizzfy.stream.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object BizzfyColors {
    val Background = Color(0xFF0A0A0A)
    val Surface = Color(0xFF141414)
    val Surface2 = Color(0xFF1F1F1F)
    val Text = Color(0xFFF5F5F1)
    val Muted = Color(0xFFB3B3B3)
    val Accent = Color(0xFFE50914)
    val Focus = Color(0xFFFFFFFF)
    val Live = Color(0xFFE50914)
    val Success = Color(0xFF46D369)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val scheme = darkColorScheme(
    primary = BizzfyColors.Accent,
    secondary = BizzfyColors.Text,
    background = BizzfyColors.Background,
    surface = BizzfyColors.Surface,
    onPrimary = BizzfyColors.Text,
    onSecondary = BizzfyColors.Background,
    onBackground = BizzfyColors.Text,
    onSurface = BizzfyColors.Text,
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BizzfyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalContentColor provides BizzfyColors.Text) {
            content()
        }
    }
}
