package io.github.gianpamx.koko.groupreceipt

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
import io.github.gianpamx.koko.designsystem.component.IconTile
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
import io.github.gianpamx.koko.designsystem.component.formatWeekdayDate
import io.github.gianpamx.koko.designsystem.component.rememberReceiptSharing
import io.github.gianpamx.koko.domain.usecase.receipt
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.expense_details_total
import koko.shared.generated.resources.group_detail_no_expenses
import koko.shared.generated.resources.group_detail_tab_expenses
import koko.shared.generated.resources.group_receipt_expense
import koko.shared.generated.resources.group_receipt_for_all
import koko.shared.generated.resources.group_receipt_share
import koko.shared.generated.resources.group_receipt_title
import koko.shared.generated.resources.list_separator
import koko.shared.generated.resources.participants_count
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Everything a group has spent, as a receipt. */
@Composable
fun GroupReceiptScreen(
  groupId: String,
  onBack: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
) {
  val viewModel = koinViewModel<GroupReceiptViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  GroupReceiptScreen(state, onBack, onExpenseClick, rememberReceiptSharing())
}

@Composable
fun GroupReceiptScreen(
  state: GroupReceiptViewModel.State,
  onBack: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
  sharing: ReceiptSharing? = null,
) {
  val details = state.details
  ReceiptScaffold(
    title = stringResource(Res.string.group_receipt_title),
    shareLabel = stringResource(Res.string.group_receipt_share),
    shareName = details?.name,
    isPending = details?.isPending == true,
    onBack = onBack,
    sharing = sharing,
  ) { interactive ->
    if (details != null) GroupReceipt(details, onExpenseClick.takeIf { interactive })
  }
}

@Composable
private fun GroupReceipt(
  details: GroupReceiptViewModel.Details,
  /** Null in the shared image, where nothing can be clicked. */
  onExpenseClick: ((expenseId: String) -> Unit)?,
) {
  ReceiptHeader(
    title = details.name,
    description = details.description,
    subtitle = pluralStringResource(Res.plurals.participants_count, details.participantCount, details.participantCount),
  ) {
    IconTile(icon = painterResource(details.icon), size = 52.dp, iconSize = 28.dp)
  }
  ReceiptDivider()
  if (details.expenses.isEmpty()) {
    ReceiptNote(stringResource(Res.string.group_detail_no_expenses))
  } else {
    val separator = stringResource(Res.string.list_separator)
    val forAll = stringResource(Res.string.group_receipt_for_all)
    ReceiptSection(stringResource(Res.string.group_detail_tab_expenses)) {
      details.expenses.forEach { line ->
        ReceiptLine(
          label = line.name,
          amount = line.amount,
          detail = stringResource(
            Res.string.group_receipt_expense,
            line.date.formatWeekdayDate(),
            line.payers.joinToString(separator),
            if (line.isForEveryone) forAll else line.beneficiaries.joinToString(separator),
          ),
          onClick = onExpenseClick?.let { { it(line.expenseId) } },
        )
      }
    }
  }
  ReceiptTotalDivider()
  ReceiptTotal(stringResource(Res.string.expense_details_total), details.total.format())
}

internal fun previewState(): GroupReceiptViewModel.State {
  val oaxaca = SampleGroups.first()
  val receipt = oaxaca.receipt(SampleExpenses.filter { it.groupId == oaxaca.id })
  return GroupReceiptViewModel.State(receipt.toDetails(CurrencyRepository()))
}

@Preview
@Composable
private fun GroupReceiptScreenLightPreview() {
  KokoTheme(darkTheme = false) { GroupReceiptScreen(previewState()) }
}

@Preview
@Composable
private fun GroupReceiptScreenDarkPreview() {
  KokoTheme(darkTheme = true) { GroupReceiptScreen(previewState()) }
}
