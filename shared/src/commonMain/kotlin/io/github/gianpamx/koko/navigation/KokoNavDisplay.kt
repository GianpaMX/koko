package io.github.gianpamx.koko.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.newgroup.NewGroupScreen
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable
data object GroupsRoute : NavKey

@Serializable
data object NewGroupRoute : NavKey

/**
 * Non-JVM targets can't find [NavKey] subclasses by reflection, so the back stack needs every route
 * registered here to save and restore itself. Add new routes to this list.
 */
private val NavConfiguration = SavedStateConfiguration {
  serializersModule = SerializersModule {
    polymorphic(NavKey::class) {
      subclass(GroupsRoute::class)
      subclass(NewGroupRoute::class)
    }
  }
}

/** The app's screens and the back stack between them, starting at the group list. */
@Composable
fun KokoNavDisplay() {
  val backStack = rememberNavBackStack(NavConfiguration, GroupsRoute)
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
        GroupsScreen(onNewGroupClick = { backStack.add(NewGroupRoute) })
      }
      entry<NewGroupRoute> {
        NewGroupScreen(
          onClose = { backStack.removeLastOrNull() },
          onCreated = { backStack.removeLastOrNull() },
        )
      }
    },
  )
}
