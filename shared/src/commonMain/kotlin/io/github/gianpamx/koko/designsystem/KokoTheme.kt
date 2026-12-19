package io.github.gianpamx.koko.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Koko brand colors
internal val KokoCharcoal = Color(0xFF252B35)
internal val KokoLavender = Color(0xFFA99BDB)
private val KokoCoral = Color(0xFFDFA58E)
internal val KokoWarmIvory = Color(0xFFF3F0EA)
private val KokoMutedStone = Color(0xFFD8D4CC)
private val KokoWhite = Color(0xFFFFFFFF)

// Light theme: warm, calm, high-contrast surfaces.
val KokoLightColorScheme = lightColorScheme(
  primary = KokoCharcoal,
  onPrimary = KokoWhite,
  primaryContainer = Color(0xFFE5E2DD),
  onPrimaryContainer = KokoCharcoal,

  secondary = KokoLavender,
  onSecondary = KokoCharcoal,
  secondaryContainer = Color(0xFFE8E2F5),
  onSecondaryContainer = KokoCharcoal,

  tertiary = KokoCoral,
  onTertiary = KokoCharcoal,
  tertiaryContainer = Color(0xFFF4E3DA),
  onTertiaryContainer = KokoCharcoal,

  background = KokoWarmIvory,
  onBackground = KokoCharcoal,

  surface = KokoWhite,
  onSurface = KokoCharcoal,
  surfaceVariant = Color(0xFFEAE6DF),
  onSurfaceVariant = Color(0xFF686B70),
  surfaceContainerLowest = KokoWhite,
  surfaceContainerLow = Color(0xFFF7F5F0),
  surfaceContainer = KokoWarmIvory,
  surfaceContainerHigh = Color(0xFFEDE9E2),
  surfaceContainerHighest = Color(0xFFE7E3DB),

  surfaceTint = KokoCharcoal,
  outline = KokoMutedStone,
  outlineVariant = Color(0xFFE6E1D9),

  error = Color(0xFFB3261E),
  onError = KokoWhite,
  errorContainer = Color(0xFFF9DEDC),
  onErrorContainer = Color(0xFF410E0B),

  scrim = Color(0x99000000)
)

// Dark theme: charcoal surfaces, softened text, lavender primary accent.
val KokoDarkColorScheme = darkColorScheme(
  primary = Color(0xFFC1B5EB),
  onPrimary = Color(0xFF282333),
  primaryContainer = Color(0xFF49415F),
  onPrimaryContainer = Color(0xFFEAE2FF),

  secondary = Color(0xFFD0C6F2),
  onSecondary = Color(0xFF302A40),
  secondaryContainer = Color(0xFF48415A),
  onSecondaryContainer = Color(0xFFE9E1FF),

  tertiary = Color(0xFFE8B69F),
  onTertiary = Color(0xFF3E2720),
  tertiaryContainer = Color(0xFF5B3D32),
  onTertiaryContainer = Color(0xFFFFDCCB),

  background = Color(0xFF191D24),
  onBackground = Color(0xFFF3F0EA),

  surface = Color(0xFF252B35),
  onSurface = Color(0xFFF3F0EA),
  surfaceVariant = Color(0xFF343B47),
  onSurfaceVariant = Color(0xFFC2BEC7),
  surfaceContainerLowest = Color(0xFF1E232B),
  surfaceContainerLow = Color(0xFF2A303B),
  surfaceContainer = Color(0xFF2F3641),
  surfaceContainerHigh = Color(0xFF39404C),
  surfaceContainerHighest = Color(0xFF444B58),

  surfaceTint = Color(0xFFC1B5EB),
  outline = Color(0xFF8A909B),
  outlineVariant = Color(0xFF515865),

  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),

  scrim = Color(0x99000000)
)

// Use bundled fonts by replacing these families with FontFamily(Font(R.font.manrope_*))
// and FontFamily(Font(R.font.inter_*)) once font files are added to res/font.
private val KokoTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 44.sp,
    letterSpacing = (-1.2).sp
  ),
  displayMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = (-0.8).sp
  ),
  displaySmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.4).sp
  ),
  headlineLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 30.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.6).sp
  ),
  headlineMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.3).sp
  ),
  headlineSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 28.sp
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 28.sp
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp
  ),
  titleSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp
  ),
  bodyMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp
  ),
  bodySmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp
  ),
  labelLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp
  ),
  labelMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
  ),
  labelSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp
  )
)

private val KokoShapes = Shapes()

/**
 * Koko Material 3 theme.
 *
 * Uses the system's dynamic colors where the platform has them (Android 12+). Everywhere else,
 * and when [dynamicColor] is false, it falls back to [KokoLightColorScheme] or
 * [KokoDarkColorScheme] for [darkTheme].
 *
 * @param darkTheme Picks the dark scheme. Uses system dark mode by default.
 * @param dynamicColor Set to false to force the Koko brand palette.
 */
@Composable
fun KokoTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit
) {
  val colorScheme =
    (if (dynamicColor) dynamicColorScheme(darkTheme) else null)
      ?: if (darkTheme) KokoDarkColorScheme else KokoLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = KokoTypography,
    shapes = KokoShapes,
    content = content
  )
}

/** The platform's dynamic color scheme, or null where the platform has none. */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?
