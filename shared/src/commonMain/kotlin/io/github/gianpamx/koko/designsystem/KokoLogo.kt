package io.github.gianpamx.koko.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.inter_medium
import koko.shared.generated.resources.koko_lockup
import koko.shared.generated.resources.koko_logo
import koko.shared.generated.resources.koko_tagline
import koko.shared.generated.resources.manrope_bold
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource

// Geometry of logo/koko-symbol.svg, cropped to the circles: two r=44 circles whose
// centers are 56 apart, giving a 144x88 mark.
private const val SymbolWidth = 144f
private const val SymbolHeight = 88f
private const val CircleRadius = 44f
private const val CenterOffset = 28f

private fun DrawScope.drawKokoSymbol(left: Color, right: Color, center: Offset, width: Float) {
  val scale = width / SymbolWidth
  drawCircle(left, CircleRadius * scale, center.copy(x = center.x - CenterOffset * scale))
  drawCircle(right, CircleRadius * scale, center.copy(x = center.x + CenterOffset * scale))
}

/** The Koko symbol: two overlapping circles, the right one on top. */
class KokoSymbolPainter(
  private val left: Color = KokoCharcoal,
  private val right: Color = KokoLavender,
) : Painter() {
  override val intrinsicSize = Size(SymbolWidth, SymbolHeight)

  override fun DrawScope.onDraw() {
    // Fit inside the bounds while keeping the 144:88 aspect ratio.
    val width = minOf(size.width, size.height * SymbolWidth / SymbolHeight)
    drawKokoSymbol(left, right, this.center, width)
  }
}

/** The app icon (symbol on a warm ivory plate), for surfaces that take a [Painter] such as desktop windows. */
object KokoAppIconPainter : Painter() {
  override val intrinsicSize = Size(512f, 512f)

  override fun DrawScope.onDraw() {
    val side = size.minDimension
    drawRoundRect(
      color = KokoWarmIvory,
      topLeft = Offset((size.width - side) / 2, (size.height - side) / 2),
      size = Size(side, side),
      cornerRadius = CornerRadius(side * 0.22f),
    )
    drawKokoSymbol(KokoCharcoal, KokoLavender, this.center, side * 0.62f)
  }
}

/**
 * The Koko symbol tinted for the current theme: the left circle follows
 * `onBackground` (charcoal on light, warm ivory on dark, matching
 * koko-symbol.svg / koko-symbol-light.svg); the right circle is always lavender.
 */
@Composable
fun KokoSymbol(modifier: Modifier = Modifier, contentDescription: String? = "Koko") {
  val left = MaterialTheme.colorScheme.onBackground
  Image(
    painter = remember(left) { KokoSymbolPainter(left = left) },
    contentDescription = contentDescription,
    modifier = modifier,
  )
}

/** The lowercase "koko" wordmark in Manrope Bold, as in logo/koko-wordmark.svg. Decorative. */
@Composable
fun KokoWordmark(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onBackground,
  fontSize: TextUnit = 26.sp,
) {
  Text(
    text = "koko",
    modifier = modifier.clearAndSetSemantics {},
    color = color,
    style = TextStyle(
      fontFamily = FontFamily(Font(Res.font.manrope_bold, FontWeight.Bold)),
      fontWeight = FontWeight.Bold,
      fontSize = fontSize,
      letterSpacing = (-0.055).em,
      lineHeight = 1.em,
    ),
  )
}

/** The symbol and the wordmark side by side, for the group list's top bar. Read out as "Koko". */
@Composable
fun KokoLogo(modifier: Modifier = Modifier) {
  val description = stringResource(Res.string.koko_logo)
  Row(
    modifier = modifier.clearAndSetSemantics { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    KokoSymbol(Modifier.size(width = 40.dp, height = 24.dp), contentDescription = null)
    KokoWordmark()
  }
}

/** How big [KokoLockup] is drawn: Welcome sizes it to the window (design/Welcome*.dc.html). */
data class LockupSize(
  val symbolWidth: Dp,
  val symbolHeight: Dp,
  val wordmarkSize: TextUnit,
  val wordmarkGap: Dp,
  val taglineSize: TextUnit,
  val taglineLineHeight: TextUnit,
  val taglineGap: Dp,
) {
  companion object {
    val Phone = LockupSize(116.dp, 70.dp, 60.sp, 14.dp, 17.sp, 24.sp, 8.dp)
    val Landscape = LockupSize(76.dp, 46.dp, 44.sp, 8.dp, 15.sp, 20.sp, 4.dp)
    val Tablet = LockupSize(150.dp, 91.dp, 80.sp, 18.dp, 20.sp, 28.sp, 10.dp)
    val Wide = LockupSize(160.dp, 97.dp, 88.sp, 20.dp, 22.sp, 30.sp, 10.dp)
  }
}

/**
 * The full lockup: symbol, wordmark and the "Share the good stuff." tagline (Inter Medium), stacked,
 * as in logo/koko-lockup.svg. For Welcome. Read out as one image.
 */
@Composable
fun KokoLockup(modifier: Modifier = Modifier, size: LockupSize = LockupSize.Phone) {
  val description = stringResource(Res.string.koko_lockup)
  val ink = MaterialTheme.colorScheme.onBackground
  Column(
    modifier = modifier.clearAndSetSemantics { contentDescription = description },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    KokoSymbol(Modifier.size(width = size.symbolWidth, height = size.symbolHeight), contentDescription = null)
    KokoWordmark(Modifier.padding(top = size.wordmarkGap), color = ink, fontSize = size.wordmarkSize)
    Text(
      text = stringResource(Res.string.koko_tagline),
      modifier = Modifier.padding(top = size.taglineGap),
      color = ink,
      style = TextStyle(
        fontFamily = FontFamily(Font(Res.font.inter_medium, FontWeight.Medium)),
        fontWeight = FontWeight.Medium,
        fontSize = size.taglineSize,
        lineHeight = size.taglineLineHeight,
      ),
    )
  }
}

@Preview
@Composable
private fun KokoLogoLightPreview() {
  KokoTheme(darkTheme = false) { Surface(color = MaterialTheme.colorScheme.surface) { KokoLogo() } }
}

@Preview
@Composable
private fun KokoLogoDarkPreview() {
  KokoTheme(darkTheme = true) { Surface(color = MaterialTheme.colorScheme.surface) { KokoLogo() } }
}

@Preview
@Composable
private fun KokoLockupLightPreview() {
  KokoTheme(darkTheme = false) { Surface(color = MaterialTheme.colorScheme.surface) { KokoLockup() } }
}

@Preview
@Composable
private fun KokoLockupDarkPreview() {
  KokoTheme(darkTheme = true) { Surface(color = MaterialTheme.colorScheme.surface) { KokoLockup() } }
}
