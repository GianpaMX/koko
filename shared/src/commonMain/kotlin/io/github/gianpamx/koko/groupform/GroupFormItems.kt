package io.github.gianpamx.koko.groupform

import io.github.gianpamx.koko.designsystem.component.Avatar
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** One tile of the group icon picker. [key] identifies it when it's picked. */
data class GroupIconOption(
  val key: String,
  val drawable: DrawableResource,
  val label: StringResource,
  val selected: Boolean,
)

/**
 * A participant being edited in the group form. [key] is local to the form; real ids are assigned
 * when the group is saved.
 */
data class ParticipantItem(
  val key: Int,
  val name: String,
  val firstName: String,
  val avatar: Avatar,
  val isMe: Boolean,
)
