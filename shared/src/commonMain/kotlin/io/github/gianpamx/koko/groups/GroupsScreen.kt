package io.github.gianpamx.koko.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.designsystem.KokoLogo
import io.github.gianpamx.koko.newgroup.GroupTemplate
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.AvatarStack
import io.github.gianpamx.koko.designsystem.component.CurrencyBadge
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.SyncPendingIcon
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.SampleGroupSummaries
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_total_spent
import koko.shared.generated.resources.groups_join
import koko.shared.generated.resources.groups_join_body
import koko.shared.generated.resources.groups_join_cancel
import koko.shared.generated.resources.groups_join_confirm
import koko.shared.generated.resources.groups_join_invalid
import koko.shared.generated.resources.join_expired
import koko.shared.generated.resources.join_offline
import koko.shared.generated.resources.groups_join_link
import koko.shared.generated.resources.groups_new_group
import koko.shared.generated.resources.groups_title
import koko.shared.generated.resources.ic_group_add
import koko.shared.generated.resources.ic_link
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupsScreen(
  onGroupClick: (groupId: String) -> Unit = {},
  onNewGroupClick: () -> Unit = {},
  onTemplateClick: (GroupTemplate) -> Unit = {},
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
  GroupsScreen(
    state = state,
    onGroupClick = onGroupClick,
    onNewGroupClick = onNewGroupClick,
    onTemplateClick = onTemplateClick,
    onJoinClick = viewModel::onJoinClick,
    onJoinLinkChange = viewModel::onJoinLinkChange,
    onJoinConfirm = viewModel::onJoinConfirm,
    onJoinDismiss = viewModel::onJoinDismiss,
  )
}

@Composable
fun GroupsScreen(
  state: GroupsViewModel.State,
  onGroupClick: (groupId: String) -> Unit = {},
  onNewGroupClick: () -> Unit = {},
  onTemplateClick: (GroupTemplate) -> Unit = {},
  onJoinClick: () -> Unit = {},
  onJoinLinkChange: (link: String) -> Unit = {},
  onJoinConfirm: () -> Unit = {},
  onJoinDismiss: () -> Unit = {},
) {
  state.join?.let { JoinDialog(it, onJoinLinkChange, onJoinConfirm, onJoinDismiss) }
  if (state.showsWelcome) {
    WelcomeContent(onTemplateClick, onBlankGroupClick = onNewGroupClick, onJoinClick = onJoinClick)
    return
  }
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = { GroupsHeader(onJoinClick) },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onNewGroupClick,
        icon = { Icon(painterResource(Res.drawable.ic_group_add), contentDescription = null) },
        text = { Text(stringResource(Res.string.groups_new_group)) },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      // Bottom space so the last card can scroll clear of the FAB.
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      itemsIndexed(state.groups, key = { _, group -> group.id }) { index, group ->
        GroupCard(group, index, onClick = { onGroupClick(group.id) })
      }
    }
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
private fun GroupsHeader(onJoinClick: () -> Unit) {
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
      IconButton(onClick = onJoinClick) {
        Icon(
          painterResource(Res.drawable.ic_link),
          contentDescription = stringResource(Res.string.groups_join),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Text(
      text = stringResource(Res.string.groups_title),
      modifier = Modifier.padding(top = 4.dp, bottom = 20.dp).semantics { heading() },
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onSurface,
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

private val PreviewState = GroupsViewModel.State(SampleGroupSummaries.map { it.toGroupItem(CurrencyRepository()) })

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
