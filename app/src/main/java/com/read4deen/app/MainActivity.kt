package com.read4deen.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = when (AppSettings.theme) {
                AppTheme.System -> isSystemInDarkTheme()
                AppTheme.Light -> false
                AppTheme.Dark -> true
            }
            // Transparent bars, with icon colours that follow the in-app theme.
            val style = if (dark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
            SideEffect { enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style) }
            ReadApp(dark)
        }
    }
}

@Composable
fun ReadApp(dark: Boolean) {
    val colors = if (dark) DarkColors else LightColors
    val direction = if (AppSettings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.gold, onPrimary = colors.onGold,
            background = colors.bgTop, onBackground = colors.text,
            surface = colors.navBg, onSurface = colors.text,
            surfaceContainer = colors.navBg, surfaceContainerHigh = colors.navBg,
        )
    } else {
        lightColorScheme(
            primary = colors.gold, onPrimary = colors.onGold,
            background = colors.bgTop, onBackground = colors.text,
            surface = colors.navBg, onSurface = colors.text,
            surfaceContainer = colors.navBg, surfaceContainerHigh = colors.navBg,
        )
    }
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalLayoutDirection provides direction,
    ) {
        MaterialTheme(colorScheme = scheme) {
            AppNav()
        }
    }
}
