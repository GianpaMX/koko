package io.github.gianpamx.koko.website

import androidx.compose.runtime.Composable
import io.github.gianpamx.koko.groupdetail.GroupDetailPreviewState
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groupreceipt.GroupReceiptScreen
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.groups.GroupsViewModel
import io.github.gianpamx.koko.history.HistoryScreen
import io.github.gianpamx.koko.newexpense.NewExpenseScreen
import io.github.gianpamx.koko.newgroup.NewGroupScreen
import io.github.gianpamx.koko.groupreceipt.previewState as groupReceiptState
import io.github.gianpamx.koko.groups.PreviewState as groupsState
import io.github.gianpamx.koko.history.previewState as historyState
import io.github.gianpamx.koko.newexpense.PreviewState as newExpenseState
import io.github.gianpamx.koko.newgroup.previewState as newGroupState

/**
 * The screens the website and the store listings show, by name, with the previews' sample data, in
 * the order of the website's "How it works" steps (the group list, for the top of the page, last).
 */
internal object Shots {
  val all: List<Pair<String, @Composable () -> Unit>> = listOf(
    "welcome" to { GroupsScreen(GroupsViewModel.State(isLoaded = true)) },
    "new-group" to { NewGroupScreen(newGroupState()) },
    "group" to { GroupDetailScreen(GroupDetailPreviewState) },
    "new-expense" to { NewExpenseScreen(newExpenseState, focusNameOnOpen = false) },
    "balances" to { GroupDetailScreen(GroupDetailPreviewState.copy(selectedTab = GroupDetailViewModel.Tab.Balances)) },
    "receipt" to { GroupReceiptScreen(groupReceiptState()) },
    "history" to { HistoryScreen(historyState()) },
    "groups" to { GroupsScreen(groupsState) },
  )

  fun screen(name: String): @Composable () -> Unit = all.first { it.first == name }.second
}
