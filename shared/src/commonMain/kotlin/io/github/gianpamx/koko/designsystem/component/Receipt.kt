package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gianpamx.koko.designsystem.KokoLogo
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.sharing.ShareResult
import io.github.gianpamx.koko.sharing.rememberShareImage
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.balances_net_positive
import koko.shared.generated.resources.error_generic
import koko.shared.generated.resources.group_detail_back
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.ic_share
import koko.shared.generated.resources.receipt_image_copied
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val PaperMaxWidth = 400.dp
private val PageMargin = 16.dp
private val ToothHeight = 8.dp

/** Shared receipts look the same from any device: its screen density and font size don't matter. */
private val SharedDensity = Density(density = 3f, fontScale = 1f)

/** Many devices can't draw an image taller than 16384 px, so longer receipts are shared smaller. */
private const val SharedMaxHeight = 16_000f

/** Shares the receipt a [ReceiptScaffold] shows as an image, and says how it went in a snackbar. */
@Stable
class ReceiptSharing internal constructor(
  private val scope: CoroutineScope,
  internal val layer: GraphicsLayer,
  private val shareImage: suspend (image: ImageBitmap, fileName: String) -> ShareResult,
  private val copiedMessage: String,
  private val failedMessage: String,
  internal val snackbarHostState: SnackbarHostState,
) {
  internal var isSharing by mutableStateOf(false)
    private set

  internal fun share(name: String) {
    if (isSharing) return
    isSharing = true
    scope.launch {
      try {
        when (shareImage(layer.toImageBitmap(), shareFileName(name))) {
          ShareResult.Copied -> scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
          ShareResult.Shared -> Unit
        }
      } catch (error: CancellationException) {
        throw error
      } catch (error: Exception) {
        println("Could not share receipt image: ${error.message}")
        scope.launch { snackbarHostState.showSnackbar(failedMessage) }
      } finally {
        isSharing = false
      }
    }
  }
}

@Composable
fun rememberReceiptSharing(): ReceiptSharing {
  val scope = rememberCoroutineScope()
  val layer = rememberGraphicsLayer()
  val shareImage = rememberShareImage()
  val copied = stringResource(Res.string.receipt_image_copied)
  val failed = stringResource(Res.string.error_generic)
  val snackbarHostState = remember { SnackbarHostState() }
  return remember(scope, layer, shareImage, copied, failed) {
    ReceiptSharing(scope, layer, shareImage, copied, failed, snackbarHostState)
  }
}

/** `koko-<name>.png`, with the name reduced to lowercase letters and digits joined by dashes. */
internal fun shareFileName(name: String): String {
  val slug = name.lowercase()
    .map { if (it.isLetterOrDigit()) it else '-' }
    .joinToString("")
    .replace(Regex("-+"), "-")
    .trim('-')
    .take(40)
    .trim('-')
  return "koko-${slug.ifEmpty { "receipt" }}.png"
}

/**
 * A screen that is one receipt: a top bar with back, share and [actions], and the paper under it.
 *
 * @param shareName names the shared image; null while there's nothing to show yet.
 * @param sharing null in previews, where nothing can be shared.
 * @param below what goes under the paper, on screen only: it isn't part of the receipt or its image.
 * @param receipt what's printed on the paper, from the `Receipt…` composables below. It's drawn a
 *   second time for the shared image, with `interactive` false: nothing may be clickable there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScaffold(
  title: String,
  shareLabel: String,
  shareName: String?,
  isPending: Boolean,
  onBack: () -> Unit,
  sharing: ReceiptSharing?,
  actions: @Composable RowScope.() -> Unit = {},
  below: @Composable ColumnScope.() -> Unit = {},
  receipt: @Composable ColumnScope.(interactive: Boolean) -> Unit,
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    snackbarHost = { if (sharing != null) SnackbarHost(sharing.snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (isPending) SyncPendingIcon()
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              painter = painterResource(Res.drawable.ic_arrow_back),
              contentDescription = stringResource(Res.string.group_detail_back),
            )
          }
        },
        actions = {
          IconButton(
            onClick = { if (shareName != null) sharing?.share(shareName) },
            enabled = shareName != null && sharing?.isSharing != true,
          ) {
            Icon(
              painter = painterResource(Res.drawable.ic_share),
              contentDescription = shareLabel,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          actions()
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    if (shareName == null) return@Scaffold
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .consumeWindowInsets(innerPadding)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      ReceiptPage(Modifier.widthIn(max = PaperMaxWidth + PageMargin * 2)) { receipt(true) }
      Column(Modifier.widthIn(max = PaperMaxWidth + PageMargin * 2), content = below)
    }
    if (sharing != null) ReceiptRecorder(sharing.layer) { receipt(false) }
  }
}

/**
 * Records the receipt into [layer] for sharing, always in the light palette. It takes no space and
 * shows nothing on screen.
 */
@Composable
private fun ReceiptRecorder(layer: GraphicsLayer, receipt: @Composable ColumnScope.() -> Unit) {
  CompositionLocalProvider(LocalDensity provides SharedDensity) {
    KokoTheme(darkTheme = false, dynamicColor = false) {
      ReceiptPage(
        modifier = Modifier
          .clearAndSetSemantics {}
          .layout { measurable, _ ->
            val width = (PaperMaxWidth + PageMargin * 2).roundToPx()
            val page = measurable.measure(Constraints.fixedWidth(width))
            layout(0, 0) { page.place(0, 0) }
          }
          .drawWithContent {
            val fit = minOf(1f, SharedMaxHeight / size.height)
            layer.record(size = IntSize((size.width * fit).roundToInt(), (size.height * fit).roundToInt())) {
              scale(fit, pivot = Offset.Zero) { this@drawWithContent.drawContent() }
            }
          },
        receipt = receipt,
      )
    }
  }
}

/** The paper, with the Koko logo at its foot, on the page it lies on. */
@Composable
private fun ReceiptPage(modifier: Modifier = Modifier, receipt: @Composable ColumnScope.() -> Unit) {
  Column(
    modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
      .padding(PageMargin),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(TornPaperShape)
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TornPaperShape)
        .padding(horizontal = 20.dp, vertical = 20.dp + ToothHeight),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      receipt()
      KokoLogo(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
    }
  }
}

/** Straight sides, and a zigzag along the top and bottom where the paper was torn off the roll. */
private object TornPaperShape : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
    val tooth = with(density) { ToothHeight.toPx() }
    val count = (size.width / (tooth * 2)).roundToInt().coerceAtLeast(1)
    val half = size.width / count / 2
    val path = Path().apply {
      moveTo(0f, tooth)
      for (i in 0 until count) {
        lineTo(half * (2 * i + 1), 0f)
        lineTo(half * (2 * i + 2), tooth)
      }
      lineTo(size.width, size.height - tooth)
      for (i in count - 1 downTo 0) {
        lineTo(half * (2 * i + 1), size.height)
        lineTo(half * (2 * i), size.height - tooth)
      }
      close()
    }
    return Outline.Generic(path)
  }
}

/** [picture], then what the receipt is for, centered; [description] goes between [title] and [subtitle]. */
@Composable
fun ReceiptHeader(title: String, subtitle: String, description: String? = null, picture: @Composable () -> Unit) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    picture()
    Text(
      text = title,
      modifier = Modifier.padding(top = 8.dp).semantics { heading() },
      style = MaterialTheme.typography.titleLarge.printed(FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    listOfNotNull(description, subtitle).forEach {
      Text(
        text = it,
        style = MaterialTheme.typography.bodySmall.printed(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

/** A dashed line between two parts of the receipt. */
@Composable
fun ReceiptDivider() {
  val color = MaterialTheme.colorScheme.onSurfaceVariant
  Canvas(Modifier.fillMaxWidth().height(1.dp)) {
    drawLine(
      color = color,
      start = Offset(0f, size.height / 2),
      end = Offset(size.width, size.height / 2),
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
    )
  }
}

/** The double line above the receipt's total. */
@Composable
fun ReceiptTotalDivider() {
  val color = MaterialTheme.colorScheme.onSurfaceVariant
  Canvas(Modifier.fillMaxWidth().height(4.dp)) {
    val line = Size(size.width, 1.dp.toPx())
    drawRect(color, size = line)
    drawRect(color, topLeft = Offset(0f, size.height - line.height), size = line)
  }
}

/** A titled part of the receipt; [note] goes under the title. */
@Composable
fun ReceiptSection(title: String, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title.uppercase(),
      modifier = Modifier.semantics { heading() },
      style = MaterialTheme.typography.titleSmall.printed(FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (note != null) ReceiptNote(note)
    content()
  }
}

/** A remark in small print. */
@Composable
fun ReceiptNote(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall.printed(),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

/**
 * A printed line: what it is, and its amount at the right edge. The label wraps; the amount never
 * does.
 *
 * @param detail smaller text under the label.
 * @param isNet the amount is a balance: "+" when it's money to get back, red when it's owed.
 * @param onClick makes the line a button.
 */
@Composable
fun ReceiptLine(
  label: String,
  amount: MoneyAmount,
  detail: String? = null,
  avatar: Avatar? = null,
  isSubtotal: Boolean = false,
  isNet: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  val weight = if (isSubtotal) FontWeight.Bold else FontWeight.Normal
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick).padding(vertical = 6.dp) else Modifier),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = if (detail == null) Alignment.CenterVertically else Alignment.Top,
  ) {
    if (avatar != null) ReceiptAvatar(avatar, size = 28.dp)
    Column(Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.printed(weight),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (detail != null) {
        ReceiptNote(detail)
      }
    }
    Text(
      text = amount.format().let {
        if (isNet && amount.minorUnits > 0) stringResource(Res.string.balances_net_positive, it) else it
      },
      style = MaterialTheme.typography.bodyMedium.printed(weight),
      color = if (isNet && amount.minorUnits < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      softWrap = false,
    )
  }
}

/** What it all comes to, in large print. */
@Composable
fun ReceiptTotal(label: String, amount: String, color: Color = MaterialTheme.colorScheme.onSurface) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
      text = label.uppercase(),
      modifier = Modifier.weight(1f).alignByBaseline(),
      style = MaterialTheme.typography.titleMedium.printed(FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = amount,
      modifier = Modifier.alignByBaseline(),
      style = MaterialTheme.typography.titleLarge.printed(FontWeight.Bold),
      color = color,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
fun ReceiptAvatar(avatar: Avatar, size: Dp) {
  ParticipantAvatar(
    initials = avatar.initials,
    containerColor = avatar.containerColor,
    contentColor = avatar.contentColor,
    size = size,
    borderWidth = 0.dp,
  )
}

/** As a receipt printer would set it: every character as wide as the next. */
private fun TextStyle.printed(weight: FontWeight = FontWeight.Normal) =
  copy(fontFamily = FontFamily.Monospace, fontWeight = weight, letterSpacing = 0.sp)

@Composable
private fun ReceiptPreviewContent() {
  Surface {
    ReceiptPage {
      ReceiptHeader("Taxi", "Fri, Nov 8, 2024") {
        ReceiptAvatar(Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), size = 52.dp)
      }
      ReceiptDivider()
      ReceiptSection("Paid by") {
        ReceiptLine("Ana López", MoneyAmount(140_000, "MXN", null))
        ReceiptLine("Someone with quite a long name", MoneyAmount(100_000, "MXN", null), detail = "Cash")
      }
      ReceiptTotalDivider()
      ReceiptTotal("Total", MoneyAmount(240_000, "MXN", null).format())
    }
  }
}

@Preview
@Composable
private fun ReceiptLightPreview() {
  KokoTheme(darkTheme = false) { ReceiptPreviewContent() }
}

@Preview
@Composable
private fun ReceiptDarkPreview() {
  KokoTheme(darkTheme = true) { ReceiptPreviewContent() }
}
