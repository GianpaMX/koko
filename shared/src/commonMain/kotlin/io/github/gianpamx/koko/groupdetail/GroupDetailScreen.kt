package io.github.gianpamx.koko.groupdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleExpenses
import io.github.gianpamx.koko.data.SampleGroupSummaries
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.AvatarStack
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.ParticipantChip
import io.github.gianpamx.koko.designsystem.component.SyncPendingIcon
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.component.formatWeekdayDate
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.Tab
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.sharing.ShareResult
import io.github.gianpamx.koko.sharing.rememberShareText
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.balances_receipt
import koko.shared.generated.resources.expense_legend
import koko.shared.generated.resources.expense_legend_everyone
import koko.shared.generated.resources.group_detail_add_expense
import koko.shared.generated.resources.group_detail_no_expenses
import koko.shared.generated.resources.group_detail_no_expenses_body
import koko.shared.generated.resources.history_open
import koko.shared.generated.resources.ic_arrow_forward
import koko.shared.generated.resources.ic_history
import koko.shared.generated.resources.list_last_two
import koko.shared.generated.resources.list_separator
import koko.shared.generated.resources.ic_share
import koko.shared.generated.resources.ic_more_vert
import koko.shared.generated.resources.group_detail_more
import koko.shared.generated.resources.group_receipt_title
import koko.shared.generated.resources.group_detail_back
import koko.shared.generated.resources.group_detail_currency
import koko.shared.generated.resources.group_detail_edit
import koko.shared.generated.resources.group_detail_link_copied
import koko.shared.generated.resources.group_detail_share
import koko.shared.generated.resources.group_detail_share_text
import koko.shared.generated.resources.group_detail_tab_balances
import koko.shared.generated.resources.group_detail_tab_expenses
import koko.shared.generated.resources.group_detail_who_are_you
import koko.shared.generated.resources.group_detail_who_are_you_body
import koko.shared.generated.resources.group_detail_who_are_you_confirm
import koko.shared.generated.resources.group_detail_who_are_you_name
import koko.shared.generated.resources.group_detail_who_are_you_new
import koko.shared.generated.resources.group_detail_who_are_you_not_now
import koko.shared.generated.resources.group_total_spent
import koko.shared.generated.resources.ic_account_balance_wallet
import koko.shared.generated.resources.ic_add
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.ic_edit
import koko.shared.generated.resources.ic_payments
import koko.shared.generated.resources.ic_check
import koko.shared.generated.resources.ic_person_add
import koko.shared.generated.resources.ic_person_pin
import koko.shared.generated.resources.ic_receipt_long
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.coroutines.launch

@Composable
fun GroupDetailScreen(
  groupId: String,
  /** In the group list's list-detail pane (wide windows), where it has no back arrow. */
  inPane: Boolean = false,
  onBack: () -> Unit = {},
  onReceiptClick: () -> Unit = {},
  onBalancesReceiptClick: () -> Unit = {},
  onHistoryClick: () -> Unit = {},
  onEditClick: () -> Unit = {},
  onAddExpenseClick: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
  onBalanceClick: (participantId: String) -> Unit = {},
) {
  val viewModel = koinViewModel<GroupDetailViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val shareText = rememberShareText()
  val linkCopied = stringResource(Res.string.group_detail_link_copied)
  GroupDetailScreen(
    state = state,
    snackbarHostState = snackbarHostState,
    inPane = inPane,
    onBack = onBack,
    onReceiptClick = onReceiptClick,
    onBalancesReceiptClick = onBalancesReceiptClick,
    onHistoryClick = onHistoryClick,
    onEditClick = onEditClick,
    onShareClick = { text ->
      if (shareText(text) == ShareResult.Copied) scope.launch { snackbarHostState.showSnackbar(linkCopied) }
    },
    onAddExpenseClick = onAddExpenseClick,
    onExpenseClick = onExpenseClick,
    onBalanceClick = onBalanceClick,
    onTabSelect = viewModel::onTabSelect,
    onMarkPaid = viewModel::onMarkPaid,
    onUndoSettled = viewModel::onUndoSettled,
    onMeSelect = viewModel::onMeSelect,
    onMeNewSelect = viewModel::onMeNewSelect,
    onMeNameChange = viewModel::onMeNameChange,
    onMeConfirm = viewModel::onMeConfirm,
    onMeDismiss = viewModel::onMeDismiss,
  )
}

@Composable
fun GroupDetailScreen(
  state: GroupDetailViewModel.State,
  snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
  inPane: Boolean = false,
  onBack: () -> Unit = {},
  onReceiptClick: () -> Unit = {},
  onBalancesReceiptClick: () -> Unit = {},
  onHistoryClick: () -> Unit = {},
  onEditClick: () -> Unit = {},
  /** Shares [text], which invites someone to the group with its link. */
  onShareClick: (text: String) -> Unit = {},
  onAddExpenseClick: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
  onBalanceClick: (participantId: String) -> Unit = {},
  onTabSelect: (Tab) -> Unit = {},
  onMarkPaid: (index: Int) -> Unit = {},
  onUndoSettled: (index: Int) -> Unit = {},
  onMeSelect: (participantId: String) -> Unit = {},
  onMeNewSelect: () -> Unit = {},
  onMeNameChange: (name: String) -> Unit = {},
  onMeConfirm: () -> Unit = {},
  onMeDismiss: () -> Unit = {},
) {
  state.whoAreYou?.let { WhoAreYouDialog(it, onMeSelect, onMeNewSelect, onMeNameChange, onMeConfirm, onMeDismiss) }
  val name = state.header?.name.orEmpty()
  val shareText = stringResource(Res.string.group_detail_share_text, name, state.inviteLink)
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      GroupDetailTopBar(
        name,
        state.header?.isPending == true,
        onBack = onBack.takeUnless { inPane },
        onReceiptClick = onReceiptClick,
        onShareClick = { onShareClick(shareText) },
        onHistoryClick = onHistoryClick,
        onEditClick = onEditClick,
      )
    },
    floatingActionButton = {
      when (state.selectedTab) {
        Tab.Expenses -> ExtendedFloatingActionButton(
          onClick = onAddExpenseClick,
          icon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
          text = { Text(stringResource(Res.string.group_detail_add_expense)) },
        )
        Tab.Balances -> ExtendedFloatingActionButton(
          onClick = onBalancesReceiptClick,
          icon = { Icon(painterResource(Res.drawable.ic_receipt_long), contentDescription = null) },
          text = { Text(stringResource(Res.string.balances_receipt)) },
        )
      }
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val header = state.header ?: return@Scaffold
    Column(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
      GroupHeader(header)
      GroupTabs(state.selectedTab, onTabSelect)
      val body = Modifier.fillMaxWidth().weight(1f)
      when (state.selectedTab) {
        Tab.Expenses -> ExpenseList(state.expenses, onExpenseClick, body)
        Tab.Balances -> BalancesTab(
          balances = state.balances,
          settleUp = state.settleUp,
          settledCount = state.settledCount,
          onBalanceClick = onBalanceClick,
          onMarkPaid = onMarkPaid,
          onUndoSettled = onUndoSettled,
          modifier = body,
        )
      }
    }
  }
}

/** Asks which participant is the person using the app, for a group this device doesn't know that for. */
@Composable
private fun WhoAreYouDialog(
  whoAreYou: GroupDetailViewModel.WhoAreYou,
  onSelect: (participantId: String) -> Unit,
  onNewSelect: () -> Unit,
  onNameChange: (name: String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(painterResource(Res.drawable.ic_person_pin), contentDescription = null) },
    title = { Text(stringResource(Res.string.group_detail_who_are_you)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(Res.string.group_detail_who_are_you_body))
        FlowRow(
          modifier = Modifier.selectableGroup(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          whoAreYou.options.forEach { option ->
            ParticipantChip(
              firstName = option.firstName,
              avatar = option.avatar,
              selected = option.id == whoAreYou.selectedId,
              onClick = { onSelect(option.id) },
            )
          }
          FilterChip(
            selected = whoAreYou.isNew,
            onClick = onNewSelect,
            label = { Text(stringResource(Res.string.group_detail_who_are_you_new)) },
            leadingIcon = {
              // Like a participant chip: a check once picked.
              val icon = if (whoAreYou.isNew) Res.drawable.ic_check else Res.drawable.ic_person_add
              Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
            },
          )
        }
        if (whoAreYou.isNew) {
          OutlinedTextField(
            value = whoAreYou.newName,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.group_detail_who_are_you_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (whoAreYou.canConfirm) onConfirm() }),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirm, enabled = whoAreYou.canConfirm) {
        Text(stringResource(Res.string.group_detail_who_are_you_confirm))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(Res.string.group_detail_who_are_you_not_now))
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupDetailTopBar(
  name: String,
  isPending: Boolean,
  /** Null in the list-detail pane: no back arrow, just the pane's inset (design/Group, `pane`). */
  onBack: (() -> Unit)?,
  onReceiptClick: () -> Unit,
  /** Shares the link to join the group. */
  onShareClick: () -> Unit,
  onHistoryClick: () -> Unit,
  onEditClick: () -> Unit,
) {
  TopAppBar(
    title = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (isPending) SyncPendingIcon()
      }
    },
    navigationIcon = {
      if (onBack == null) {
        Spacer(Modifier.width(12.dp))
      } else {
        IconButton(onClick = onBack) {
          Icon(
            painter = painterResource(Res.drawable.ic_arrow_back),
            contentDescription = stringResource(Res.string.group_detail_back),
          )
        }
      }
    },
    actions = {
      IconButton(onClick = onReceiptClick) {
        Icon(
          painter = painterResource(Res.drawable.ic_receipt_long),
          contentDescription = stringResource(Res.string.group_receipt_title),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onShareClick) {
        Icon(
          painter = painterResource(Res.drawable.ic_share),
          contentDescription = stringResource(Res.string.group_detail_share),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      MoreMenu(onHistoryClick, onEditClick)
    },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
  )
}

@Composable
private fun MoreMenu(onHistoryClick: () -> Unit, onEditClick: () -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }) {
      Icon(
        painter = painterResource(Res.drawable.ic_more_vert),
        contentDescription = stringResource(Res.string.group_detail_more),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = { Text(stringResource(Res.string.history_open)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_history), contentDescription = null) },
        onClick = {
          expanded = false
          onHistoryClick()
        },
      )
      DropdownMenuItem(
        text = { Text(stringResource(Res.string.group_detail_edit)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_edit), contentDescription = null) },
        onClick = {
          expanded = false
          onEditClick()
        },
      )
    }
  }
}

@Composable
private fun GroupHeader(header: GroupDetailViewModel.Header) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconTile(icon = painterResource(header.icon), size = 56.dp, iconSize = 30.dp)
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (header.description.isNotBlank()) {
          Text(
            text = header.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        CurrencyLine(header)
      }
    }
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AvatarStack(header.participants, size = 36.dp)
      Spacer(Modifier.weight(1f))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = stringResource(Res.string.group_total_spent),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = header.totalSpent.format(),
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

/** "MXN · Mexican peso", or just the code for a currency the app doesn't know. */
@Composable
private fun CurrencyLine(header: GroupDetailViewModel.Header) {
  val text = header.currencyName
    ?.let { stringResource(Res.string.group_detail_currency, header.currencyCode, stringResource(it)) }
    ?: header.currencyCode
  Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painter = painterResource(Res.drawable.ic_payments),
      contentDescription = null,
      modifier = Modifier.size(16.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun GroupTabs(selected: Tab, onTabSelect: (Tab) -> Unit) {
  PrimaryTabRow(
    selectedTabIndex = selected.ordinal,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Tab.entries.forEach { tab ->
      LeadingIconTab(
        selected = tab == selected,
        onClick = { onTabSelect(tab) },
        text = { Text(stringResource(tab.label)) },
        icon = { Icon(painterResource(tab.icon), contentDescription = null, Modifier.size(20.dp)) },
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ExpenseList(
  expenses: List<GroupDetailViewModel.ExpenseItem>,
  onExpenseClick: (expenseId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (expenses.isEmpty()) {
    NoExpenses(modifier)
    return
  }
  // Like a chat: opens at the newest (last) expense. LazyColumn clamps the index so the last row
  // sits at the bottom, while a list that fits stays top-aligned (unlike reverseLayout).
  val listState = rememberLazyListState(initialFirstVisibleItemIndex = expenses.lastIndex)
  // When a newer expense is added, scroll down to it. Edits, or an expense added further up
  // because of its date, leave the scroll position alone.
  val lastId = expenses.last().id
  var shownLastId by rememberSaveable { mutableStateOf(lastId) }
  LaunchedEffect(lastId) {
    if (lastId != shownLastId) {
      shownLastId = lastId
      listState.animateScrollToItem(expenses.lastIndex)
    }
  }
  LazyColumn(
    modifier = modifier,
    state = listState,
    // Bottom space so the last row can scroll clear of the FAB.
    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
  ) {
    items(expenses, key = { it.id }) { expense ->
      ExpenseRow(expense, onClick = { onExpenseClick(expense.id) })
    }
  }
}

@Composable
private fun NoExpenses(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.padding(horizontal = 32.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = stringResource(Res.string.group_detail_no_expenses),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = stringResource(Res.string.group_detail_no_expenses_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ExpenseRow(expense: GroupDetailViewModel.ExpenseItem, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .heightIn(min = 76.dp)
      .padding(start = 16.dp, top = 12.dp, end = 24.dp, bottom = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconTile(
      icon = painterResource(expense.icon),
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      size = 44.dp,
      iconSize = 24.dp,
      cornerRadius = 14.dp,
    )
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = expense.name,
          modifier = Modifier.weight(1f, fill = false),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (expense.isPending) SyncPendingIcon()
      }
      DateAndLegend {
        Text(
          text = expense.date.formatWeekdayDate(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.size(3.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
        ExpenseLegend(expense)
      }
    }
    Text(
      text = expense.amount.format(),
      style = MaterialTheme.typography.bodyLarge.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
      ),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

/** A date, a dot and a legend in a line, or the legend below the date, without the dot, if it doesn't fit. */
@Composable
private fun DateAndLegend(content: @Composable () -> Unit) {
  Layout(content) { measurables, constraints ->
    val (date, dot, legend) = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
    val gap = 8.dp.roundToPx()
    val dotX = date.width + gap
    val legendX = dotX + dot.width + gap
    if (legendX + legend.width <= constraints.maxWidth) {
      val height = maxOf(date.height, legend.height)
      layout(legendX + legend.width, height) {
        date.placeRelative(0, (height - date.height) / 2)
        dot.placeRelative(dotX, (height - dot.height) / 2)
        legend.placeRelative(legendX, (height - legend.height) / 2)
      }
    } else {
      val legendY = date.height + 4.dp.roundToPx()
      layout(maxOf(date.width, legend.width), legendY + legend.height) {
        date.placeRelative(0, 0)
        legend.placeRelative(0, legendY)
      }
    }
  }
}

/** Payer avatars → beneficiary avatars, read out as "Paid by Ana and Sofía, for everyone". */
@Composable
private fun ExpenseLegend(expense: GroupDetailViewModel.ExpenseItem) {
  val forWhom = if (expense.isForEveryone) {
    stringResource(Res.string.expense_legend_everyone)
  } else {
    joinNames(expense.beneficiaries.map { it.firstName })
  }
  val description =
    stringResource(Res.string.expense_legend, joinNames(expense.payers.map { it.firstName }), forWhom)
  Row(
    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LegendAvatars(expense.payers)
    Icon(
      painter = painterResource(Res.drawable.ic_arrow_forward),
      contentDescription = null,
      modifier = Modifier.size(14.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LegendAvatars(expense.beneficiaries)
  }
}

@Composable
private fun LegendAvatars(people: List<GroupDetailViewModel.Person>) {
  AvatarStack(people.map { it.avatar }, size = 20.dp, borderWidth = 1.5.dp)
}

/** "Ana", "Ana and Luis", "Ana, Luis and Sofía". */
@Composable
private fun joinNames(names: List<String>): String = when (names.size) {
  0 -> ""
  1 -> names.single()
  else -> stringResource(
    Res.string.list_last_two,
    names.dropLast(1).joinToString(stringResource(Res.string.list_separator)),
    names.last(),
  )
}

private val Tab.label
  get() = when (this) {
    Tab.Expenses -> Res.string.group_detail_tab_expenses
    Tab.Balances -> Res.string.group_detail_tab_balances
  }

private val Tab.icon
  get() = when (this) {
    Tab.Expenses -> Res.drawable.ic_receipt_long
    Tab.Balances -> Res.drawable.ic_account_balance_wallet
  }

/** Oaxaca from the sample data; the group list's list-detail previews show it in their pane too. */
internal val GroupDetailPreviewState = SampleGroupSummaries.first().let { oaxaca ->
  val currencies = CurrencyRepository()
  GroupDetailViewModel.State(
    header = oaxaca.toHeader(currencies),
    expenses = SampleExpenses
      .filter { it.groupId == oaxaca.group.id }
      .sortedBy { it.date } // As GetGroupExpenses does: newest last.
      .map { it.toItem(oaxaca.group, currencies) },
    balances = PreviewBalances.toBalanceItems(currencies),
    settleUp = PreviewBalances.toTransferItems(currencies),
  )
}

@Preview
@Composable
private fun GroupDetailScreenLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(GroupDetailPreviewState) }
}

@Preview
@Composable
private fun GroupDetailScreenDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(GroupDetailPreviewState) }
}

@Preview
@Composable
private fun GroupDetailNoExpensesLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(GroupDetailPreviewState.copy(expenses = emptyList())) }
}

@Preview
@Composable
private fun GroupDetailNoExpensesDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(GroupDetailPreviewState.copy(expenses = emptyList())) }
}

@Preview
@Composable
private fun GroupDetailBalancesLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(GroupDetailPreviewState.copy(selectedTab = Tab.Balances)) }
}

@Preview
@Composable
private fun GroupDetailBalancesDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(GroupDetailPreviewState.copy(selectedTab = Tab.Balances)) }
}

/** As a group opens on a device that doesn't know who it is yet, with Sofía picked. */
private val PreviewWhoAreYouState = GroupDetailPreviewState.copy(
  whoAreYou = GroupDetailViewModel.WhoAreYou(
    options = PreviewBalances.group.participants.map {
      GroupDetailViewModel.MeOption(it.id, it.toAvatar(), it.name.substringBefore(' '))
    },
    selectedId = "sofia",
  ),
)

@Preview
@Composable
private fun GroupDetailWhoAreYouLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(PreviewWhoAreYouState) }
}

@Preview
@Composable
private fun GroupDetailWhoAreYouDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(PreviewWhoAreYouState) }
}

/** Someone who isn't on the list, joining a shared group, typing their name. */
private val PreviewWhoAreYouNewState = PreviewWhoAreYouState.copy(
  whoAreYou = PreviewWhoAreYouState.whoAreYou?.copy(selectedId = null, isNew = true, newName = "Marta"),
)

@Preview
@Composable
private fun GroupDetailWhoAreYouNewLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(PreviewWhoAreYouNewState) }
}

@Preview
@Composable
private fun GroupDetailWhoAreYouNewDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(PreviewWhoAreYouNewState) }
}
