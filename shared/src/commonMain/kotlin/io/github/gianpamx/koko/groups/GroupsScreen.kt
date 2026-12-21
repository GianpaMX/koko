package io.github.gianpamx.koko.groups

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleGroupSummaries
import io.github.gianpamx.koko.designsystem.KokoLogo
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.WindowLayout
import io.github.gianpamx.koko.designsystem.component.AvatarStack
import io.github.gianpamx.koko.designsystem.component.CurrencyBadge
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.SyncPendingIcon
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.windowLayout
import io.github.gianpamx.koko.groupdetail.GroupDetailPreviewState
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.newgroup.GroupTemplate
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_total_spent
import koko.shared.generated.resources.groups_join
import koko.shared.generated.resources.groups_join_body
import koko.shared.generated.resources.groups_join_cancel
import koko.shared.generated.resources.groups_join_confirm
import koko.shared.generated.resources.groups_join_invalid
import koko.shared.generated.resources.groups_join_link
import koko.shared.generated.resources.groups_new_group
import koko.shared.generated.resources.groups_pick_group
import koko.shared.generated.resources.groups_title
import koko.shared.generated.resources.ic_group_add
import koko.shared.generated.resources.ic_link
import koko.shared.generated.resources.ic_settings
import koko.shared.generated.resources.join_expired
import koko.shared.generated.resources.join_offline
import koko.shared.generated.resources.participants_count
import koko.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupsScreen(
  detailPane: GroupDetailPane? = null,
  onGroupClick: (groupId: String) -> Unit = {},
  onNewGroupClick: () -> Unit = {},
  onTemplateClick: (GroupTemplate) -> Unit = {},
  onSettingsClick: () -> Unit = {},
) {
  val viewModel = koinViewModel<GroupsViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnGroupClick by rememberUpdatedState(onGroupClick)
  LaunchedEffect(state.joinedGroupId) {
    state.joinedGroupId?.let {
      viewModel.onJoinedGroupOpened()
      currentOnGroupClick(it)
    }
  }
  // List-detail always has a group selected in the design: the first one, the first time there's
  // none. Only once, so going back from it leaves the pane empty and another back leaves the app.
  var hasSelected by rememberSaveable { mutableStateOf(false) }
  val firstGroupId = state.groups.firstOrNull()?.id
  LaunchedEffect(detailPane != null, detailPane?.selectedGroupId, firstGroupId) {
    if (detailPane == null) return@LaunchedEffect
    if (detailPane.selectedGroupId != null) {
      hasSelected = true
    } else if (!hasSelected && firstGroupId != null) {
      hasSelected = true
      currentOnGroupClick(firstGroupId)
    }
  }
  GroupsScreen(
    state = state,
    detailPane = detailPane,
    onGroupClick = onGroupClick,
    onNewGroupClick = onNewGroupClick,
    onTemplateClick = onTemplateClick,
    onSettingsClick = onSettingsClick,
    onJoinClick = viewModel::onJoinClick,
    onJoinLinkChange = viewModel::onJoinLinkChange,
    onJoinConfirm = viewModel::onJoinConfirm,
    onJoinDismiss = viewModel::onJoinDismiss,
  )
}

@Composable
fun GroupsScreen(
  state: GroupsViewModel.State,
  detailPane: GroupDetailPane? = null,
  onGroupClick: (groupId: String) -> Unit = {},
  onNewGroupClick: () -> Unit = {},
  onTemplateClick: (GroupTemplate) -> Unit = {},
  onSettingsClick: () -> Unit = {},
  onJoinClick: () -> Unit = {},
  onJoinLinkChange: (link: String) -> Unit = {},
  onJoinConfirm: () -> Unit = {},
  onJoinDismiss: () -> Unit = {},
) {
  state.join?.let { JoinDialog(it, onJoinLinkChange, onJoinConfirm, onJoinDismiss) }
  if (state.showsWelcome(openGroupId = detailPane?.selectedGroupId)) {
    WelcomeContent(onTemplateClick, onBlankGroupClick = onNewGroupClick, onJoinClick = onJoinClick, onSettingsClick = onSettingsClick)
    return
  }
  if (detailPane != null) {
    ListDetailGroups(state.groups, detailPane, onGroupClick, onNewGroupClick, onJoinClick, onSettingsClick)
    return
  }
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val layout = windowLayout(maxWidth, maxHeight)
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.surface,
      // Phone landscape has no height to spare for the large title.
      topBar = { GroupsHeader(onJoinClick, onSettingsClick, showTitle = layout != WindowLayout.Landscape) },
      floatingActionButton = {
        ExtendedFloatingActionButton(
          onClick = onNewGroupClick,
          icon = { Icon(painterResource(Res.drawable.ic_group_add), contentDescription = null) },
          text = { Text(stringResource(Res.string.groups_new_group)) },
        )
      },
    ) { innerPadding ->
      LazyVerticalGrid(
        // Two columns from 600dp wide, and in phone landscape (design/README.md).
        columns = GridCells.Fixed(if (layout == WindowLayout.Phone) 1 else 2),
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        // Bottom space so the last cards can scroll clear of the FAB.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        itemsIndexed(state.groups, key = { _, group -> group.id }) { index, group ->
          GroupCard(group, index, onClick = { onGroupClick(group.id) })
        }
      }
    }
  }
}

/**
 * On wide windows the group list shares the screen with the selected group (KokoNavDisplay's
 * list-detail): which group that is, to highlight it, and what goes in its pane.
 */
class GroupDetailPane(val selectedGroupId: String?, val content: (@Composable () -> Unit)?)

/** GroupsWide.dc.html: a top bar over the list and an outlined pane with the selected group. */
@Composable
private fun ListDetailGroups(
  groups: List<GroupsViewModel.GroupItem>,
  pane: GroupDetailPane,
  onGroupClick: (groupId: String) -> Unit,
  onNewGroupClick: () -> Unit,
  onJoinClick: () -> Unit,
  onSettingsClick: () -> Unit,
) {
  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    // Taking the insets here also keeps the group in the pane from padding for them again.
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
      Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        KokoLogo()
        Spacer(Modifier.weight(1f))
        SettingsButton(onSettingsClick)
      }
      Row(
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        GroupListPane(
          groups = groups,
          selectedGroupId = pane.selectedGroupId,
          onGroupClick = onGroupClick,
          onNewGroupClick = onNewGroupClick,
          onJoinClick = onJoinClick,
          modifier = Modifier.width(340.dp).fillMaxHeight(),
        )
        val shape = RoundedCornerShape(24.dp)
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        ) {
          pane.content?.invoke() ?: NoGroupPicked()
        }
      }
    }
  }
}

@Composable
private fun GroupListPane(
  groups: List<GroupsViewModel.GroupItem>,
  selectedGroupId: String?,
  onGroupClick: (groupId: String) -> Unit,
  onNewGroupClick: () -> Unit,
  onJoinClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(Res.string.groups_title),
          modifier = Modifier.weight(1f).semantics { heading() },
          style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
        JoinButton(onJoinClick)
        Button(
          onClick = onNewGroupClick,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
          contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
        ) {
          Icon(painterResource(Res.drawable.ic_group_add), contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(Res.string.groups_new_group))
        }
      }
    }
    itemsIndexed(groups, key = { _, group -> group.id }) { index, group ->
      GroupRow(group, index, selected = group.id == selectedGroupId, onClick = { onGroupClick(group.id) })
    }
  }
}

/** A group in the list-detail list: tile, name, people and currency, and the total. */
@Composable
private fun GroupRow(group: GroupsViewModel.GroupItem, index: Int, selected: Boolean, onClick: () -> Unit) {
  val (tileColor, onTileColor) = tileColors(index)
  val colors = MaterialTheme.colorScheme
  Surface(
    selected = selected,
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) colors.secondaryContainer else Color.Transparent,
    contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconTile(
        icon = painterResource(group.icon),
        containerColor = tileColor,
        contentColor = onTileColor,
        size = 48.dp,
        iconSize = 26.dp,
        cornerRadius = 14.dp,
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = group.name,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (group.isPending) SyncPendingIcon()
        }
        val people = pluralStringResource(Res.plurals.participants_count, group.participants.size, group.participants.size)
        Text(
          text = "$people · ${group.currency}",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
          color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = group.totalSpent.format(),
        style = MaterialTheme.typography.titleSmall.copy(
          fontSize = 15.sp,
          lineHeight = 22.sp,
          fontWeight = FontWeight.SemiBold,
          fontFeatureSettings = "tnum",
        ),
      )
    }
  }
}

/** The pane with no group in it: after going back from the one that was. */
@Composable
private fun NoGroupPicked() {
  Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
    Text(
      text = stringResource(Res.string.groups_pick_group),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

/** Joins a group someone shared, from its link: for devices the link can't open the app on. */
@Composable
private fun JoinDialog(
  join: GroupsViewModel.Join,
  onLinkChange: (link: String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(painterResource(Res.drawable.ic_link), contentDescription = null) },
    title = { Text(stringResource(Res.string.groups_join)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(Res.string.groups_join_body))
        OutlinedTextField(
          value = join.link,
          onValueChange = onLinkChange,
          modifier = Modifier.fillMaxWidth(),
          label = { Text(stringResource(Res.string.groups_join_link)) },
          isError = join.error != null,
          supportingText = join.error?.let { error -> { Text(stringResource(error.message)) } },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
          keyboardActions = KeyboardActions(onGo = { onConfirm() }),
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirm, enabled = join.canJoin) {
        Text(stringResource(Res.string.groups_join_confirm))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(Res.string.groups_join_cancel))
      }
    },
  )
}

private val GroupsViewModel.JoinError.message
  get() = when (this) {
    GroupsViewModel.JoinError.InvalidLink -> Res.string.groups_join_invalid
    GroupsViewModel.JoinError.Expired -> Res.string.join_expired
    GroupsViewModel.JoinError.Offline -> Res.string.join_offline
  }

@Composable
private fun GroupsHeader(onJoinClick: () -> Unit, onSettingsClick: () -> Unit, showTitle: Boolean = true) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.statusBars)
      .padding(start = 16.dp, top = 8.dp, end = 4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(56.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      KokoLogo()
      Spacer(Modifier.weight(1f))
      JoinButton(onJoinClick)
      SettingsButton(onSettingsClick)
    }
    if (showTitle) {
      Text(
        text = stringResource(Res.string.groups_title),
        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

/** Opens "Join a group", for a link pasted from elsewhere. */
@Composable
private fun JoinButton(onJoinClick: () -> Unit) {
  IconButton(onClick = onJoinClick) {
    Icon(
      painterResource(Res.drawable.ic_link),
      contentDescription = stringResource(Res.string.groups_join),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/** Opens Settings. */
@Composable
internal fun SettingsButton(onSettingsClick: () -> Unit, modifier: Modifier = Modifier) {
  IconButton(onClick = onSettingsClick, modifier = modifier) {
    Icon(
      painterResource(Res.drawable.ic_settings),
      contentDescription = stringResource(Res.string.settings_title),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun GroupCard(group: GroupsViewModel.GroupItem, index: Int, onClick: () -> Unit) {
  val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
  val (tileColor, onTileColor) = tileColors(index)
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = cardColor,
  ) {
    Column(
      modifier = Modifier.clickable(onClick = onClick).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconTile(
          icon = painterResource(group.icon),
          containerColor = tileColor,
          contentColor = onTileColor,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = group.name,
              modifier = Modifier.weight(1f, fill = false),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (group.isPending) SyncPendingIcon()
          }
          Text(
            text = group.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AvatarStack(group.participants, borderColor = cardColor)
        CurrencyBadge(group.currency)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = stringResource(Res.string.group_total_spent),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = group.totalSpent.format(),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

/** Group icon tiles cycle through the three container tones so neighbours differ. */
@Composable
private fun tileColors(index: Int): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
  when (index % 3) {
    0 -> primaryContainer to onPrimaryContainer
    1 -> tertiaryContainer to onTertiaryContainer
    else -> secondaryContainer to onSecondaryContainer
  }
}

internal val PreviewState = GroupsViewModel.State(SampleGroupSummaries.map { it.toGroupItem(CurrencyRepository()) })

@Preview
@Composable
private fun GroupsScreenLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewState) }
}

@Preview
@Composable
private fun GroupsScreenDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewState) }
}

private val PreviewJoinState = PreviewState.copy(
  join = GroupsViewModel.Join("https://koko.web.app/join/nope/0ld", GroupsViewModel.JoinError.Expired),
)

@Preview
@Composable
private fun GroupsScreenJoinLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewJoinState) }
}

@Preview
@Composable
private fun GroupsScreenJoinDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewJoinState) }
}

private val PreviewWelcomeState = GroupsViewModel.State(isLoaded = true)

@Preview
@Composable
private fun GroupsScreenWelcomeLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewWelcomeState) }
}

@Preview
@Composable
private fun GroupsScreenWelcomeDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewWelcomeState) }
}

private val PreviewWelcomeJoinState = PreviewWelcomeState.copy(join = GroupsViewModel.Join())

@Preview
@Composable
private fun GroupsScreenWelcomeJoinLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewWelcomeJoinState) }
}

@Preview
@Composable
private fun GroupsScreenWelcomeJoinDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewWelcomeJoinState) }
}

// Welcome at design/README.md's other window sizes: phone landscape, tablet, tablet landscape.

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun GroupsScreenWelcomeLandscapeLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewWelcomeState) }
}

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun GroupsScreenWelcomeLandscapeDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewWelcomeState) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun GroupsScreenWelcomeTabletLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewWelcomeState) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun GroupsScreenWelcomeTabletDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewWelcomeState) }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenWelcomeWideLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewWelcomeState) }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenWelcomeWideDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewWelcomeState) }
}

// Two columns in phone landscape (no large title) and on tablets.

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun GroupsScreenLandscapeLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewState) }
}

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun GroupsScreenLandscapeDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewState) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun GroupsScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewState) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun GroupsScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewState) }
}

// List-detail on wide windows, with the first group in the pane, and with none picked.

private val PreviewDetailPane = GroupDetailPane(
  selectedGroupId = PreviewState.groups.first().id,
  content = { GroupDetailScreen(GroupDetailPreviewState, inPane = true) },
)

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenListDetailLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewState, detailPane = PreviewDetailPane) }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenListDetailDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewState, detailPane = PreviewDetailPane) }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenListDetailEmptyLightPreview() {
  KokoTheme(darkTheme = false) { GroupsScreen(PreviewState, detailPane = GroupDetailPane(null, null)) }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GroupsScreenListDetailEmptyDarkPreview() {
  KokoTheme(darkTheme = true) { GroupsScreen(PreviewState, detailPane = GroupDetailPane(null, null)) }
}

