package com.hisabkhata.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hisabkhata.app.R
import com.hisabkhata.app.data.ThemeMode

// Spec palette
val Emerald = Color(0xFF146C50)
val Mint = Color(0xFFE5F4ED)
val AppBackground = Color(0xFFF6F3FB)
val PrimaryText = Color(0xFF16233F) // deep navy
val SecondaryText = Color(0xFF6B7590)
val IncomeColor = Color(0xFF16865D)
val ExpenseColor = Color(0xFFD95757)
val ReceivableColor = Color(0xFF2877C7)
val PayableColor = Color(0xFFD68A28)
val BorderColor = Color(0xFFE7E3F2)

// Design tokens (8dp spacing system; 4dp only for tight icon/label gaps)
object Dimens {
    val screenMargin = 20
    val cardPadding = 20
    val cardRadius = 24
    val inputRadius = 16
    val buttonRadius = 16
    val sectionSpacing = 24
    val itemSpacing = 16
    val tightSpacing = 8
    val minTouchTarget = 48
}

// Soft pastel gradient stops (light) / deep navy stops (dark)
val GradientLight = listOf(Color(0xFFFDF0EC), Color(0xFFF1EBFB), Color(0xFFE6F4EE))
val GradientDark = listOf(Color(0xFF0D1526), Color(0xFF131E38), Color(0xFF0E2A24))
val HeroGradient = listOf(Color(0xFF146C50), Color(0xFF17806B), Color(0xFF2877C7))
val VioletAccent = Color(0xFF7A5EA8)

val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
)

private fun typography(): Typography {
    val base = Typography()
    fun style(s: TextStyle, size: Int, weight: FontWeight, lineHeight: Int) = s.copy(
        fontFamily = HindSiliguri, fontSize = size.sp,
        fontWeight = weight, lineHeight = lineHeight.sp
    )
    return Typography(
        displayLarge = style(base.displayLarge, 36, FontWeight.Bold, 44),
        displayMedium = style(base.displayMedium, 32, FontWeight.Bold, 40),
        headlineLarge = style(base.headlineLarge, 28, FontWeight.Bold, 36),
        headlineMedium = style(base.headlineMedium, 24, FontWeight.SemiBold, 32),
        headlineSmall = style(base.headlineSmall, 22, FontWeight.SemiBold, 30),
        titleLarge = style(base.titleLarge, 20, FontWeight.SemiBold, 28),
        titleMedium = style(base.titleMedium, 17, FontWeight.SemiBold, 24),
        titleSmall = style(base.titleSmall, 15, FontWeight.Medium, 22),
        bodyLarge = style(base.bodyLarge, 16, FontWeight.Normal, 24),
        bodyMedium = style(base.bodyMedium, 14, FontWeight.Normal, 21),
        bodySmall = style(base.bodySmall, 12, FontWeight.Normal, 18),
        labelLarge = style(base.labelLarge, 15, FontWeight.SemiBold, 20),
        labelMedium = style(base.labelMedium, 13, FontWeight.Medium, 18),
        labelSmall = style(base.labelSmall, 11, FontWeight.Medium, 16)
    )
}

private val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Color(0xFF0B3D2C),
    secondary = Color(0xFF3E6B5A),
    onSecondary = Color.White,
    secondaryContainer = Mint,
    onSecondaryContainer = Color(0xFF173B2E),
    tertiary = ReceivableColor,
    onTertiary = Color.White,
    background = AppBackground,
    onBackground = PrimaryText,
    surface = Color.White,
    onSurface = PrimaryText,
    surfaceVariant = Mint,
    onSurfaceVariant = SecondaryText,
    outline = BorderColor,
    outlineVariant = BorderColor,
    error = ExpenseColor,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4CC39A),
    onPrimary = Color(0xFF06301F),
    primaryContainer = Color(0xFF114C37),
    onPrimaryContainer = Color(0xFFC9F2E1),
    secondary = Color(0xFF9AC9B5),
    onSecondary = Color(0xFF0E2E21),
    secondaryContainer = Color(0xFF1E3A2F),
    onSecondaryContainer = Color(0xFFD3EDE1),
    tertiary = Color(0xFF7FB6E8),
    onTertiary = Color(0xFF0A2E4D),
    background = Color(0xFF0D1526),
    onBackground = Color(0xFFE8ECF7),
    surface = Color(0xFF182238),
    onSurface = Color(0xFFE8ECF7),
    surfaceVariant = Color(0xFF222E4A),
    onSurfaceVariant = Color(0xFFA9B4CC),
    outline = Color(0xFF2C3A5C),
    outlineVariant = Color(0xFF2C3A5C),
    error = Color(0xFFF08A8A),
    onError = Color(0xFF4A0E0E)
)

@Composable
fun HisabKhataTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = typography(),
        content = content
    )
}
