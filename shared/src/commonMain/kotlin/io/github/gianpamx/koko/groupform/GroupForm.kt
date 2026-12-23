package io.github.gianpamx.koko.groupform

import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.initialsOf
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.contentColor
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label

/**
 * The raw group form shared by the New group and Edit group ViewModels. [GroupFormState] is derived
 * from it, so it holds only what the UI draws. Every edit returns a new copy.
 */
internal data class GroupForm(
  val icon: GroupIcon = GroupIcon.Landscape,
  val name: String = "",
  val description: String = "",
  val currency: Currency,
  val members: List<FormMember> = emptyList(),
  val nextKey: Int = members.maxOfOrNull { it.key + 1 } ?: 1,
  val draftName: String = "",
  val meKey: Int? = null,
  /** How many times Create/Save was tapped with something missing; from the first, it's marked. */
  val failedSubmits: Int = 0,
) {
  /** A name is filled in and someone is chosen as "me". */
  val isComplete: Boolean get() = name.isNotBlank() && meKey != null

  /** Index in [members] of "me", or -1 if nobody is chosen. */
  val meIndex: Int get() = members.indexOfFirst { it.key == meKey }

  fun withIcon(key: String) = copy(icon = GroupIcon.valueOf(key))

  /** Marks what's missing, after Create/Save was tapped with the form not [isComplete]. */
  fun withFailedSubmit() = copy(failedSubmits = failedSubmits + 1)

  /**
   * Adds the typed name as a participant with the next color. A blank name is ignored. While
   * nobody is "me", the one added is: people are asked to add themselves first.
   */
  fun withDraftAdded(): GroupForm {
    val name = draftName.trim()
    if (name.isEmpty()) return this
    return copy(
      members = members + FormMember(nextKey, id = null, name, nextColor(members.size)),
      nextKey = nextKey + 1,
      draftName = "",
      meKey = meKey ?: nextKey,
    )
  }

  /**
   * Removes a participant unless it's [FormMember.locked]. Removing whoever was "me" means nobody
   * is "me" until another one is picked.
   */
  fun withoutMember(key: Int): GroupForm {
    if (members.any { it.key == key && it.locked }) return this
    return copy(
      members = members.filterNot { it.key == key },
      meKey = meKey.takeUnless { it == key },
    )
  }

  /** Moves the participant's avatar to the next color, wrapping around after the last. */
  fun withColorCycled(key: Int) = copy(
    members = members.map { if (it.key == key) it.copy(color = nextColor(it.color.ordinal + 1)) else it },
  )

  fun toState(currencies: List<Currency>) = GroupFormState(
    icons = GroupIcon.entries.map { GroupIconOption(it.name, it.drawable, it.label, selected = it == icon) },
    selectedIcon = icon.drawable,
    name = name,
    description = description,
    currencies = currencies,
    selectedCurrency = currency,
    participants = members.map {
      ParticipantItem(
        key = it.key,
        name = it.name,
        firstName = it.name.substringBefore(' '),
        avatar = avatar(it.name, it.color),
        isMe = it.key == meKey,
        removable = !it.locked,
      )
    },
    draftName = draftName,
    draftAvatar = avatar(draftName, nextColor(members.size)),
    nameMissing = failedSubmits > 0 && name.isBlank(),
    meMissing = failedSubmits > 0 && meKey == null,
    failedSubmits = failedSubmits,
  )
}

/**
 * A participant in the form. [key] identifies it within the form; [id] is its stored id, or null
 * if it was added in this form. A [locked] participant has expenses and can't be removed.
 */
internal data class FormMember(
  val key: Int,
  val id: String?,
  val name: String,
  val color: AvatarColor,
  val locked: Boolean = false,
)

private fun nextColor(index: Int) = AvatarColor.entries[index % AvatarColor.entries.size]

private fun avatar(name: String, color: AvatarColor) =
  Avatar(initialsOf(name), color.containerColor, color.contentColor)
