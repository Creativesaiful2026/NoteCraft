package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = MintSage,
    onPrimary = OnMintSage,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = OnDeepEmeraldContainer,
    secondary = DarkSlate,
    onSecondary = OnDarkSlate,
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = OnDarkSlateContainer,
    tertiary = WarmGold,
    onTertiary = OnWarmGold,
    tertiaryContainer = DeepAmberContainer,
    onTertiaryContainer = OnDeepAmberContainer,
    background = ObsidianBackground,
    onBackground = OnObsidian,
    surface = CharcoalSurface,
    onSurface = OnObsidian,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = OnCharcoalSurfaceVariant,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceVariant,
    surfaceContainerHigh = ColorMixDarkHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = CrimsonContainer,
    onError = OnCrimsonContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldInk,
    onPrimary = OnEmeraldInk,
    primaryContainer = SoftSageContainer,
    onPrimaryContainer = OnSoftSageContainer,
    secondary = WarmSlate,
    onSecondary = OnWarmSlate,
    secondaryContainer = WarmSlateContainer,
    onSecondaryContainer = OnWarmSlateContainer,
    tertiary = AmberOchre,
    onTertiary = OnAmberOchre,
    tertiaryContainer = AmberWash,
    onTertiaryContainer = OnAmberWash,
    background = IvoryBackground,
    onBackground = OnIvory,
    surface = PaperSurface,
    onSurface = OnIvory,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = OnPaperSurfaceVariant,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = PaperSurfaceVariant,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
    error = CrimsonInk,
    onError = OnCrimsonInk,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
)

private val ColorMixDarkHigh
    get() = androidx.compose.ui.graphics.Color(0xFF2B332F)

val NoteCraftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun NoteCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NoteCraftTypography,
        shapes = NoteCraftShapes,
        content = content,
    )
}
