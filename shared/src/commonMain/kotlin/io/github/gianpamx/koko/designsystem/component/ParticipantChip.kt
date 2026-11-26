package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.painterResource

/** A participant to pick, by first name: their avatar, or a check once [selected]. */
@Composable
fun ParticipantChip(
  firstName: String,
  avatar: Avatar,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    label = { Text(firstName) },
    leadingIcon = {
      if (selected) {
        Icon(
          painter = painterResource(Res.drawable.ic_check),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      } else {
        ParticipantAvatar(
          initials = avatar.initials,
          containerColor = avatar.containerColor,
          contentColor = avatar.contentColor,
          size = 24.dp,
          borderWidth = 0.dp,
        )
      }
    },
  )
}

@Composable
private fun ParticipantChipPreviewContent() {
  Surface {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      ParticipantChip("Ana", Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), selected = true, onClick = {})
      ParticipantChip("Luis", Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)), selected = false, onClick = {})
    }
  }
}

@Preview
@Composable
private fun ParticipantChipLightPreview() {
  KokoTheme(darkTheme = false) { ParticipantChipPreviewContent() }
}

@Preview
@Composable
private fun ParticipantChipDarkPreview() {
  KokoTheme(darkTheme = true) { ParticipantChipPreviewContent() }
}
