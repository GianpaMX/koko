package io.github.gianpamx.koko.groupform

import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.designsystem.component.Avatar
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Everything the group form (New group and Edit group) draws. */
data class GroupFormState(
  val icons: List<GroupIconOption>,
  val selectedIcon: DrawableResource,
  val name: String,
  val description: String,
  val currencies: List<Currency>,
  val selectedCurrency: Currency,
  val participants: List<ParticipantItem>,
  val draftName: String,
  /** Preview of the participant being typed: its initials and the color it will get. */
  val draftAvatar: Avatar,
  /** Create/Save was tapped without a name. */
  val nameMissing: Boolean = false,
  /** Create/Save was tapped with nobody chosen as "me". */
  val meMissing: Boolean = false,
  /** Goes up on every such tap, so the form can bring what's missing into view each time. */
  val failedSubmits: Int = 0,
)

/** The group form's events, so the screens can pass them on as one value. */
data class GroupFormCallbacks(
  val onIconSelect: (key: String) -> Unit = {},
  val onNameChange: (String) -> Unit = {},
  val onDescriptionChange: (String) -> Unit = {},
  val onCurrencySelect: (code: String) -> Unit = {},
  val onCycleColor: (key: Int) -> Unit = {},
  val onRemoveParticipant: (key: Int) -> Unit = {},
  val onDraftNameChange: (String) -> Unit = {},
  val onAddParticipant: () -> Unit = {},
  val onMeSelect: (key: Int) -> Unit = {},
)

/** One tile of the group icon picker. [key] identifies it when it's picked. */
data class GroupIconOption(
  val key: String,
  val drawable: DrawableResource,
  val label: StringResource,
  val selected: Boolean,
)

/**
 * A participant being edited in the group form. [key] is local to the form; real ids are assigned
 * when the group is saved. A participant who already has expenses isn't [removable].
 */
data class ParticipantItem(
  val key: Int,
  val name: String,
  val firstName: String,
  val avatar: Avatar,
  val isMe: Boolean,
  val removable: Boolean = true,
)
