package io.github.gianpamx.koko.groups

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gianpamx.koko.designsystem.KokoLockup
import io.github.gianpamx.koko.designsystem.LockupSize
import io.github.gianpamx.koko.designsystem.WindowLayout
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.windowLayout
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.newgroup.GroupTemplate
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.groups_join_confirm
import koko.shared.generated.resources.ic_add
import koko.shared.generated.resources.ic_link
import koko.shared.generated.resources.welcome_blank_group
import koko.shared.generated.resources.welcome_body
import koko.shared.generated.resources.welcome_get_started
import koko.shared.generated.resources.welcome_get_started_body
import koko.shared.generated.resources.welcome_join_body
import koko.shared.generated.resources.welcome_join_title
import koko.shared.generated.resources.welcome_starting_point
import koko.shared.generated.resources.welcome_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the group list shows while this device has no groups: the lockup, starting points that open
 * New group from a [GroupTemplate], a blank group, and joining a group from its link. Laid out for
 * the window as design/README.md's "Adaptive layouts" says: Welcome (phone), WelcomeL (phone
 * landscape), WelcomeTablet and WelcomeWide.
 */
@Composable
internal fun WelcomeContent(
  onTemplateClick: (GroupTemplate) -> Unit,
  onBlankGroupClick: () -> Unit,
  onJoinClick: () -> Unit,
  onSettingsClick: () -> Unit = {},
) {
  val actions = WelcomeActions(onTemplateClick, onBlankGroupClick, onJoinClick)
  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
      val height = maxHeight
      when (windowLayout(maxWidth, maxHeight)) {
        WindowLayout.Phone -> PhoneWelcome(height, actions)
        WindowLayout.Landscape -> LandscapeWelcome(height, actions)
        WindowLayout.Tablet -> TabletWelcome(height, actions)
        WindowLayout.Wide -> WideWelcome(height, actions)
      }
      SettingsButton(onSettingsClick, Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
  }
}

private class WelcomeActions(
  val onTemplateClick: (GroupTemplate) -> Unit,
  val onBlankGroupClick: () -> Unit,
  val onJoinClick: () -> Unit,
)

/** Welcome.dc.html: one column, the join footer at the bottom. */
@Composable
private fun PhoneWelcome(height: Dp, actions: WelcomeActions) {
  ScrollingPage(height, verticalArrangement = Arrangement.Top) {
    Column(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .heightIn(min = height)
        .padding(start = 24.dp, top = 32.dp, end = 24.dp, bottom = 24.dp),
    ) {
      KokoLockup(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp, bottom = 24.dp))
      Intro(
        headline = MaterialTheme.typography.displaySmall.regular(), // 28/36
        body = MaterialTheme.typography.bodyLarge, // 16/24
        gap = 12.dp,
      )
      Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StartingPointsHeader(MaterialTheme.typography.titleMedium, actions.onBlankGroupClick)
        TemplateGrid(TemplateCardStyle.Phone, columns = 2, gap = 12.dp, actions.onTemplateClick)
      }
      Spacer(Modifier.weight(1f))
      DividedJoin(actions.onJoinClick, compact = false, Modifier.padding(top = 24.dp))
    }
  }
}

/** WelcomeL.dc.html: only 390dp of height, so the brand and the actions go side by side. */
@Composable
private fun LandscapeWelcome(height: Dp, actions: WelcomeActions) {
  ScrollingPage(height) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(40.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        KokoLockup(Modifier.padding(bottom = 20.dp), size = LockupSize.Landscape)
        Intro(
          headline = MaterialTheme.typography.headlineMedium.regular(), // 24/32
          body = MaterialTheme.typography.bodyMedium, // 14/20
          gap = 8.dp,
        )
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StartingPointsHeader(MaterialTheme.typography.titleMedium, actions.onBlankGroupClick)
        TemplateGrid(TemplateCardStyle.Landscape, columns = 2, gap = 10.dp, actions.onTemplateClick)
        DividedJoin(actions.onJoinClick, compact = true, Modifier.padding(top = 6.dp))
      }
    }
  }
}

/** WelcomeTablet.dc.html: one centered column, the starting points four across. */
@Composable
private fun TabletWelcome(height: Dp, actions: WelcomeActions) {
  ScrollingPage(height) {
    Column(Modifier.widthIn(max = 560.dp).padding(horizontal = 40.dp, vertical = 48.dp)) {
      KokoLockup(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 40.dp), size = LockupSize.Tablet)
      Intro(
        headline = MaterialTheme.typography.displayLarge.regular(), // 36/44
        body = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        gap = 12.dp,
      )
      Column(Modifier.padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StartingPointsHeader(
          MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
          actions.onBlankGroupClick,
        )
        TemplateGrid(TemplateCardStyle.Tablet, columns = 4, gap = 12.dp, actions.onTemplateClick)
      }
      JoinCard(actions.onJoinClick, Modifier.padding(top = 40.dp))
    }
  }
}

/** WelcomeWide.dc.html: a brand panel beside a "Get started" panel. */
@Composable
private fun WideWelcome(height: Dp, actions: WelcomeActions) {
  Row(Modifier.fillMaxSize()) {
    Box(
      modifier = Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
      ScrollingPage(height) {
        Column(
          modifier = Modifier.padding(horizontal = 32.dp, vertical = 48.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          KokoLockup(Modifier.padding(bottom = 40.dp), size = LockupSize.Wide)
          Intro(
            headline = MaterialTheme.typography.displayLarge.regular().copy(fontSize = 40.sp, lineHeight = 48.sp),
            body = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
            gap = 12.dp,
            headlineMaxWidth = 480.dp,
            bodyMaxWidth = 440.dp,
          )
        }
      }
    }
    Box(Modifier.weight(1f).fillMaxHeight()) {
      ScrollingPage(height) {
        Column(
          modifier = Modifier.widthIn(max = 584.dp).padding(horizontal = 32.dp, vertical = 48.dp),
          verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(Res.string.welcome_get_started),
              modifier = Modifier.semantics { heading() },
              style = MaterialTheme.typography.displaySmall.regular(), // 28/36
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(Res.string.welcome_get_started_body),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          TemplateGrid(TemplateCardStyle.Wide, columns = 2, gap = 12.dp, actions.onTemplateClick)
          OutlinedButton(onClick = actions.onBlankGroupClick, contentPadding = PaddingValues(start = 16.dp, end = 20.dp)) {
            Icon(painterResource(Res.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(Res.string.welcome_blank_group))
          }
          WideJoin(actions.onJoinClick)
        }
      }
    }
  }
}

/**
 * At least [height] tall with its content centered (or arranged by [verticalArrangement]), and
 * scrolling once the content is taller than that.
 */
@Composable
private fun ScrollingPage(
  height: Dp,
  verticalArrangement: Arrangement.Vertical = Arrangement.Center,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = height),
    verticalArrangement = verticalArrangement,
    horizontalAlignment = Alignment.CenterHorizontally,
    content = content,
  )
}

@Composable
private fun Intro(
  headline: TextStyle,
  body: TextStyle,
  gap: Dp,
  headlineMaxWidth: Dp = Dp.Unspecified,
  bodyMaxWidth: Dp = Dp.Unspecified,
) {
  Text(
    text = stringResource(Res.string.welcome_title),
    modifier = Modifier.widthIn(max = headlineMaxWidth).fillMaxWidth().semantics { heading() },
    style = headline,
    color = MaterialTheme.colorScheme.onSurface,
    textAlign = TextAlign.Center,
  )
  Text(
    text = stringResource(Res.string.welcome_body),
    modifier = Modifier.widthIn(max = bodyMaxWidth).fillMaxWidth().padding(top = gap),
    style = body,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
}

/** The mockups' headlines are regular weight; the theme's display and headline styles are bolder. */
private fun TextStyle.regular() = copy(fontWeight = FontWeight.Normal)

@Composable
private fun StartingPointsHeader(titleStyle: TextStyle, onBlankGroupClick: () -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = stringResource(Res.string.welcome_starting_point),
      modifier = Modifier.weight(1f).semantics { heading() },
      style = titleStyle,
      color = MaterialTheme.colorScheme.onSurface,
    )
    // Shifted by its own padding so the label lines up with the cards' edge, as in the mockups.
    TextButton(onClick = onBlankGroupClick, modifier = Modifier.offset(x = 12.dp)) {
      Text(stringResource(Res.string.welcome_blank_group))
    }
  }
}

@Composable
private fun TemplateGrid(
  style: TemplateCardStyle,
  columns: Int,
  gap: Dp,
  onTemplateClick: (GroupTemplate) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    GroupTemplate.entries.chunked(columns).forEach { row ->
      // Cards in a row share the tallest one's height, e.g. when a hint wraps.
      Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
        row.forEach { template ->
          TemplateCard(template, style, onClick = { onTemplateClick(template) }, Modifier.weight(1f).fillMaxHeight())
        }
      }
    }
  }
}

/** How a starting point's card is laid out and sized at each window size. */
private enum class TemplateCardStyle(
  val shape: Shape,
  val tile: Dp,
  val tileCorner: Dp,
  val icon: Dp,
  val padding: PaddingValues,
  val corner: Dp,
  val minHeight: Dp,
  val gap: Dp,
  val titleSize: TextUnit,
  val titleLineHeight: TextUnit,
  val hintSize: TextUnit,
  val hintLineHeight: TextUnit,
) {
  Phone(Shape.Stacked, 40.dp, 12.dp, 22.dp, PaddingValues(14.dp), 16.dp, 0.dp, 10.dp, 16.sp, 22.sp, 12.sp, 16.sp),
  Landscape(Shape.Side, 36.dp, 10.dp, 20.dp, PaddingValues(12.dp, 10.dp), 16.dp, 60.dp, 10.dp, 15.sp, 20.sp, 12.sp, 16.sp),
  Tablet(Shape.Centered, 48.dp, 14.dp, 26.dp, PaddingValues(12.dp, 16.dp), 20.dp, 0.dp, 12.dp, 16.sp, 22.sp, 12.sp, 16.sp),
  Wide(Shape.Side, 48.dp, 14.dp, 26.dp, PaddingValues(16.dp), 20.dp, 84.dp, 14.dp, 16.sp, 22.sp, 13.sp, 18.sp),
  ;

  /** Stacked: tile above the text. Side: tile beside it. Centered: stacked and centered. */
  enum class Shape { Stacked, Side, Centered }
}

@Composable
private fun TemplateCard(
  template: GroupTemplate,
  style: TemplateCardStyle,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (tileColor, onTileColor) = templateColors(template)
  Surface(
    onClick = onClick,
    modifier = modifier.heightIn(min = style.minHeight),
    shape = RoundedCornerShape(style.corner),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    val tile = @Composable {
      IconTile(
        icon = painterResource(template.icon.drawable),
        containerColor = tileColor,
        contentColor = onTileColor,
        size = style.tile,
        iconSize = style.icon,
        cornerRadius = style.tileCorner,
      )
    }
    val centered = style.shape == TemplateCardStyle.Shape.Centered
    val text = @Composable {
      Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
        Text(
          text = stringResource(template.title),
          style = MaterialTheme.typography.titleMedium.copy(fontSize = style.titleSize, lineHeight = style.titleLineHeight),
          textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Text(
          text = stringResource(template.hint),
          style = MaterialTheme.typography.bodySmall.copy(fontSize = style.hintSize, lineHeight = style.hintLineHeight),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
      }
    }
    when (style.shape) {
      TemplateCardStyle.Shape.Side -> Row(
        modifier = Modifier.padding(style.padding),
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tile()
        text()
      }
      TemplateCardStyle.Shape.Stacked, TemplateCardStyle.Shape.Centered -> Column(
        modifier = Modifier.padding(style.padding),
        verticalArrangement = Arrangement.spacedBy(style.gap),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
      ) {
        tile()
        text()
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

/** Phone and phone landscape: a divider above the question and an outlined "Join" with the link icon. */
@Composable
private fun DividedJoin(onJoinClick: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
  Column(modifier) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
      modifier = Modifier.padding(top = if (compact) 10.dp else 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      JoinText(MaterialTheme.typography.titleSmall, MaterialTheme.typography.bodySmall, Modifier.weight(1f))
      OutlinedButton(onClick = onJoinClick, contentPadding = PaddingValues(start = 12.dp, end = 16.dp)) {
        Icon(painterResource(Res.drawable.ic_link), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Res.string.groups_join_confirm))
      }
    }
  }
}

/** Tablet: the question in an outlined card with the link icon in front. */
@Composable
private fun JoinCard(onJoinClick: () -> Unit, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    LargeJoinRow(onJoinClick, Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
  }
}

/** Wide: a divider above the link icon, the question and "Join". */
@Composable
private fun WideJoin(onJoinClick: () -> Unit) {
  Column {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    LargeJoinRow(onJoinClick, Modifier.padding(top = 20.dp))
  }
}

@Composable
private fun LargeJoinRow(onJoinClick: () -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painterResource(Res.drawable.ic_link),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    JoinText(MaterialTheme.typography.titleMedium, MaterialTheme.typography.bodyMedium, Modifier.weight(1f))
    OutlinedButton(onClick = onJoinClick, contentPadding = PaddingValues(horizontal = 20.dp)) {
      Text(stringResource(Res.string.groups_join_confirm))
    }
  }
}

@Composable
private fun JoinText(titleStyle: TextStyle, bodyStyle: TextStyle, modifier: Modifier = Modifier) {
  Column(modifier) {
    Text(
      text = stringResource(Res.string.welcome_join_title),
      style = titleStyle,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = stringResource(Res.string.welcome_join_body),
      style = bodyStyle,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
