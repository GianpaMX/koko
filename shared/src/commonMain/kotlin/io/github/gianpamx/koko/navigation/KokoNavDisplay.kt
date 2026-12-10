package io.github.gianpamx.koko.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.gianpamx.koko.editexpense.EditExpenseScreen
import io.github.gianpamx.koko.editgroup.EditGroupScreen
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.joingroup.JoinGroupScreen
import io.github.gianpamx.koko.newexpense.NewExpenseScreen
import io.github.gianpamx.koko.newgroup.NewGroupScreen
import io.github.gianpamx.koko.sharing.GroupLinks
import io.github.gianpamx.koko.newgroup.GroupTemplate
import io.github.gianpamx.koko.sharing.IncomingLinks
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

@Serializable
data class NewExpenseRoute(val groupId: String) : NavKey

@Serializable
data class EditExpenseRoute(val groupId: String, val expenseId: String) : NavKey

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
      subclass(NewExpenseRoute::class)
      subclass(EditExpenseRoute::class)
    }
  }
}

/** The app's screens and the back stack between them, starting at the group list. */
@Composable
fun KokoNavDisplay() {
  val backStack = rememberNavBackStack(NavConfiguration, GroupsRoute)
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
  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    // The ViewModel store decorator scopes each screen's ViewModel to its entry, so it's cleared
    // when the entry is popped (a reopened New group starts empty).
    entryDecorators = listOf(
      rememberSaveableStateHolderNavEntryDecorator(),
      rememberViewModelStoreNavEntryDecorator(),
    ),
    entryProvider = entryProvider {
      entry<GroupsRoute> {
        GroupsScreen(
          onGroupClick = { backStack.add(GroupDetailRoute(it)) },
          onNewGroupClick = { backStack.add(NewGroupRoute()) },
          onTemplateClick = { backStack.add(NewGroupRoute(it)) },
        )
      }
      entry<NewGroupRoute> { route ->
        NewGroupScreen(
          template = route.template,
          onClose = { backStack.removeLastOrNull() },
          onCreated = { backStack.removeLastOrNull() },
        )
      }
      entry<GroupDetailRoute> { route ->
        GroupDetailScreen(
          groupId = route.groupId,
          onBack = { backStack.removeLastOrNull() },
          onEditClick = { backStack.add(EditGroupRoute(route.groupId)) },
          onAddExpenseClick = { backStack.add(NewExpenseRoute(route.groupId)) },
          onExpenseClick = { backStack.add(EditExpenseRoute(route.groupId, it)) },
        )
      }
      entry<JoinGroupRoute> { route ->
        JoinGroupScreen(
          groupId = route.groupId,
          inviteToken = route.inviteToken,
          onClose = { backStack.removeLastOrNull() },
          // The group takes its place, so going back from it doesn't join again.
          onJoined = {
            backStack.removeAll { it == route }
            backStack.add(GroupDetailRoute(route.groupId))
          },
        )
      }
      entry<NewExpenseRoute> { route ->
        NewExpenseScreen(
          groupId = route.groupId,
          onClose = { backStack.removeLastOrNull() },
          // Group detail observes the expenses and scrolls to the new one if it's the newest.
          onSaved = { backStack.removeLastOrNull() },
        )
      }
      entry<EditExpenseRoute> { route ->
        EditExpenseScreen(
          groupId = route.groupId,
          expenseId = route.expenseId,
          // Group detail observes the expenses, so it already shows the change.
          onClose = { backStack.removeLastOrNull() },
          onSaved = { backStack.removeLastOrNull() },
          onDeleted = { backStack.removeLastOrNull() },
        )
      }
      entry<EditGroupRoute> { route ->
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
    },
  )
}
