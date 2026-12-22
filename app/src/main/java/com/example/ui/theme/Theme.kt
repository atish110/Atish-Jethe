package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ControlPanelLightColorScheme = lightColorScheme(
    primary = InterstitialBlue,
    onPrimary = Color.White,
    primaryContainer = InterstitialBlueSoft,
    onPrimaryContainer = InterstitialBlueDark,
    secondary = RewardedRed,
    onSecondary = Color.White,
    secondaryContainer = RewardedRedSoft,
    onSecondaryContainer = RewardedRedDark,
    tertiary = BannerTeal,
    onTertiary = Color.White,
    tertiaryContainer = BannerTealSoft,
    onTertiaryContainer = BannerTeal,
    background = LightBackground,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = SoftSurface,
    surfaceContainer = LightBackground,
    surfaceContainerHigh = SurfaceMuted,
    surfaceContainerHighest = BorderLight,
    outline = BorderLight,
    outlineVariant = BorderStrong,
    error = StatusRed,
    onError = Color.White,
    errorContainer = StatusRedSoft,
    onErrorContainer = StatusRed,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun UnityAdsControlPanelTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = true
                insetsController.isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = ControlPanelLightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
