package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme = darkColorScheme(
    primary = SaffronFlame,
    onPrimary = OnSaffron,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = SaffronBright,
    secondary = EmeraldSignal,
    onSecondary = OnEmerald,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = InkPrimary,
    tertiary = SafeZoneCyan,
    onTertiary = ObsidianVoid,
    tertiaryContainer = SafeZoneCyanContainer,
    onTertiaryContainer = SafeZoneCyan,
    background = ObsidianBase,
    onBackground = InkPrimary,
    surface = BunkerSurface,
    onSurface = InkPrimary,
    surfaceVariant = BunkerElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = BunkerSurface,
    surfaceContainer = BunkerElevated,
    surfaceContainerHigh = SmokedSteel,
    outline = TacticalOutline,
    outlineVariant = SmokedSteel,
    error = CrimsonAlert,
    onError = InkPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

val TacticalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BattleRoyaleIndiaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = AppTypography,
        shapes = TacticalShapes,
        content = content
    )
}
