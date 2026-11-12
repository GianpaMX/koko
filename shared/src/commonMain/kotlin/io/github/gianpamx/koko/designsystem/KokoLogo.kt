package io.github.gianpamx.koko.designsystem

import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter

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
