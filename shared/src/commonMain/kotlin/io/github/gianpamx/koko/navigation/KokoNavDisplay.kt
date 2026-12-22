package io.github.gianpamx.koko.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.gianpamx.koko.balancedetails.BalanceDetailsScreen
import io.github.gianpamx.koko.balancesreceipt.BalancesReceiptScreen
import io.github.gianpamx.koko.designsystem.WindowLayout
import io.github.gianpamx.koko.designsystem.windowLayout
import io.github.gianpamx.koko.domain.usecase.GetLastOpenedGroup
import io.github.gianpamx.koko.domain.usecase.IsGroupListed
import io.github.gianpamx.koko.domain.usecase.SetLastOpenedGroup
import io.github.gianpamx.koko.editexpense.EditExpenseScreen
import io.github.gianpamx.koko.editgroup.EditGroupScreen
import io.github.gianpamx.koko.expensedetails.ExpenseDetailsScreen
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.groupreceipt.GroupReceiptScreen
import io.github.gianpamx.koko.groups.GroupDetailPane
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.history.HistoryScreen
import io.github.gianpamx.koko.joingroup.JoinGroupScreen
import io.github.gianpamx.koko.newexpense.NewExpenseScreen
import io.github.gianpamx.koko.newgroup.GroupTemplate
import io.github.gianpamx.koko.newgroup.NewGroupScreen
import io.github.gianpamx.koko.settings.SettingsScreen
import io.github.gianpamx.koko.sharing.GroupLinks
import io.github.gianpamx.koko.sharing.IncomingLinks
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.koin.compose.koinInject

@Serializable
data object GroupsRoute : NavKey

/** New group, blank or from one of Welcome's starting points. */
@Serializable
data class NewGroupRoute(val template: GroupTemplate? = null) : NavKey

@Serializable
data class GroupDetailRoute(val groupId: String) : NavKey

/** Opened from a group's link: joins it with the link's invite token, then opens it. */
@Serializable
data class JoinGroupRoute(val groupId: String, val inviteToken: String) : NavKey

@Serializable
data class EditGroupRoute(val groupId: String) : NavKey

/** Who did what in a group, and when. */
@Serializable
data class GroupHistoryRoute(val groupId: String) : NavKey

/** Everything a group has spent, to share as an image. */
@Serializable
data class GroupReceiptRoute(val groupId: String) : NavKey

/** Where everyone in a group stands, to share as an image. */
@Serializable
data class BalancesReceiptRoute(val groupId: String) : NavKey

@Serializable
data class NewExpenseRoute(val groupId: String) : NavKey

/** Where a participant's balance comes from. */
@Serializable
data class BalanceDetailsRoute(val groupId: String, val participantId: String) : NavKey

@Serializable
data class ExpenseDetailsRoute(val groupId: String, val expenseId: String) : NavKey

@Serializable
data class EditExpenseRoute(val groupId: String, val expenseId: String) : NavKey

@Serializable
data object SettingsRoute : NavKey

/**
 * Non-JVM targets can't find [NavKey] subclasses by reflection, so the back stack needs every route
 * registered here to save and restore itself. Add new routes to this list.
 */
private val NavConfiguration = SavedStateConfiguration {
  serializersModule = SerializersModule {
    polymorphic(NavKey::class) {
      subclass(GroupsRoute::class)
      subclass(NewGroupRoute::class)
      subclass(GroupDetailRoute::class)
      subclass(JoinGroupRoute::class)
      subclass(EditGroupRoute::class)
      subclass(GroupHistoryRoute::class)
      subclass(GroupReceiptRoute::class)
      subclass(BalancesReceiptRoute::class)
      subclass(NewExpenseRoute::class)
      subclass(BalanceDetailsRoute::class)
      subclass(ExpenseDetailsRoute::class)
      subclass(EditExpenseRoute::class)
      subclass(SettingsRoute::class)
    }
  }
}

/**
 * The app's screens and the back stack between them, starting at the group list, with the group
 * that was open when the app was last left on top of it.
 */
@Composable
fun KokoNavDisplay() {
  val getLastOpenedGroup = koinInject<GetLastOpenedGroup>()
  val setLastOpenedGroup = koinInject<SetLastOpenedGroup>()
  // Only a fresh start uses these: a back stack restored after the process was killed keeps its own.
  val initialKeys = remember {
    listOfNotNull(GroupsRoute, getLastOpenedGroup()?.let(::GroupDetailRoute)).toTypedArray()
  }
  val backStack = rememberNavBackStack(NavConfiguration, *initialKeys)
  // It's put back without waiting, so it shows at once; a group this device no longer lists (left
  // from elsewhere, or that never said who it is here) is taken off again. Checked once: saveable,
  // so a back stack restored after the process was killed isn't checked again.
  val isGroupListed = koinInject<IsGroupListed>()
  var reopenChecked by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    if (reopenChecked) return@LaunchedEffect
    reopenChecked = true
    val reopened = initialKeys.firstNotNullOfOrNull { it as? GroupDetailRoute } ?: return@LaunchedEffect
    if (!isGroupListed(reopened.groupId)) backStack.remove(reopened)
  }
  // The open group (beside the list on wide windows, or under a form) is the one to reopen; none
  // when the app is left on the list. Popping a deleted or removed group forgets it too.
  LaunchedEffect(backStack) {
    snapshotFlow { (backStack.lastOrNull { it is GroupDetailRoute } as? GroupDetailRoute)?.groupId }
      .distinctUntilChanged()
      .collect { setLastOpenedGroup(it) }
  }
  val groupLinks = koinInject<GroupLinks>()
  // A group link the app was opened with joins that group and then opens it, which asks "Who are
  // you?" if needed.
  LaunchedEffect(Unit) {
    IncomingLinks.links.collect { url ->
      val invite = groupLinks.inviteIn(url) ?: return@collect
      val route = JoinGroupRoute(invite.groupId, invite.token)
      if (backStack.lastOrNull() != route) backStack.add(route)
    }
  }
  BoxWithConstraints {
    // design/README.md: on expanded windows the group list and the selected group share the screen
    // (list-detail), and the forms open as dialogs over it instead of full screen: New group and
    // Edit group 440dp wide, New expense and Edit expense 480dp. Deciding it here, per composition,
    // lets a resized window switch between layouts with the screens' state kept.
    val wide = windowLayout(maxWidth, maxHeight) == WindowLayout.Wide
    val formDialogHeight = (maxHeight - 80.dp).coerceAtMost(820.dp)
    val formMetadata = if (wide) FormDialogMetadata else emptyMap()
    NavDisplay(
      backStack = backStack,
      onBack = { backStack.removeLastOrNull() },
      // Dialogs first, so the forms open over the list-detail scene.
      sceneStrategies = listOf(DialogSceneStrategy(), GroupsListDetail.Strategy(enabled = wide)),
      // The ViewModel store decorator scopes each screen's ViewModel to its entry, so it's cleared
      // when the entry is popped (a reopened New group starts empty).
      entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
      ),
      entryProvider = entryProvider {
        entry<GroupsRoute>(metadata = GroupsListDetail.listPane()) {
          val pane = LocalGroupDetailPane.current
          GroupsScreen(
            detailPane = pane?.let {
              GroupDetailPane(selectedGroupId = backStack.groupBesideList()?.groupId, content = it.content)
            },
            onGroupClick = { groupId ->
              // Beside the list, another group takes the place of the one shown, so back doesn't walk
              // through every group looked at.
              if (pane != null) backStack.removeAll { it is GroupDetailRoute }
              backStack.add(GroupDetailRoute(groupId))
            },
            onNewGroupClick = { backStack.add(NewGroupRoute()) },
            onTemplateClick = { backStack.add(NewGroupRoute(it)) },
            onSettingsClick = { backStack.add(SettingsRoute) },
          )
        }
        entry<NewGroupRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, GroupFormDialogWidth, formDialogHeight) {
            NewGroupScreen(
              template = route.template,
              onClose = { backStack.removeLastOrNull() },
              onCreated = { backStack.removeLastOrNull() },
            )
          }
        }
        entry<GroupDetailRoute>(metadata = GroupsListDetail.detailPane()) { route ->
          GroupDetailScreen(
            groupId = route.groupId,
            inPane = LocalInGroupDetailPane.current,
            onBack = { backStack.removeLastOrNull() },
            onReceiptClick = { backStack.add(GroupReceiptRoute(route.groupId)) },
            onBalancesReceiptClick = { backStack.add(BalancesReceiptRoute(route.groupId)) },
            onHistoryClick = { backStack.add(GroupHistoryRoute(route.groupId)) },
            onEditClick = { backStack.add(EditGroupRoute(route.groupId)) },
            onAddExpenseClick = { backStack.add(NewExpenseRoute(route.groupId)) },
            onExpenseClick = { backStack.add(ExpenseDetailsRoute(route.groupId, it)) },
            onBalanceClick = { backStack.add(BalanceDetailsRoute(route.groupId, it)) },
          )
        }
        entry<JoinGroupRoute> { route ->
          JoinGroupScreen(
            groupId = route.groupId,
            inviteToken = route.inviteToken,
            onClose = { backStack.removeLastOrNull() },
            // The group takes its place, so going back from it doesn't join again. Beside the list,
            // it takes the place of whatever was open there (e.g. the group reopened at launch).
            onJoined = {
              backStack.removeAll { it == route }
              if (wide) {
                val list = backStack.indexOf(GroupsRoute)
                while (backStack.lastIndex > list) backStack.removeAt(backStack.lastIndex)
              }
              backStack.add(GroupDetailRoute(route.groupId))
            },
          )
        }
        entry<SettingsRoute>(metadata = formMetadata) {
          FormFrame(wide, GroupFormDialogWidth, formDialogHeight) {
            SettingsScreen(onBack = { backStack.removeLastOrNull() }, inDialog = wide)
          }
        }
        entry<GroupHistoryRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ReceiptDialogWidth, formDialogHeight) {
            HistoryScreen(
              groupId = route.groupId,
              onBack = { backStack.removeLastOrNull() },
              onExpenseClick = { backStack.add(ExpenseDetailsRoute(route.groupId, it)) },
            )
          }
        }
        entry<GroupReceiptRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ReceiptDialogWidth, formDialogHeight) {
            GroupReceiptScreen(
              groupId = route.groupId,
              onBack = { backStack.removeLastOrNull() },
              onExpenseClick = { backStack.add(ExpenseDetailsRoute(route.groupId, it)) },
            )
          }
        }
        entry<BalancesReceiptRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ReceiptDialogWidth, formDialogHeight) {
            BalancesReceiptScreen(groupId = route.groupId, onBack = { backStack.removeLastOrNull() })
          }
        }
        entry<NewExpenseRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ExpenseFormDialogWidth, formDialogHeight) {
            NewExpenseScreen(
              groupId = route.groupId,
              onClose = { backStack.removeLastOrNull() },
              // Group detail observes the expenses and scrolls to the new one if it's the newest.
              onSaved = { backStack.removeLastOrNull() },
            )
          }
        }
        entry<BalanceDetailsRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ReceiptDialogWidth, formDialogHeight) {
            BalanceDetailsScreen(
              groupId = route.groupId,
              participantId = route.participantId,
              onBack = { backStack.removeLastOrNull() },
              onExpenseClick = { backStack.add(ExpenseDetailsRoute(route.groupId, it)) },
            )
          }
        }
        entry<ExpenseDetailsRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ReceiptDialogWidth, formDialogHeight) {
            ExpenseDetailsScreen(
              groupId = route.groupId,
              expenseId = route.expenseId,
              onBack = { backStack.removeLastOrNull() },
              onEditClick = { backStack.add(EditExpenseRoute(route.groupId, route.expenseId)) },
            )
          }
        }
        entry<EditExpenseRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, ExpenseFormDialogWidth, formDialogHeight) {
            EditExpenseScreen(
              groupId = route.groupId,
              expenseId = route.expenseId,
              // Group detail and expense details observe the expense, so they already show the change.
              onClose = { backStack.removeLastOrNull() },
              onSaved = { backStack.removeLastOrNull() },
              onDeleted = {
                backStack.removeAll {
                  it is EditExpenseRoute ||
                    (it is ExpenseDetailsRoute && it.groupId == route.groupId && it.expenseId == route.expenseId)
                }
              },
            )
          }
        }
        entry<EditGroupRoute>(metadata = formMetadata) { route ->
          FormFrame(wide, GroupFormDialogWidth, formDialogHeight) {
            EditGroupScreen(
              groupId = route.groupId,
              // Group detail observes the group, so it already shows the saved changes.
              onClose = { backStack.removeLastOrNull() },
              onSaved = { backStack.removeLastOrNull() },
              // The deleted group's detail screen goes too, landing back on the group list.
              onDeleted = {
                backStack.removeAll {
                  it is EditGroupRoute || it is GroupDetailRoute && it.groupId == route.groupId
                }
              },
            )
          }
        }
      },
    )
  }
}

/**
 * Not dismissed by a click outside, which would throw away a filled-in form; back (Esc on desktop)
 * and the form's ✕ close it.
 */
private val FormDialogMetadata = DialogSceneStrategy.dialog(
  DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
)

private val GroupFormDialogWidth = 440.dp
private val ExpenseFormDialogWidth = 480.dp
private val ReceiptDialogWidth = 480.dp

/** A form screen as it is, or, as a dialog, in a rounded frame [dialogWidth] by [dialogHeight]. */
@Composable
private fun FormFrame(asDialog: Boolean, dialogWidth: Dp, dialogHeight: Dp, content: @Composable () -> Unit) {
  if (!asDialog) return content()
  Surface(
    // The dialog isn't under the system bars, so the screen inside mustn't pad for them.
    modifier = Modifier.size(width = dialogWidth, height = dialogHeight).consumeWindowInsets(WindowInsets.safeDrawing),
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 8.dp,
    content = content,
  )
}

/** The group right above the group list: the one list-detail shows beside it. */
private fun List<NavKey>.groupBesideList(): GroupDetailRoute? =
  getOrNull(indexOf(GroupsRoute) + 1) as? GroupDetailRoute
