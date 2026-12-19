package io.github.gianpamx.koko.balancesreceipt

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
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
import io.github.gianpamx.koko.designsystem.component.rememberReceiptSharing
import io.github.gianpamx.koko.groupdetail.PreviewBalances
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.balances_all_settled
import koko.shared.generated.resources.balances_how_to_settle_up
import koko.shared.generated.resources.balances_paid_spent
import koko.shared.generated.resources.balances_pays
import koko.shared.generated.resources.balances_receipt_share
import koko.shared.generated.resources.balances_receipt_title
import koko.shared.generated.resources.balances_settled_button
import koko.shared.generated.resources.balances_settled_count
import koko.shared.generated.resources.balances_who_paid_what
import koko.shared.generated.resources.group_total_spent
import koko.shared.generated.resources.participants_count
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Where everyone in a group stands and the payments that even it out, as a receipt. */
@Composable
fun BalancesReceiptScreen(groupId: String, onBack: () -> Unit = {}) {
  val viewModel = koinViewModel<BalancesReceiptViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  BalancesReceiptScreen(state, onBack, rememberReceiptSharing())
}

@Composable
fun BalancesReceiptScreen(
  state: BalancesReceiptViewModel.State,
  onBack: () -> Unit = {},
  sharing: ReceiptSharing? = null,
) {
  val details = state.details
  ReceiptScaffold(
    title = stringResource(Res.string.balances_receipt_title),
    shareLabel = stringResource(Res.string.balances_receipt_share),
    shareName = details?.name,
    isPending = details?.isPending == true,
    onBack = onBack,
    sharing = sharing,
  ) {
    if (details != null) BalancesReceipt(details)
  }
}

@Composable
private fun BalancesReceipt(details: BalancesReceiptViewModel.Details) {
  ReceiptHeader(
    title = details.name,
    description = details.description,
    subtitle = pluralStringResource(Res.plurals.participants_count, details.participantCount, details.participantCount),
  ) {
    IconTile(icon = painterResource(details.icon), size = 52.dp, iconSize = 28.dp)
  }
  ReceiptDivider()
  ReceiptSection(stringResource(Res.string.balances_who_paid_what)) {
    details.balances.forEach {
      ReceiptLine(
        label = it.name,
        amount = it.net,
        detail = stringResource(Res.string.balances_paid_spent, it.paid.format(), it.spent.format()),
        avatar = it.avatar,
        isNet = true,
      )
    }
  }
  ReceiptDivider()
  ReceiptSection(
    title = stringResource(Res.string.balances_how_to_settle_up),
    note = if (details.settleUp.isEmpty()) {
      stringResource(Res.string.balances_all_settled)
    } else {
      stringResource(Res.string.balances_settled_count, details.settledCount, details.settleUp.size)
    },
  ) {
    details.settleUp.forEach {
      ReceiptLine(
        label = stringResource(Res.string.balances_pays, it.from.firstName, it.to.firstName),
        amount = it.amount,
        detail = if (it.isSettled) stringResource(Res.string.balances_settled_button) else null,
      )
    }
  }
  ReceiptTotalDivider()
  ReceiptTotal(stringResource(Res.string.group_total_spent), details.total.format())
}

private fun previewState() = BalancesReceiptViewModel.State(PreviewBalances.toDetails(CurrencyRepository()))

@Preview
@Composable
private fun BalancesReceiptScreenLightPreview() {
  KokoTheme(darkTheme = false) { BalancesReceiptScreen(previewState()) }
}

@Preview
@Composable
private fun BalancesReceiptScreenDarkPreview() {
  KokoTheme(darkTheme = true) { BalancesReceiptScreen(previewState()) }
}
