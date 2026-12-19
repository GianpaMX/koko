package io.github.gianpamx.koko.expensedetails

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoLogo
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import io.github.gianpamx.koko.designsystem.component.SyncPendingIcon
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.component.formatWeekdayMonthDay
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.sharing.ShareResult
import io.github.gianpamx.koko.sharing.rememberShareImage
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.edit_expense_title
import koko.shared.generated.resources.error_generic
import koko.shared.generated.resources.expense_details_image_copied
import koko.shared.generated.resources.expense_details_share
import koko.shared.generated.resources.expense_details_split_between
import koko.shared.generated.resources.expense_details_title
import koko.shared.generated.resources.expense_details_total
import koko.shared.generated.resources.expense_form_paid_by
import koko.shared.generated.resources.expense_form_split_between
import koko.shared.generated.resources.group_detail_back
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.ic_edit
import koko.shared.generated.resources.ic_share
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ExpenseDetailsScreen(
  groupId: String,
  expenseId: String,
  onBack: () -> Unit = {},
  onEditClick: () -> Unit = {},
) {
  val viewModel = koinViewModel<ExpenseDetailsViewModel>(key = expenseId) { parametersOf(groupId, expenseId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val graphicsLayer = rememberGraphicsLayer()
  val shareImage = rememberShareImage()
  var isSharing by remember { mutableStateOf(false) }
  val details = state.details
  val copiedMessage = stringResource(Res.string.expense_details_image_copied)
  val failedMessage = stringResource(Res.string.error_generic)
  val shareTicket: () -> Unit = {
    if (details != null && !isSharing) {
      isSharing = true
      scope.launch {
        try {
          when (shareImage(graphicsLayer.toImageBitmap(), shareFileName(details.name))) {
            ShareResult.Copied -> scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
            ShareResult.Shared -> Unit
          }
        } catch (error: CancellationException) {
          throw error
        } catch (error: Exception) {
          println("Could not share ticket image: ${error.message}")
          scope.launch { snackbarHostState.showSnackbar(failedMessage) }
        } finally {
          isSharing = false
        }
      }
    }
  }
  ExpenseDetailsScreen(
    state = state,
    onBack = onBack,
    onEditClick = onEditClick,
    onShareClick = shareTicket,
    isSharing = isSharing,
    ticketLayer = graphicsLayer,
    snackbarHostState = snackbarHostState,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailsScreen(
  state: ExpenseDetailsViewModel.State,
  onBack: () -> Unit = {},
  onEditClick: () -> Unit = {},
  onShareClick: () -> Unit = {},
  isSharing: Boolean = false,
  ticketLayer: GraphicsLayer? = null,
  snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = stringResource(Res.string.expense_details_title),
              modifier = Modifier.weight(1f, fill = false),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (state.details?.isPending == true) SyncPendingIcon()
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
          IconButton(onClick = onShareClick, enabled = state.details != null && !isSharing) {
            Icon(
              painter = painterResource(Res.drawable.ic_share),
              contentDescription = stringResource(Res.string.expense_details_share),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onEditClick, enabled = state.details != null) {
            Icon(
              painter = painterResource(Res.drawable.ic_edit),
              contentDescription = stringResource(Res.string.edit_expense_title),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val details = state.details ?: return@Scaffold
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .consumeWindowInsets(innerPadding)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TicketShareContent(details, Modifier.widthIn(max = TicketShareWidth))
    }
    if (ticketLayer != null) TicketRecorder(details, ticketLayer)
  }
}

private val TicketMaxWidth = 480.dp
private val TicketShareWidth = TicketMaxWidth + 32.dp

/** Shared tickets look the same from any device: its screen density and font size don't matter. */
private val TicketShareDensity = Density(density = 3f, fontScale = 1f)

/**
 * Records the ticket into [layer] for sharing, always in the light palette. It takes no space and
 * shows nothing on screen.
 */
@Composable
private fun TicketRecorder(details: ExpenseDetailsViewModel.Details, layer: GraphicsLayer) {
  CompositionLocalProvider(LocalDensity provides TicketShareDensity) {
    KokoTheme(darkTheme = false, dynamicColor = false) {
      TicketShareContent(
        details = details,
        modifier = Modifier
          .clearAndSetSemantics {}
          .layout { measurable, _ ->
            val ticket = measurable.measure(Constraints.fixedWidth(TicketShareWidth.roundToPx()))
            layout(0, 0) { ticket.place(0, 0) }
          }
          .drawWithContent { layer.record { this@drawWithContent.drawContent() } },
      )
    }
  }
}

@Composable
private fun TicketShareContent(details: ExpenseDetailsViewModel.Details, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    TicketCard(details, Modifier.fillMaxWidth())
    KokoLogo()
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
  return "koko-${slug.ifEmpty { "ticket" }}.png"
}

@Composable
private fun TicketCard(details: ExpenseDetailsViewModel.Details, modifier: Modifier = Modifier) {
  val shape = RoundedCornerShape(24.dp)
  Column(
    modifier = modifier
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconTile(
          icon = painterResource(details.icon),
          size = 52.dp,
          iconSize = 28.dp,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = details.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = details.date.formatWeekdayMonthDay(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(Res.string.expense_details_total),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = details.total.format(),
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    TicketPerforation()
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.expense_form_paid_by))
        details.payers.forEach { PersonLine(it) }
      }
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionTitle(stringResource(Res.string.expense_details_split_between), Modifier.weight(1f))
          Text(
            text = pluralStringResource(
              Res.plurals.expense_form_split_between,
              details.beneficiaryCount,
              details.beneficiaryCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        details.beneficiaries.forEach { PersonLine(it) }
      }
    }
  }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
}

@Composable
private fun PersonLine(item: ExpenseDetailsViewModel.LineItem) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ParticipantAvatar(
      initials = item.avatar.initials,
      containerColor = item.avatar.containerColor,
      contentColor = item.avatar.contentColor,
      size = 32.dp,
      borderWidth = 0.dp,
    )
    Text(
      text = item.name,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = item.amount.format(),
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium).tabular(),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

/** A dashed tear line across the ticket, with a semicircular notch cut into each edge. */
@Composable
private fun TicketPerforation() {
  val lineColor = MaterialTheme.colorScheme.outlineVariant
  val notchColor = MaterialTheme.colorScheme.surface
  Box(Modifier.fillMaxWidth().height(20.dp)) {
    Canvas(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 20.dp).height(1.dp)) {
      drawLine(
        color = lineColor,
        start = Offset(0f, size.height / 2f),
        end = Offset(size.width, size.height / 2f),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
      )
    }
    val notch = Modifier.size(20.dp).background(notchColor, CircleShape)
    Box(notch.align(Alignment.CenterStart).offset(x = (-10).dp))
    Box(notch.align(Alignment.CenterEnd).offset(x = 10.dp))
  }
}

private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

private fun previewDetails() = ExpenseDetails(
  group = Group(
    id = "oaxaca",
    name = "Oaxaca trip",
    description = "",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(
      Participant("ana", "Ana López", AvatarColor.Pink),
      Participant("luis", "Luis Méndez", AvatarColor.Blue),
      Participant("sofia", "Sofía Ruiz", AvatarColor.Green),
      Participant("diego", "Diego Paredes", AvatarColor.Orange),
    ),
    meParticipantId = "ana",
  ),
  expense = Expense(
    id = "tickets",
    groupId = "oaxaca",
    name = "Monte Albán tickets",
    icon = ExpenseIcon.Ticket,
    date = LocalDate(2024, 11, 9),
    payers = listOf(Payer("sofia", Money(38_000, "MXN"))),
    beneficiaryIds = listOf("ana", "luis", "sofia", "diego"),
  ),
).toDetails(CurrencyRepository())

private fun previewState() = ExpenseDetailsViewModel.State(details = previewDetails())

@Preview
@Composable
private fun ExpenseDetailsScreenLightPreview() {
  KokoTheme(darkTheme = false) { ExpenseDetailsScreen(previewState()) }
}

@Preview
@Composable
private fun ExpenseDetailsScreenDarkPreview() {
  KokoTheme(darkTheme = true) { ExpenseDetailsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun ExpenseDetailsScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { ExpenseDetailsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun ExpenseDetailsScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { ExpenseDetailsScreen(previewState()) }
}
