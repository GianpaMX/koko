package io.github.gianpamx.koko.balancedetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleExpenses
import io.github.gianpamx.koko.data.SampleGroups
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.ReceiptAvatar
import io.github.gianpamx.koko.designsystem.component.ReceiptDivider
import io.github.gianpamx.koko.designsystem.component.ReceiptHeader
import io.github.gianpamx.koko.designsystem.component.ReceiptLine
import io.github.gianpamx.koko.designsystem.component.ReceiptNote
import io.github.gianpamx.koko.designsystem.component.ReceiptScaffold
import io.github.gianpamx.koko.designsystem.component.ReceiptSection
import io.github.gianpamx.koko.designsystem.component.ReceiptSharing
import io.github.gianpamx.koko.designsystem.component.ReceiptTotal
import io.github.gianpamx.koko.designsystem.component.ReceiptTotalDivider
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.component.formatWeekdayMonthDay
import io.github.gianpamx.koko.designsystem.component.rememberReceiptSharing
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.usecase.balanceDetails
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.balance_details_empty
import koko.shared.generated.resources.balance_details_one_of
import koko.shared.generated.resources.balance_details_paid
import koko.shared.generated.resources.balance_details_paid_to
import koko.shared.generated.resources.balance_details_payments
import koko.shared.generated.resources.balance_details_received_from
import koko.shared.generated.resources.balance_details_share
import koko.shared.generated.resources.balance_details_share_receipt
import koko.shared.generated.resources.balance_details_their_share
import koko.shared.generated.resources.balance_details_title
import koko.shared.generated.resources.balance_details_total_paid
import koko.shared.generated.resources.balance_details_total_share
import koko.shared.generated.resources.balances_gets_back
import koko.shared.generated.resources.balances_net_positive
import koko.shared.generated.resources.balances_owes
import koko.shared.generated.resources.balances_settled
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Where someone's balance comes from, as a receipt. */
@Composable
fun BalanceDetailsScreen(
  groupId: String,
  participantId: String,
  onBack: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
) {
  val viewModel = koinViewModel<BalanceDetailsViewModel>(key = participantId) { parametersOf(groupId, participantId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  BalanceDetailsScreen(state, onBack, onExpenseClick, rememberReceiptSharing())
}

@Composable
fun BalanceDetailsScreen(
  state: BalanceDetailsViewModel.State,
  onBack: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
  sharing: ReceiptSharing? = null,
) {
  val details = state.details
  ReceiptScaffold(
    title = stringResource(Res.string.balance_details_title),
    shareLabel = stringResource(Res.string.balance_details_share_receipt),
    shareName = details?.name,
    isPending = details?.isPending == true,
    onBack = onBack,
    sharing = sharing,
  ) { interactive ->
    if (details != null) BalanceReceipt(details, onExpenseClick.takeIf { interactive })
  }
}

@Composable
private fun BalanceReceipt(
  details: BalanceDetailsViewModel.Details,
  /** Null in the shared image, where nothing can be clicked. */
  onExpenseClick: ((expenseId: String) -> Unit)?,
) {
  ReceiptHeader(title = details.name, subtitle = details.groupName) { ReceiptAvatar(details.avatar, size = 52.dp) }
  if (details.paid.isNotEmpty()) {
    ReceiptDivider()
    ReceiptSection(stringResource(Res.string.balance_details_paid)) {
      details.paid.forEach { line ->
        ReceiptLine(
          label = line.name,
          amount = line.amount,
          detail = line.date.formatWeekdayMonthDay(),
          onClick = onExpenseClick?.let { { it(line.expenseId) } },
        )
      }
      ReceiptLine(stringResource(Res.string.balance_details_total_paid), details.totalPaid, isSubtotal = true)
    }
  }
  if (details.shares.isNotEmpty()) {
    ReceiptDivider()
    ReceiptSection(stringResource(Res.string.balance_details_their_share)) {
      details.shares.forEach { line ->
        ReceiptLine(
          label = line.name,
          amount = line.amount,
          detail = stringResource(Res.string.balance_details_one_of, line.splitCount, line.date.formatWeekdayMonthDay()),
          onClick = onExpenseClick?.let { { it(line.expenseId) } },
        )
      }
      ReceiptLine(stringResource(Res.string.balance_details_total_share), details.totalShare, isSubtotal = true)
    }
  }
  if (details.payments.isNotEmpty()) {
    ReceiptDivider()
    ReceiptSection(stringResource(Res.string.balance_details_payments)) {
      details.payments.forEach { payment ->
        val label = if (payment.isSent) Res.string.balance_details_paid_to else Res.string.balance_details_received_from
        ReceiptLine(stringResource(label, payment.otherName), payment.amount)
      }
    }
  }
  if (details.paid.isEmpty() && details.shares.isEmpty() && details.payments.isEmpty()) {
    ReceiptDivider()
    ReceiptNote(stringResource(Res.string.balance_details_empty))
  }
  ReceiptTotalDivider()
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    ReceiptLine(stringResource(Res.string.balance_details_paid), details.totalPaid)
    ReceiptLine(
      stringResource(Res.string.balance_details_share),
      details.totalShare.copy(minorUnits = -details.totalShare.minorUnits),
    )
    if (details.payments.isNotEmpty()) {
      ReceiptLine(stringResource(Res.string.balance_details_payments), details.settled)
    }
    val net = details.net.minorUnits
    ReceiptTotal(
      label = stringResource(
        when {
          net > 0 -> Res.string.balances_gets_back
          net < 0 -> Res.string.balances_owes
          else -> Res.string.balances_settled
        },
      ),
      amount = details.net.format().let { if (net > 0) stringResource(Res.string.balances_net_positive, it) else it },
      color = if (net < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
  }
}

private fun previewState(): BalanceDetailsViewModel.State {
  val oaxaca = SampleGroups.first()
  val (ana, luis) = oaxaca.participants
  val details = oaxaca.balanceDetails(
    participantId = ana.id,
    expenses = SampleExpenses.filter { it.groupId == oaxaca.id },
    settlements = listOf(Settlement("preview", oaxaca.id, ana.id, luis.id, Money(50_000, oaxaca.currency))),
  )
  return BalanceDetailsViewModel.State(details?.toDetails(CurrencyRepository()))
}

@Preview
@Composable
private fun BalanceDetailsScreenLightPreview() {
  KokoTheme(darkTheme = false) { BalanceDetailsScreen(previewState()) }
}

@Preview
@Composable
private fun BalanceDetailsScreenDarkPreview() {
  KokoTheme(darkTheme = true) { BalanceDetailsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun BalanceDetailsScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { BalanceDetailsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun BalanceDetailsScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { BalanceDetailsScreen(previewState()) }
}
