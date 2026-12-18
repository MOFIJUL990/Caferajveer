package com.kanchanscafe.customer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CustomerColorScheme = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = PureWhite,
    primaryContainer = CharcoalCard,
    onPrimaryContainer = PureWhite,
    secondary = CoralOffer,
    onSecondary = PureWhite,
    secondaryContainer = CoralSoftTint,
    onSecondaryContainer = CoralOfferDark,
    tertiary = VegEmerald,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = ObsidianBlack,
    surface = PureWhite,
    onSurface = ObsidianBlack,
    surfaceVariant = SoftGraySurface,
    onSurfaceVariant = MutedSlate,
    outline = HairlineGray,
    error = NonVegCrimson,
    onError = PureWhite
)

private val CafeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun KanchansCafeCustomerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CustomerColorScheme,
        typography = CafeTypography,
        shapes = CafeShapes,
        content = content
    )
}
