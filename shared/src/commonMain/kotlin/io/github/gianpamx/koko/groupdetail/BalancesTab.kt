package io.github.gianpamx.koko.groupdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleExpenses
import io.github.gianpamx.koko.data.SampleGroups
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.entity.balances
import io.github.gianpamx.koko.domain.entity.settleUp
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.domain.usecase.SettleUpItem
import io.github.gianpamx.koko.domain.entity.money
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.balance_details_title
import koko.shared.generated.resources.balances_all_settled
import koko.shared.generated.resources.balances_fewest_payments
import koko.shared.generated.resources.balances_gets_back
import koko.shared.generated.resources.balances_how_to_settle_up
import koko.shared.generated.resources.balances_mark_paid
import koko.shared.generated.resources.balances_net_positive
import koko.shared.generated.resources.balances_owes
import koko.shared.generated.resources.balances_paid_spent
import koko.shared.generated.resources.balances_pays
import koko.shared.generated.resources.balances_settled
import koko.shared.generated.resources.balances_settled_button
import koko.shared.generated.resources.balances_settled_count
import koko.shared.generated.resources.balances_undo_settled
import koko.shared.generated.resources.balances_who_paid_what
import koko.shared.generated.resources.ic_arrow_forward
import koko.shared.generated.resources.ic_check_circle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The Balances tab: where everyone stands, and the payments that would even it out. */
@Composable
internal fun BalancesTab(
  balances: List<GroupDetailViewModel.BalanceItem>,
  settleUp: List<GroupDetailViewModel.TransferItem>,
  settledCount: Int,
  onBalanceClick: (participantId: String) -> Unit,
  onMarkPaid: (index: Int) -> Unit,
  onUndoSettled: (index: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      SectionTitle(stringResource(Res.string.balances_who_paid_what))
      Column(
        modifier = Modifier.clip(RoundedCornerShape(16.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        balances.forEach { balance ->
          BalanceRow(balance, onClick = { onBalanceClick(balance.participantId) })
        }
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        SectionTitle(stringResource(Res.string.balances_how_to_settle_up), Modifier.alignByBaseline())
        if (settleUp.isNotEmpty()) {
          Text(
            text = stringResource(Res.string.balances_settled_count, settledCount, settleUp.size),
            modifier = Modifier.alignByBaseline(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (settleUp.isEmpty()) {
        Text(
          text = stringResource(Res.string.balances_all_settled),
          modifier = Modifier.padding(horizontal = 4.dp),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        settleUp.forEachIndexed { index, transfer ->
          TransferCard(
            transfer = transfer,
            onMarkPaid = { onMarkPaid(index) },
            onUndoSettled = { onUndoSettled(index) },
          )
        }
        Text(
          text = stringResource(Res.string.balances_fewest_payments),
          modifier = Modifier.padding(start = 4.dp, top = 4.dp, end = 4.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier.padding(horizontal = 4.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
}

@Composable
private fun BalanceRow(balance: GroupDetailViewModel.BalanceItem, onClick: () -> Unit) {
  val net = balance.net.minorUnits
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .clickable(onClickLabel = stringResource(Res.string.balance_details_title), onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Avatar(balance.avatar, size = 40)
      Column(Modifier.weight(1f)) {
        Text(
          text = balance.name,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(Res.string.balances_paid_spent, balance.paid.format(), balance.spent.format()),
          style = MaterialTheme.typography.bodySmall.tabular(),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = if (net > 0) stringResource(Res.string.balances_net_positive, balance.net.format()) else balance.net.format(),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
          color = if (net < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Text(
          text = stringResource(
            when {
              net > 0 -> Res.string.balances_gets_back
              net < 0 -> Res.string.balances_owes
              else -> Res.string.balances_settled
            },
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    DivergingBar(isNegative = net < 0, fraction = balance.barFraction)
  }
}

/** Debts grow left from the middle, money owed back grows right; the longest net spans a half. */
@Composable
private fun DivergingBar(isNegative: Boolean, fraction: Float) {
  val track = MaterialTheme.colorScheme.surfaceContainerHigh
  val end = 3.dp
  Row(Modifier.fillMaxWidth().height(6.dp)) {
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .clip(RoundedCornerShape(topStart = end, bottomStart = end))
        .background(track),
      contentAlignment = Alignment.CenterEnd,
    ) {
      if (isNegative) {
        Box(
          Modifier
            .fillMaxWidth(fraction)
            .fillMaxHeight()
            .clip(RoundedCornerShape(topStart = end, bottomStart = end))
            .background(MaterialTheme.colorScheme.error),
        )
      }
    }
    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .clip(RoundedCornerShape(topEnd = end, bottomEnd = end))
        .background(track),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (!isNegative && fraction > 0f) {
        Box(
          Modifier
            .fillMaxWidth(fraction)
            .fillMaxHeight()
            .clip(RoundedCornerShape(topEnd = end, bottomEnd = end))
            .background(MaterialTheme.colorScheme.primary),
        )
      }
    }
  }
}

@Composable
private fun TransferCard(
  transfer: GroupDetailViewModel.TransferItem,
  onMarkPaid: () -> Unit,
  onUndoSettled: () -> Unit,
) {
  val shape = RoundedCornerShape(16.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (transfer.isSettled) 0.6f else 1f)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
      .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // The text below already says who pays whom.
    Row(
      modifier = Modifier.clearAndSetSemantics {},
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Avatar(transfer.from.avatar, size = 32)
      Icon(
        painter = painterResource(Res.drawable.ic_arrow_forward),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Avatar(transfer.to.avatar, size = 32)
    }
    Column(Modifier.weight(1f)) {
      Text(
        text = stringResource(Res.string.balances_pays, transfer.from.firstName, transfer.to.firstName),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = transfer.amount.format(),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    if (transfer.isSettled) {
      val undo = stringResource(Res.string.balances_undo_settled, transfer.from.firstName)
      TextButton(
        onClick = onUndoSettled,
        modifier = Modifier.semantics { contentDescription = undo },
        contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
      ) {
        Icon(
          painter = painterResource(Res.drawable.ic_check_circle),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.balances_settled_button), Modifier.clearAndSetSemantics {})
      }
    } else {
      FilledTonalButton(onClick = onMarkPaid, contentPadding = PaddingValues(horizontal = 16.dp)) {
        Text(stringResource(Res.string.balances_mark_paid))
      }
    }
  }
}

@Composable
private fun Avatar(avatar: Avatar, size: Int) {
  ParticipantAvatar(
    initials = avatar.initials,
    containerColor = avatar.containerColor,
    contentColor = avatar.contentColor,
    size = size.dp,
    borderWidth = 0.dp,
  )
}

private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

/** design/Balances.dc.html's Oaxaca trip after "Mark paid" on Ana → Diego. */
internal val PreviewBalances: GroupBalances = SampleGroups.first().let { oaxaca ->
  val expenses = SampleExpenses.filter { it.groupId == oaxaca.id }
  val settled = oaxaca.balances(expenses, emptyList()).settleUp().first()
  val settlement = Settlement("preview", oaxaca.id, settled.fromId, settled.toId, settled.amount.minorUnits)
  val balances = oaxaca.balances(expenses, listOf(settlement))
  GroupBalances(
    group = oaxaca,
    balances = balances,
    settleUp = listOf(SettleUpItem(settled.fromId, settled.toId, settled.amount, settlement.id)) +
      balances.settleUp().map { SettleUpItem(it.fromId, it.toId, it.amount, null) },
    total = oaxaca.money(expenses.sumOf { it.total }),
    syncStatus = SyncStatus.Synced,
  )
}

@Composable
private fun BalancesTabPreviewContent() {
  val currencies = CurrencyRepository()
  val settleUp = PreviewBalances.toTransferItems(currencies)
  Surface(color = MaterialTheme.colorScheme.surface) {
    BalancesTab(
      balances = PreviewBalances.toBalanceItems(currencies),
      settleUp = settleUp,
      settledCount = settleUp.count { it.isSettled },
      onBalanceClick = {},
      onMarkPaid = {},
      onUndoSettled = {},
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Preview
@Composable
private fun BalancesTabLightPreview() {
  KokoTheme(darkTheme = false) { BalancesTabPreviewContent() }
}

@Preview
@Composable
private fun BalancesTabDarkPreview() {
  KokoTheme(darkTheme = true) { BalancesTabPreviewContent() }
}
