package com.shrishtiias.studentmanager.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

data class AppSemanticColors(
    val isDark: Boolean,
    val successText: Color,
    val successContainer: Color,
    val warningText: Color,
    val warningContainer: Color,
    val dangerText: Color,
    val dangerContainer: Color,
    val infoText: Color,
    val infoContainer: Color
)

@Composable
fun appSemanticColors(): AppSemanticColors {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        AppSemanticColors(
            isDark = true,
            successText = Color(0xFF6EE7B7),
            successContainer = Color(0xFF064E3B),
            warningText = Color(0xFFFCD34D),
            warningContainer = Color(0xFF451A03),
            dangerText = Color(0xFFFCA5A5),
            dangerContainer = Color(0xFF7F1D1D),
            infoText = Color(0xFFC7D2FE),
            infoContainer = Color(0xFF312E81)
        )
    } else {
        AppSemanticColors(
            isDark = false,
            successText = Color(0xFF15803D),
            successContainer = Color(0xFFDCFCE7),
            warningText = Color(0xFFB45309),
            warningContainer = Color(0xFFFEF3C7),
            dangerText = Color(0xFFB91C1C),
            dangerContainer = Color(0xFFFEE2E2),
            infoText = Color(0xFF3730A3),
            infoContainer = Color(0xFFE0E7FF)
        )
    }
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkErrorRed,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = LightOnErrorContainer
)

@Composable
fun StudentManagementTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun DialogStatusBarThemeEffect(isDarkMode: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    val surfaceColor = MaterialTheme.colorScheme.surface.toArgb()
    val isLight = !isDarkMode

    SideEffect {
        var parent: android.view.ViewParent? = view.parent
        var dialogWindow: android.view.Window? = null
        while (parent != null) {
            if (parent is androidx.compose.ui.window.DialogWindowProvider) {
                dialogWindow = parent.window
                break
            }
            parent = parent.parent
        }

        if (dialogWindow == null) {
            var ctx: android.content.Context? = view.context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is android.app.Dialog) {
                    dialogWindow = ctx.window
                    break
                }
                ctx = ctx.baseContext
            }
        }

        dialogWindow?.let { win ->
            win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            win.statusBarColor = surfaceColor
            win.navigationBarColor = surfaceColor
            androidx.core.view.WindowCompat.getInsetsController(win, win.decorView).apply {
                isAppearanceLightStatusBars = isLight
                isAppearanceLightNavigationBars = isLight
            }
        }
    }
}
