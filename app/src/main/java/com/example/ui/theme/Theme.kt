package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppearanceSettings
import com.example.data.GeometryStyle
import com.example.data.ThemeMode

data class KatroDesignSpec(
    val isExpressive: Boolean = false,
    val isLightTheme: Boolean = false,
    val cardRadius: Dp = 16.dp,
    val buttonRadius: Dp = 16.dp,
    val heroIconRadius: Dp = 22.dp,
    val chipRadius: Dp = 12.dp,
    val sheetRadius: Dp = 24.dp,
)

val LocalKatroDesignSpec = staticCompositionLocalOf { KatroDesignSpec() }

object KatroMotion {
    fun <T> uiSpring(isExpressive: Boolean) = spring<T>(
        dampingRatio = if (isExpressive) Spring.DampingRatioMediumBouncy else Spring.DampingRatioNoBouncy,
        stiffness = if (isExpressive) Spring.StiffnessMediumLow else Spring.StiffnessMedium,
    )
}

private val AmoledMonoScheme = darkColorScheme(
    primary = AmoledWhite,
    onPrimary = AmoledBlack,
    primaryContainer = AmoledCardHighest,
    onPrimaryContainer = AmoledWhite,
    secondary = AmoledWhite,
    onSecondary = AmoledBlack,
    secondaryContainer = AmoledCardElevated,
    onSecondaryContainer = AmoledWhite,
    tertiary = AmoledTextSecondary,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = AmoledWhite,
    surface = AmoledSurface,
    onSurface = AmoledWhite,
    surfaceVariant = AmoledCard,
    onSurfaceVariant = AmoledTextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledCard,
    surfaceContainer = AmoledCard,
    surfaceContainerHigh = AmoledCardElevated,
    surfaceContainerHighest = AmoledCardHighest,
    outline = AmoledOutlineStrong,
    outlineVariant = AmoledOutline,
    error = StatusRed,
    onError = AmoledBlack,
    errorContainer = Color(0xFF2B1414),
    onErrorContainer = StatusRed,
)

private val PureWhiteScheme = darkColorScheme().copy(
    primary = PureWhiteTextPrimary,
    onPrimary = PureWhiteBg,
    primaryContainer = PureWhiteCardHighest,
    onPrimaryContainer = PureWhiteTextPrimary,
    secondary = PureWhiteTextPrimary,
    onSecondary = PureWhiteBg,
    secondaryContainer = PureWhiteCardElevated,
    onSecondaryContainer = PureWhiteTextPrimary,
    tertiary = PureWhiteTextSecondary,
    onTertiary = PureWhiteBg,
    background = PureWhiteBg,
    onBackground = PureWhiteTextPrimary,
    surface = PureWhiteBg,
    onSurface = PureWhiteTextPrimary,
    surfaceVariant = PureWhiteCard,
    onSurfaceVariant = PureWhiteTextSecondary,
    surfaceContainerLowest = PureWhiteBg,
    surfaceContainerLow = PureWhiteCard,
    surfaceContainer = PureWhiteCard,
    surfaceContainerHigh = PureWhiteCardElevated,
    surfaceContainerHighest = PureWhiteCardHighest,
    outline = PureWhiteOutlineStrong,
    outlineVariant = PureWhiteOutline,
    error = Color(0xFFB3261E),
    onError = PureWhiteBg,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

private fun customAccentOnAmoled(accent: Color): ColorScheme {
    val onAccent = if (accent.luminance() > 0.45f) AmoledBlack else AmoledWhite
    return AmoledMonoScheme.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = accent,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accent.copy(alpha = 0.14f),
        onSecondaryContainer = accent,
    )
}

@Composable
fun KatroFlashTheme(
    settings: AppearanceSettings,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isExpressive = settings.geometryStyle == GeometryStyle.EXPRESSIVE_M3

    val colorScheme = when {
        settings.dynamicColorsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = dynamicDarkColorScheme(context)
            base.copy(
                background = if (settings.themeMode == ThemeMode.PURE_WHITE) base.background else AmoledBlack,
                surface = if (settings.themeMode == ThemeMode.PURE_WHITE) base.surface else AmoledBlack,
                surfaceContainer = if (settings.themeMode == ThemeMode.PURE_WHITE) base.surfaceContainer else AmoledCard,
                surfaceContainerHigh = if (settings.themeMode == ThemeMode.PURE_WHITE) base.surfaceContainerHigh else AmoledCardElevated,
                outlineVariant = if (settings.themeMode == ThemeMode.PURE_WHITE) base.outlineVariant else AmoledOutline,
            )
        }
        settings.themeMode == ThemeMode.PURE_WHITE -> PureWhiteScheme
        settings.themeMode == ThemeMode.CUSTOM_ACCENT -> customAccentOnAmoled(Color(settings.customAccentArgb))
        else -> AmoledMonoScheme
    }

    val isLightTheme = settings.themeMode == ThemeMode.PURE_WHITE && !settings.dynamicColorsEnabled

    val designSpec = KatroDesignSpec(
        isExpressive = isExpressive,
        isLightTheme = isLightTheme,
        cardRadius = if (isExpressive) 26.dp else 16.dp,
        buttonRadius = if (isExpressive) 28.dp else 16.dp,
        heroIconRadius = if (isExpressive) 28.dp else 22.dp,
        chipRadius = if (isExpressive) 18.dp else 12.dp,
        sheetRadius = if (isExpressive) 30.dp else 24.dp,
    )

    val shapes = Shapes(
        small = RoundedCornerShape(designSpec.chipRadius),
        medium = RoundedCornerShape(designSpec.cardRadius),
        large = RoundedCornerShape(designSpec.buttonRadius),
        extraLarge = RoundedCornerShape(designSpec.sheetRadius),
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLightTheme
            controller.isAppearanceLightNavigationBars = isLightTheme
        }
    }

    CompositionLocalProvider(LocalKatroDesignSpec provides designSpec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (isExpressive) ExpressiveTypography else ClassicTypography,
            shapes = shapes,
            content = content,
        )
    }
}

fun Color.toHexRgb(): String {
    val rgb = toArgb() and 0xFFFFFF
    return "#%06X".format(rgb)
}
