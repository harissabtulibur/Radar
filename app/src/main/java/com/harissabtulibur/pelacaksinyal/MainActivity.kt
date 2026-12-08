package com.harissabtulibur.pelacaksinyal

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private val DeepNavyBackground = Color(0xFF050914)
private val SlateSurface = Color(0xFF0D1526)
private val SlateSurfaceVariant = Color(0xFF162033)
private val SkyCyanPrimary = Color(0xFF38BDF8)
private val EmeraldSecondary = Color(0xFF22C55E)
private val AmberTertiary = Color(0xFFFACC15)

private val PelacakColorScheme = darkColorScheme(
    primary = SkyCyanPrimary,
    onPrimary = Color(0xFF031525),
    secondary = EmeraldSecondary,
    onSecondary = Color(0xFF03210E),
    tertiary = AmberTertiary,
    onTertiary = Color(0xFF261D00),
    background = DeepNavyBackground,
    onBackground = Color(0xFFF1F5F9),
    surface = SlateSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF24324B),
    error = Color(0xFFF87171)
)

private val PelacakTypography = Typography(
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

class MainActivity : ComponentActivity() {

    private val radarViewModel: RadarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        enterImmersiveFullscreen()
        requestHighRefreshRate()

        setContent {
            MaterialTheme(
                colorScheme = PelacakColorScheme,
                typography = PelacakTypography
            ) {
                RadarScreen(viewModel = radarViewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveFullscreen()
        }
    }

    private fun enterImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun requestHighRefreshRate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val modes = display?.supportedModes ?: return
                val highestRefreshMode = modes.maxByOrNull { it.refreshRate } ?: return
                val params: WindowManager.LayoutParams = window.attributes
                params.preferredDisplayModeId = highestRefreshMode.modeId
                window.attributes = params
            } else {
                @Suppress("DEPRECATION")
                val maxRate = windowManager.defaultDisplay?.supportedModes
                    ?.maxOfOrNull { it.refreshRate } ?: 120f
                val params = window.attributes
                params.preferredRefreshRate = maxRate
                window.attributes = params
            }
        } catch (_: Exception) {
            // Abaikan jika perangkat tidak mengizinkan perubahan mode refresh rate
        }
    }
}
