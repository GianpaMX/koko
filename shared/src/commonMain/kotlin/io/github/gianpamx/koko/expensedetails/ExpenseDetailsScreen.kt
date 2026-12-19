package io.github.gianpamx.koko.expensedetails

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleExpenseHistory
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.HistoryEntry
import io.github.gianpamx.koko.designsystem.component.HistoryEntryRow
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.ReceiptDivider
import io.github.gianpamx.koko.designsystem.component.ReceiptHeader
import io.github.gianpamx.koko.designsystem.component.ReceiptLine
import io.github.gianpamx.koko.designsystem.component.ReceiptScaffold
import io.github.gianpamx.koko.designsystem.component.ReceiptSection
import io.github.gianpamx.koko.designsystem.component.ReceiptSharing
import io.github.gianpamx.koko.designsystem.component.ReceiptTotal
import io.github.gianpamx.koko.designsystem.component.ReceiptTotalDivider
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.component.formatWeekdayMonthDay
import io.github.gianpamx.koko.designsystem.component.rememberReceiptSharing
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.edit_expense_title
import koko.shared.generated.resources.expense_details_share
import koko.shared.generated.resources.expense_details_split_between
import koko.shared.generated.resources.expense_details_title
import koko.shared.generated.resources.expense_details_total
import koko.shared.generated.resources.expense_form_paid_by
import koko.shared.generated.resources.expense_form_split_between
import koko.shared.generated.resources.history_title
import koko.shared.generated.resources.ic_edit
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
  ExpenseDetailsScreen(state, onBack, onEditClick, rememberReceiptSharing())
}

@Composable
fun ExpenseDetailsScreen(
  state: ExpenseDetailsViewModel.State,
  onBack: () -> Unit = {},
  onEditClick: () -> Unit = {},
  sharing: ReceiptSharing? = null,
) {
  val details = state.details
  ReceiptScaffold(
    title = stringResource(Res.string.expense_details_title),
    shareLabel = stringResource(Res.string.expense_details_share),
    shareName = details?.name,
    isPending = details?.isPending == true,
    onBack = onBack,
    sharing = sharing,
    actions = {
      IconButton(onClick = onEditClick, enabled = details != null) {
        Icon(
          painter = painterResource(Res.drawable.ic_edit),
          contentDescription = stringResource(Res.string.edit_expense_title),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    below = { if (state.history.isNotEmpty()) ExpenseHistory(state.history) },
  ) { if (details != null) ExpenseReceipt(details) }
}

@Composable
private fun ExpenseHistory(history: List<HistoryEntry>) {
  Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
    Text(
      text = stringResource(Res.string.history_title),
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    history.forEach { HistoryEntryRow(it) }
  }
}

@Composable
private fun ExpenseReceipt(details: ExpenseDetailsViewModel.Details) {
  ReceiptHeader(title = details.name, subtitle = details.date.formatWeekdayMonthDay()) {
    IconTile(
      icon = painterResource(details.icon),
      size = 52.dp,
      iconSize = 28.dp,
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
  }
  ReceiptDivider()
  ReceiptSection(stringResource(Res.string.expense_form_paid_by)) {
    details.payers.forEach { ReceiptLine(it.name, it.amount, avatar = it.avatar) }
  }
  ReceiptDivider()
  ReceiptSection(
    title = stringResource(Res.string.expense_details_split_between),
    note = pluralStringResource(
      Res.plurals.expense_form_split_between,
      details.beneficiaryCount,
      details.beneficiaryCount,
    ),
  ) {
    details.beneficiaries.forEach { ReceiptLine(it.name, it.amount, avatar = it.avatar) }
  }
  ReceiptTotalDivider()
  ReceiptTotal(stringResource(Res.string.expense_details_total), details.total.format())
}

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

private fun previewState() = ExpenseDetailsViewModel.State(details = previewDetails(), history = SampleExpenseHistory)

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
