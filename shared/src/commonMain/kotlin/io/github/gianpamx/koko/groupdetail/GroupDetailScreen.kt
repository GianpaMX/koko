package io.github.gianpamx.koko.groupdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleGroupSummaries
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.AvatarStack
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.Tab
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_detail_add_expense
import koko.shared.generated.resources.group_detail_add_participant
import koko.shared.generated.resources.group_detail_back
import koko.shared.generated.resources.group_detail_currency
import koko.shared.generated.resources.group_detail_edit
import koko.shared.generated.resources.group_detail_tab_balances
import koko.shared.generated.resources.group_detail_tab_expenses
import koko.shared.generated.resources.group_total_spent
import koko.shared.generated.resources.ic_account_balance_wallet
import koko.shared.generated.resources.ic_add
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.ic_edit
import koko.shared.generated.resources.ic_payments
import koko.shared.generated.resources.ic_person_add
import koko.shared.generated.resources.ic_receipt_long
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GroupDetailScreen(
  groupId: String,
  onBack: () -> Unit = {},
  onEditClick: () -> Unit = {},
  onAddParticipantClick: () -> Unit = {},
  onAddExpenseClick: () -> Unit = {},
) {
  val viewModel = koinViewModel<GroupDetailViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  GroupDetailScreen(
    state = state,
    onBack = onBack,
    onEditClick = onEditClick,
    onAddParticipantClick = onAddParticipantClick,
    onAddExpenseClick = onAddExpenseClick,
    onTabSelect = viewModel::onTabSelect,
  )
}

@Composable
fun GroupDetailScreen(
  state: GroupDetailViewModel.State,
  onBack: () -> Unit = {},
  onEditClick: () -> Unit = {},
  onAddParticipantClick: () -> Unit = {},
  onAddExpenseClick: () -> Unit = {},
  onTabSelect: (Tab) -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = { GroupDetailTopBar(state.header?.name.orEmpty(), onBack, onEditClick) },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onAddExpenseClick,
        icon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
        text = { Text(stringResource(Res.string.group_detail_add_expense)) },
      )
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val header = state.header ?: return@Scaffold
    Column(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
      GroupHeader(header, onAddParticipantClick)
      GroupTabs(state.selectedTab, onTabSelect)
      // The Expenses list and the Balances tab aren't built yet.
      Box(Modifier.fillMaxWidth().weight(1f))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupDetailTopBar(name: String, onBack: () -> Unit, onEditClick: () -> Unit) {
  TopAppBar(
    title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    navigationIcon = {
      IconButton(onClick = onBack) {
        Icon(
          painter = painterResource(Res.drawable.ic_arrow_back),
          contentDescription = stringResource(Res.string.group_detail_back),
        )
      }
    },
    actions = {
      IconButton(onClick = onEditClick) {
        Icon(
          painter = painterResource(Res.drawable.ic_edit),
          contentDescription = stringResource(Res.string.group_detail_edit),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
  )
}

@Composable
private fun GroupHeader(header: GroupDetailViewModel.Header, onAddParticipantClick: () -> Unit) {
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
      AddParticipantButton(onAddParticipantClick)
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

/** A dashed circle the size of the header avatars, so it reads as an empty seat. */
@Composable
private fun AddParticipantButton(onClick: () -> Unit) {
  val outline = MaterialTheme.colorScheme.outline
  Box(
    modifier = Modifier
      .size(36.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick, role = Role.Button)
      .drawBehind {
        val stroke = 1.dp.toPx()
        drawCircle(
          color = outline,
          radius = size.minDimension / 2 - stroke / 2,
          style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
          ),
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(Res.drawable.ic_person_add),
      contentDescription = stringResource(Res.string.group_detail_add_participant),
      modifier = Modifier.size(20.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

private val PreviewState = GroupDetailViewModel.State(
  header = SampleGroupSummaries.first().toHeader(CurrencyRepository()),
)

@Preview
@Composable
private fun GroupDetailScreenLightPreview() {
  KokoTheme(darkTheme = false) { GroupDetailScreen(PreviewState) }
}

@Preview
@Composable
private fun GroupDetailScreenDarkPreview() {
  KokoTheme(darkTheme = true) { GroupDetailScreen(PreviewState) }
}
