package io.github.gianpamx.koko.groupform

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_add_participant
import koko.shared.generated.resources.group_form_add_participant_placeholder
import koko.shared.generated.resources.group_form_change_color
import koko.shared.generated.resources.group_form_participant_locked
import koko.shared.generated.resources.group_form_participants
import koko.shared.generated.resources.group_form_participants_hint
import koko.shared.generated.resources.group_form_remove_participant
import koko.shared.generated.resources.group_form_you
import koko.shared.generated.resources.ic_close
import koko.shared.generated.resources.ic_lock
import koko.shared.generated.resources.ic_person_add
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** "Participants" title with the hint about changing colors. */
@Composable
internal fun ParticipantsHeader(modifier: Modifier = Modifier) {
  Row(
    modifier = modifier.fillMaxWidth().padding(bottom = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(Res.string.group_form_participants),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = stringResource(Res.string.group_form_participants_hint),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/**
 * A participant: tapping the avatar cycles its color. [trailing] is the remove button, or (in Edit
 * group) a lock for participants that can't be removed.
 */
@Composable
internal fun ParticipantRow(
  participant: ParticipantItem,
  onCycleColor: () -> Unit,
  modifier: Modifier = Modifier,
  trailing: @Composable () -> Unit = {},
) {
  val changeColor = stringResource(Res.string.group_form_change_color, participant.name)
  Row(
    modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ParticipantAvatar(
      initials = participant.avatar.initials,
      containerColor = participant.avatar.containerColor,
      contentColor = participant.avatar.contentColor,
      size = 40.dp,
      borderWidth = 0.dp,
      modifier = Modifier
        .clip(CircleShape)
        .clickable(onClickLabel = changeColor, role = Role.Button, onClick = onCycleColor),
    )
    Row(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = participant.name,
        modifier = Modifier.weight(1f, fill = false),
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (participant.isMe) YouBadge()
    }
    trailing()
  }
}

/** The ✕ button that removes a participant. */
@Composable
internal fun RemoveParticipantButton(name: String, onClick: () -> Unit) {
  IconButton(onClick = onClick) {
    Icon(
      painter = painterResource(Res.drawable.ic_close),
      contentDescription = stringResource(Res.string.group_form_remove_participant, name),
      modifier = Modifier.size(20.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/** Stands where the ✕ would be, for a participant who has expenses and so can't be removed. */
@Composable
internal fun LockedParticipantIcon() {
  // Same 48dp slot as the IconButton it replaces, so names line up across rows.
  Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
    Icon(
      painter = painterResource(Res.drawable.ic_lock),
      contentDescription = stringResource(Res.string.group_form_participant_locked),
      modifier = Modifier.size(18.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun YouBadge() {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
  ) {
    Box(Modifier.height(20.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
      Text(stringResource(Res.string.group_form_you), style = MaterialTheme.typography.labelSmall)
    }
  }
}

/**
 * A name field with a live preview of the new participant's avatar, and a button that adds it.
 * The keyboard's Done action adds it too.
 */
@Composable
internal fun AddParticipantField(
  draftName: String,
  draftAvatar: Avatar,
  onDraftNameChange: (String) -> Unit,
  onAdd: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    // The outlined field reserves space above itself for its label; line the button up with the box.
    verticalAlignment = Alignment.Bottom,
  ) {
    OutlinedTextField(
      value = draftName,
      onValueChange = onDraftNameChange,
      modifier = Modifier.weight(1f),
      label = { Text(stringResource(Res.string.group_form_add_participant)) },
      placeholder = { Text(stringResource(Res.string.group_form_add_participant_placeholder)) },
      leadingIcon = {
        ParticipantAvatar(
          initials = draftAvatar.initials,
          containerColor = draftAvatar.containerColor,
          contentColor = draftAvatar.contentColor,
          size = 32.dp,
          borderWidth = 0.dp,
        )
      },
      singleLine = true,
      keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        imeAction = ImeAction.Done,
      ),
      keyboardActions = KeyboardActions(onDone = { onAdd() }),
    )
    val addLabel = stringResource(Res.string.group_form_add_participant)
    val typed = draftName.isNotBlank()
    Surface(
      onClick = onAdd,
      modifier = Modifier.size(56.dp),
      shape = RoundedCornerShape(16.dp),
      // Filled once a name is typed, so adding it reads as the next step.
      color = if (typed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
      contentColor = if (typed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(painterResource(Res.drawable.ic_person_add), contentDescription = addLabel)
      }
    }
  }
}

private val PreviewParticipants = listOf(
  ParticipantItem(
    key = 1,
    name = "Ana López",
    firstName = "Ana",
    avatar = Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)),
    isMe = true,
  ),
  ParticipantItem(
    key = 2,
    name = "Luis Méndez",
    firstName = "Luis",
    avatar = Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)),
    isMe = false,
    removable = false,
  ),
)

@Composable
private fun ParticipantListPreviewContent() {
  Surface {
    Column(Modifier.padding(16.dp)) {
      ParticipantsHeader()
      PreviewParticipants.forEach {
        ParticipantRow(it, onCycleColor = {}) {
          if (it.removable) RemoveParticipantButton(it.name, onClick = {}) else LockedParticipantIcon()
        }
      }
      AddParticipantField(
        draftName = "Sofía Ruiz",
        draftAvatar = Avatar("SR", Color(0xFFC4EED0), Color(0xFF0A3818)),
        onDraftNameChange = {},
        onAdd = {},
      )
    }
  }
}

@Preview
@Composable
private fun ParticipantListLightPreview() {
  KokoTheme(darkTheme = false) { ParticipantListPreviewContent() }
}

@Preview
@Composable
private fun ParticipantListDarkPreview() {
  KokoTheme(darkTheme = true) { ParticipantListPreviewContent() }
}
