package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Soft light theme only, per A to AI platform specification
private val AtoAiLightColorScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = PureWhite,
    primaryContainer = SoftPurpleContainer,
    onPrimaryContainer = DeepSlate,
    secondary = SoftBlue,
    onSecondary = PureWhite,
    secondaryContainer = SoftBlueContainer,
    onSecondaryContainer = DeepSlate,
    tertiary = MintSuccess,
    onTertiary = PureWhite,
    tertiaryContainer = MintSuccessContainer,
    onTertiaryContainer = DeepSlate,
    background = WhisperLavender,
    onBackground = DeepSlate,
    surface = PureWhite,
    onSurface = DeepSlate,
    surfaceVariant = PastelLavender,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLow = SoftCardSurface,
    surfaceContainer = PastelLavender,
    outline = OutlineLavender,
    outlineVariant = OutlineLavender,
    error = RoseError,
    onError = PureWhite,
    errorContainer = RoseErrorContainer,
    onErrorContainer = RoseError
)

private val AtoAiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtoAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AtoAiLightColorScheme,
        typography = AtoAiTypography,
        shapes = AtoAiShapes,
        content = content
    )
}
