package io.github.gianpamx.koko.groupform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A large preview of the chosen group icon above a row of every icon to choose from. */
@Composable
internal fun GroupIconPicker(
  selectedIcon: DrawableResource,
  icons: List<GroupIconOption>,
  onSelect: (key: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    IconTile(
      icon = painterResource(selectedIcon),
      size = 96.dp,
      iconSize = 48.dp,
      cornerRadius = 28.dp,
    )
    Row(
      modifier = Modifier.fillMaxWidth().selectableGroup(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      icons.forEach { option ->
        IconChoice(option, onClick = { onSelect(option.key) }, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun IconChoice(option: GroupIconOption, onClick: () -> Unit, modifier: Modifier) {
  val colors = MaterialTheme.colorScheme
  val label = stringResource(option.label)
  Box(
    modifier = modifier
      .height(40.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(if (option.selected) colors.primary else colors.surfaceContainerHigh)
      .selectable(selected = option.selected, role = Role.RadioButton, onClick = onClick)
      .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(option.drawable),
      contentDescription = null,
      modifier = Modifier.size(22.dp),
      tint = if (option.selected) colors.onPrimary else colors.onSurfaceVariant,
    )
  }
}

@Composable
private fun GroupIconPickerPreviewContent() {
  Surface {
    GroupIconPicker(
      selectedIcon = GroupIcon.Landscape.drawable,
      icons = GroupIcon.entries.map {
        GroupIconOption(it.name, it.drawable, it.label, it == GroupIcon.Landscape)
      },
      onSelect = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview
@Composable
private fun GroupIconPickerLightPreview() {
  KokoTheme(darkTheme = false) { GroupIconPickerPreviewContent() }
}

@Preview
@Composable
private fun GroupIconPickerDarkPreview() {
  KokoTheme(darkTheme = true) { GroupIconPickerPreviewContent() }
}
