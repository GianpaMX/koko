package io.github.gianpamx.koko.groupform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_not_on_list
import koko.shared.generated.resources.ic_check
import koko.shared.generated.resources.ic_person_pin
import koko.shared.generated.resources.new_group_who_are_you
import koko.shared.generated.resources.new_group_who_are_you_body
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * A card asking which participant is the person using the app, with one chip per participant.
 * [title] and [body] differ between New group ("Who are you?") and Edit group ("You are").
 */
@Composable
internal fun MeSelector(
  title: String,
  body: String,
  participants: List<ParticipantItem>,
  onSelect: (key: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
          painter = painterResource(Res.drawable.ic_person_pin),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (participants.isNotEmpty()) {
        FlowRow(
          modifier = Modifier.padding(start = 36.dp).selectableGroup(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          participants.forEach { participant ->
            MeChip(participant, onClick = { onSelect(participant.key) })
          }
        }
      }
      if (participants.none { it.isMe }) {
        Text(
          text = stringResource(Res.string.group_form_not_on_list),
          modifier = Modifier.padding(start = 36.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MeChip(participant: ParticipantItem, onClick: () -> Unit) {
  FilterChip(
    selected = participant.isMe,
    onClick = onClick,
    label = { Text(participant.firstName) },
    leadingIcon = {
      if (participant.isMe) {
        Icon(
          painter = painterResource(Res.drawable.ic_check),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      } else {
        ParticipantAvatar(
          initials = participant.avatar.initials,
          containerColor = participant.avatar.containerColor,
          contentColor = participant.avatar.contentColor,
          size = 24.dp,
          borderWidth = 0.dp,
        )
      }
    },
  )
}

@Composable
private fun MeSelectorPreviewContent() {
  Surface {
    MeSelector(
      title = stringResource(Res.string.new_group_who_are_you),
      body = stringResource(Res.string.new_group_who_are_you_body),
      participants = listOf(
        ParticipantItem(1, "Ana López", "Ana", Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), isMe = true),
        ParticipantItem(2, "Luis Méndez", "Luis", Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)), isMe = false),
      ),
      onSelect = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview
@Composable
private fun MeSelectorLightPreview() {
  KokoTheme(darkTheme = false) { MeSelectorPreviewContent() }
}

@Preview
@Composable
private fun MeSelectorDarkPreview() {
  KokoTheme(darkTheme = true) { MeSelectorPreviewContent() }
}
