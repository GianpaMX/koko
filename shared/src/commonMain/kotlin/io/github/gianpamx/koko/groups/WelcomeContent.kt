package io.github.gianpamx.koko.groups

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoLockup
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.newgroup.GroupTemplate
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.groups_join_confirm
import koko.shared.generated.resources.ic_link
import koko.shared.generated.resources.welcome_blank_group
import koko.shared.generated.resources.welcome_body
import koko.shared.generated.resources.welcome_join_body
import koko.shared.generated.resources.welcome_join_title
import koko.shared.generated.resources.welcome_starting_point
import koko.shared.generated.resources.welcome_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the group list shows while this device has no groups: the lockup, starting points that open
 * New group from a [GroupTemplate], a blank group, and joining a group from its link.
 */
@Composable
internal fun WelcomeContent(
  onTemplateClick: (GroupTemplate) -> Unit,
  onBlankGroupClick: () -> Unit,
  onJoinClick: () -> Unit,
) {
  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
      val minHeight = maxHeight
      // At least the window's height, so the join footer sits at the bottom, and scrolls when short.
      Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight).verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier = Modifier
            .widthIn(max = 480.dp)
            .heightIn(min = minHeight)
            .padding(start = 24.dp, top = 32.dp, end = 24.dp, bottom = 24.dp),
        ) {
          KokoLockup(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp, bottom = 24.dp))
          Text(
            text = stringResource(Res.string.welcome_title),
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            // 28/36 regular in the mockup: the theme's displaySmall size, at normal weight.
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(Res.string.welcome_body),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          StartingPoints(onTemplateClick, onBlankGroupClick, Modifier.padding(top = 28.dp))
          Spacer(Modifier.weight(1f))
          JoinFooter(onJoinClick, Modifier.padding(top = 24.dp))
        }
      }
    }
  }
}

@Composable
private fun StartingPoints(
  onTemplateClick: (GroupTemplate) -> Unit,
  onBlankGroupClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = stringResource(Res.string.welcome_starting_point),
        modifier = Modifier.weight(1f).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      // Shifted by its own padding so the label lines up with the cards' edge, as in the mockup.
      TextButton(onClick = onBlankGroupClick, modifier = Modifier.offset(x = 12.dp)) {
        Text(stringResource(Res.string.welcome_blank_group))
      }
    }
    GroupTemplate.entries.chunked(2).forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        row.forEach { template ->
          TemplateCard(template, onClick = { onTemplateClick(template) }, modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun TemplateCard(template: GroupTemplate, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val (tileColor, onTileColor) = templateColors(template)
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      IconTile(
        icon = painterResource(template.icon.drawable),
        containerColor = tileColor,
        contentColor = onTileColor,
        size = 40.dp,
        iconSize = 22.dp,
        cornerRadius = 12.dp,
      )
      Column {
        Text(stringResource(template.title), style = MaterialTheme.typography.titleMedium)
        Text(
          text = stringResource(template.hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Template tiles alternate container tones so neighbours differ, as group tiles do. */
@Composable
private fun templateColors(template: GroupTemplate): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
  when (template) {
    GroupTemplate.Trip -> primaryContainer to onPrimaryContainer
    GroupTemplate.Home, GroupTemplate.Event -> tertiaryContainer to onTertiaryContainer
    GroupTemplate.NightOut -> secondaryContainer to onSecondaryContainer
  }
}

@Composable
private fun JoinFooter(onJoinClick: () -> Unit, modifier: Modifier = Modifier) {
  Column(modifier) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
      modifier = Modifier.padding(top = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          text = stringResource(Res.string.welcome_join_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(Res.string.welcome_join_body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(onClick = onJoinClick) {
        Icon(painterResource(Res.drawable.ic_link), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Res.string.groups_join_confirm))
      }
    }
  }
}
