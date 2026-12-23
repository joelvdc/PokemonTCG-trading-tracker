package com.poketrader.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poketrader.container
import com.poketrader.data.ThemeMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val Red = Color(0xFFE3350D)
private val Yellow = Color(0xFFFFCB05)
private val Blue = Color(0xFF3B4CCA)

private val Light = lightColorScheme(
    primary = Red,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD2),
    onPrimaryContainer = Color(0xFF3D0600),
    secondary = Blue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDEE0FF),
    onSecondaryContainer = Color(0xFF00105C),
    tertiary = Color(0xFF7A5E00),
    tertiaryContainer = Yellow,
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFFFF8F0),
    surface = Color(0xFFFFF8F0),
    surfaceContainerLow = Color(0xFFFFF1E6),
    surfaceContainer = Color(0xFFFBEBDD),
    surfaceContainerHigh = Color(0xFFF5E4D5),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4A3),
    onPrimary = Color(0xFF611200),
    primaryContainer = Color(0xFF8A1E00),
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = Color(0xFFBAC3FF),
    secondaryContainer = Color(0xFF2B3AB3),
    onSecondaryContainer = Color(0xFFDEE0FF),
    tertiaryContainer = Color(0xFF5C4600),
    onTertiaryContainer = Color(0xFFFFE08A),
)

private val onDark @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Colours for the fairness verdict: a shade per theme, so each reads well (since 1.22). */
object VerdictColors {
    val fair: Color @Composable get() = if (onDark) Color(0xFF6FCF97) else Color(0xFF1D7340)
    val favorsYou: Color @Composable get() = if (onDark) Color(0xFF8AB8F0) else Color(0xFF1F5FA8)
    val favorsThem: Color @Composable get() = if (onDark) Color(0xFFFFB27A) else Color(0xFF9A4A00)
}

val HoloColor = Color(0xFF9C6ADE)

/** Price arrows and gains: a shade per theme, the same as MTG Trader's (since 1.22). */
object TrendColors {
    val up: Color @Composable get() = if (onDark) Color(0xFF6FCF97) else Color(0xFF1D7340)
    val down: Color @Composable get() = if (onDark) Color(0xFFFF8A80) else Color(0xFFB3261E)
}

@Composable
fun PokeTheme(content: @Composable () -> Unit) {
    val mode by LocalContext.current.container.settings.themeMode.collectAsStateWithLifecycle()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // Status and navigation bar icons readable on the chosen background.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { w ->
                WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    PokeColors(dark, content)
}

/** The app's light or dark colours, without reading the theme setting; also used by the screenshot tests. Since 1.14. */
@Composable
fun PokeColors(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
