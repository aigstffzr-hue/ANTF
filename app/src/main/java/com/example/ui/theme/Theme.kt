package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AntfSemanticColors(
    val headerContainer: Color,
    val onHeaderContainer: Color,
    val headerSubtext: Color,
    val amberAccent: Color,
    val onAmberAccent: Color,
    val amberBadgeBg: Color,
    val amberBadgeText: Color,
    val emeraldBadgeBg: Color,
    val emeraldBadgeText: Color,
    val roseBadgeBg: Color,
    val roseBadgeText: Color,
    val indigoBadgeBg: Color,
    val indigoBadgeText: Color,
    val violetBadgeBg: Color,
    val violetBadgeText: Color,
    val cardBorder: Color,
    val ddcReadyCardBg: Color,
    val fslPendingCardBg: Color,
    val totalStockCardBg: Color,
    val historicalDdcCardBg: Color
)

private val LightSemanticColors = AntfSemanticColors(
    headerContainer = CommandSlate900,
    onHeaderContainer = Color.White,
    headerSubtext = CommandSlate400,
    amberAccent = AuthorityAmber500,
    onAmberAccent = CommandSlate950,
    amberBadgeBg = AuthorityAmber100,
    amberBadgeText = AuthorityAmber900,
    emeraldBadgeBg = ComplianceEmerald100,
    emeraldBadgeText = ComplianceEmerald900,
    roseBadgeBg = AlertRose100,
    roseBadgeText = AlertRose900,
    indigoBadgeBg = LitigationIndigo100,
    indigoBadgeText = LitigationIndigo900,
    violetBadgeBg = CustodyViolet100,
    violetBadgeText = CustodyViolet900,
    cardBorder = CommandSlate200,
    ddcReadyCardBg = ComplianceEmerald900,
    fslPendingCardBg = AuthorityAmber900,
    totalStockCardBg = CommandSlate900,
    historicalDdcCardBg = LitigationIndigo900
)

private val DarkSemanticColors = AntfSemanticColors(
    headerContainer = CommandSlate950,
    onHeaderContainer = Color.White,
    headerSubtext = CommandSlate400,
    amberAccent = AuthorityAmber500,
    onAmberAccent = CommandSlate950,
    amberBadgeBg = Color(0xFF451A03),
    amberBadgeText = Color(0xFFFCD34D),
    emeraldBadgeBg = Color(0xFF064E3B),
    emeraldBadgeText = Color(0xFF6EE7B7),
    roseBadgeBg = Color(0xFF4C0519),
    roseBadgeText = Color(0xFFFDA4AF),
    indigoBadgeBg = Color(0xFF1E1B4B),
    indigoBadgeText = Color(0xFFA5B4FC),
    violetBadgeBg = Color(0xFF2E1065),
    violetBadgeText = Color(0xFFC4B5FD),
    cardBorder = CommandSlate700,
    ddcReadyCardBg = Color(0xFF064E3B),
    fslPendingCardBg = Color(0xFF78350F),
    totalStockCardBg = Color(0xFF1E293B),
    historicalDdcCardBg = Color(0xFF312E81)
)

val LocalAntfColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = AuthorityAmber500,
    onPrimary = CommandSlate950,
    primaryContainer = Color(0xFF451A03),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = LitigationIndigo500,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1B4B),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = ComplianceEmerald500,
    onTertiary = CommandSlate950,
    background = CommandSlate950,
    onBackground = CommandSlate50,
    surface = CommandSlate900,
    onSurface = CommandSlate50,
    surfaceVariant = CommandSlate800,
    onSurfaceVariant = CommandSlate400,
    outline = CommandSlate700,
    outlineVariant = CommandSlate800,
    error = AlertRose600,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CommandSlate900,
    onPrimary = Color.White,
    primaryContainer = AuthorityAmber100,
    onPrimaryContainer = AuthorityAmber900,
    secondary = LitigationIndigo600,
    onSecondary = Color.White,
    secondaryContainer = LitigationIndigo100,
    onSecondaryContainer = LitigationIndigo900,
    tertiary = ComplianceEmerald600,
    onTertiary = Color.White,
    background = CommandSlate50,
    onBackground = CommandSlate900,
    surface = Color.White,
    onSurface = CommandSlate900,
    surfaceVariant = CommandSlate100,
    onSurfaceVariant = CommandSlate600,
    outline = CommandSlate200,
    outlineVariant = CommandSlate100,
    error = AlertRose600,
    onError = Color.White
)

val AntfShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AntfCommandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalAntfColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AntfShapes,
            content = content
        )
    }
}
