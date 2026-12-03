package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val WhereAlarmColorScheme = darkColorScheme(
    primary = AlarmOrange,
    onPrimary = Color.White,
    primaryContainer = AlarmOrangeContainer,
    onPrimaryContainer = AlarmOrangeBright,
    secondary = MintEmerald,
    onSecondary = NavyCanvas,
    secondaryContainer = MintEmeraldContainer,
    onSecondaryContainer = MintEmerald,
    tertiary = AlarmOrangeBright,
    onTertiary = NavyCanvas,
    background = NavyCanvas,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextMuted,
    outline = NavyBorder,
    outlineVariant = NavyBorder.copy(alpha = 0.55f),
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

private val WhereAlarmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WhereAlarmTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = WhereAlarmColorScheme,
        typography = WhereAlarmTypography,
        shapes = WhereAlarmShapes,
        content = content
    )
}
