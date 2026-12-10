package io.github.gianpamx.koko.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * design/README.md's list-detail on expanded windows (GroupsWide): the group list with the group
 * selected on the back stack beside it. The group list entry lays out the whole page (top bar, list
 * and an outlined pane) and draws [LocalGroupDetailPane]'s detail in its pane.
 */
internal object GroupsListDetail {
  private object ListKey : NavMetadataKey<Boolean>
  private object DetailKey : NavMetadataKey<Boolean>

  /** Metadata for the group list's entry. */
  fun listPane(): Map<String, Any> = metadata { put(ListKey, true) }

  /** Metadata for a group's entry, which shows beside the list when it's right above it. */
  fun detailPane(): Map<String, Any> = metadata { put(DetailKey, true) }

  /** The list, with the detail right above it if there is one; anything else isn't this scene. */
  class Strategy<T : Any>(private val enabled: Boolean) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
      if (!enabled) return null
      val last = entries.last()
      if (ListKey in last.metadata) return ListDetailScene(list = last, detail = null, entries.dropLast(1))
      if (DetailKey !in last.metadata) return null
      val list = entries.getOrNull(entries.lastIndex - 1)?.takeIf { ListKey in it.metadata } ?: return null
      return ListDetailScene(list, detail = last, entries.dropLast(1))
    }
  }

  private data class ListDetailScene<T : Any>(
    val list: NavEntry<T>,
    val detail: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
  ) : Scene<T> {
    // The list's key with or without a detail, so picking another group swaps the pane's content
    // instead of transitioning the whole screen.
    override val key: Any = list.contentKey
    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)
    override val content: @Composable () -> Unit = {
      val pane = GroupDetailPaneSlot(
        content = detail?.let { entry ->
          { CompositionLocalProvider(LocalInGroupDetailPane provides true) { entry.Content() } }
        },
      )
      CompositionLocalProvider(LocalGroupDetailPane provides pane) { list.Content() }
    }
  }
}

/** What the list-detail scene puts in the group list's pane: the selected group, if any. */
internal class GroupDetailPaneSlot(val content: (@Composable () -> Unit)?)

/** Set for the group list's entry while it's laid out as list-detail; null otherwise. */
internal val LocalGroupDetailPane = staticCompositionLocalOf<GroupDetailPaneSlot?> { null }

/** True for a group's entry while it's in the list-detail pane, which has no back arrow. */
internal val LocalInGroupDetailPane = staticCompositionLocalOf { false }
