package io.github.gianpamx.koko.editgroup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.ConfirmDeleteDialog
import io.github.gianpamx.koko.designsystem.component.FormTopBar
import io.github.gianpamx.koko.designsystem.component.FormTopBarMaxWidth
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.groupform.GroupFormCallbacks
import io.github.gianpamx.koko.groupform.GroupFormContent
import io.github.gianpamx.koko.groupform.GroupFormState
import io.github.gianpamx.koko.groupform.GroupIconOption
import io.github.gianpamx.koko.groupform.ParticipantItem
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.edit_group_access
import koko.shared.generated.resources.edit_group_access_body
import koko.shared.generated.resources.edit_group_access_cancel
import koko.shared.generated.resources.edit_group_access_remove
import koko.shared.generated.resources.edit_group_access_remove_body
import koko.shared.generated.resources.edit_group_access_remove_confirm
import koko.shared.generated.resources.edit_group_access_remove_someone
import koko.shared.generated.resources.edit_group_access_remove_title
import koko.shared.generated.resources.edit_group_access_unknown
import koko.shared.generated.resources.edit_group_access_you
import koko.shared.generated.resources.edit_group_delete
import koko.shared.generated.resources.edit_group_delete_body
import koko.shared.generated.resources.edit_group_delete_cancel
import koko.shared.generated.resources.edit_group_delete_confirm
import koko.shared.generated.resources.edit_group_delete_title
import koko.shared.generated.resources.edit_group_locked_note
import koko.shared.generated.resources.edit_group_reset_body
import koko.shared.generated.resources.edit_group_reset_confirm
import koko.shared.generated.resources.edit_group_reset_done
import koko.shared.generated.resources.edit_group_reset_link
import koko.shared.generated.resources.edit_group_reset_title
import koko.shared.generated.resources.edit_group_save
import koko.shared.generated.resources.edit_group_title
import koko.shared.generated.resources.edit_group_you_are
import koko.shared.generated.resources.edit_group_you_are_body
import koko.shared.generated.resources.ic_delete
import koko.shared.generated.resources.ic_do_not_disturb_on
import koko.shared.generated.resources.ic_link
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EditGroupScreen(
  groupId: String,
  onClose: () -> Unit = {},
  onSaved: () -> Unit = {},
  onDeleted: () -> Unit = {},
) {
  val viewModel = koinViewModel<EditGroupViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnClose by rememberUpdatedState(onClose)
  val currentOnSaved by rememberUpdatedState(onSaved)
  val currentOnDeleted by rememberUpdatedState(onDeleted)
  LaunchedEffect(state.result) {
    when (state.result) {
      EditGroupViewModel.Result.Saved -> currentOnSaved()
      EditGroupViewModel.Result.Deleted -> currentOnDeleted()
      EditGroupViewModel.Result.NotFound -> currentOnClose()
      null -> Unit
    }
  }
  val accessCallbacks = remember(viewModel) {
    AccessCallbacks(
      onRemoveClick = viewModel::onRemoveMemberClick,
      onRemoveDismiss = viewModel::onRemoveMemberDismiss,
      onRemoveConfirm = viewModel::onRemoveMemberConfirm,
      onResetClick = viewModel::onResetLinkClick,
      onResetDismiss = viewModel::onResetLinkDismiss,
      onResetConfirm = viewModel::onResetLinkConfirm,
    )
  }
  val callbacks = remember(viewModel) {
    GroupFormCallbacks(
      onIconSelect = viewModel::onIconSelect,
      onNameChange = viewModel::onNameChange,
      onDescriptionChange = viewModel::onDescriptionChange,
      onCurrencySelect = viewModel::onCurrencySelect,
      onCycleColor = viewModel::onCycleColor,
      onRemoveParticipant = viewModel::onRemoveParticipant,
      onDraftNameChange = viewModel::onDraftNameChange,
      onAddParticipant = viewModel::onAddParticipant,
      onMeSelect = viewModel::onMeSelect,
    )
  }
  EditGroupScreen(
    state = state,
    callbacks = callbacks,
    onClose = onClose,
    onSave = viewModel::onSave,
    onDeleteClick = viewModel::onDeleteClick,
    onDeleteDismiss = viewModel::onDeleteDismiss,
    onDeleteConfirm = viewModel::onDeleteConfirm,
    accessCallbacks = accessCallbacks,
  )
}

/** What the owner's "People with access" section does. */
data class AccessCallbacks(
  val onRemoveClick: (uid: String) -> Unit = {},
  val onRemoveDismiss: () -> Unit = {},
  val onRemoveConfirm: () -> Unit = {},
  val onResetClick: () -> Unit = {},
  val onResetDismiss: () -> Unit = {},
  val onResetConfirm: () -> Unit = {},
)

@Composable
fun EditGroupScreen(
  state: EditGroupViewModel.State,
  callbacks: GroupFormCallbacks = GroupFormCallbacks(),
  onClose: () -> Unit = {},
  onSave: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
  onDeleteDismiss: () -> Unit = {},
  onDeleteConfirm: () -> Unit = {},
  accessCallbacks: AccessCallbacks = AccessCallbacks(),
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      FormTopBar(
        title = stringResource(Res.string.edit_group_title),
        actionLabel = stringResource(Res.string.edit_group_save),
        actionEnabled = state.canSave,
        maxContentWidth = FormTopBarMaxWidth,
        onClose = onClose,
        onAction = onSave,
      )
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val form = state.form ?: return@Scaffold
    GroupFormContent(
      state = form,
      callbacks = callbacks,
      participantsFootnote = stringResource(Res.string.edit_group_locked_note),
      meTitle = stringResource(Res.string.edit_group_you_are),
      meBody = stringResource(Res.string.edit_group_you_are_body),
      modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        state.access?.let { AccessSection(it, accessCallbacks) }
        DeleteGroupButton(onClick = onDeleteClick)
      }
    }
  }
  state.access?.memberToRemove?.let { member ->
    ConfirmDeleteDialog(
      title = stringResource(
        Res.string.edit_group_access_remove_title,
        member.name ?: stringResource(Res.string.edit_group_access_remove_someone),
      ),
      body = stringResource(Res.string.edit_group_access_remove_body),
      confirmLabel = stringResource(Res.string.edit_group_access_remove_confirm),
      dismissLabel = stringResource(Res.string.edit_group_access_cancel),
      onConfirm = accessCallbacks.onRemoveConfirm,
      onDismiss = accessCallbacks.onRemoveDismiss,
    )
  }
  if (state.access?.isResetDialogVisible == true) {
    AlertDialog(
      onDismissRequest = accessCallbacks.onResetDismiss,
      icon = { Icon(painterResource(Res.drawable.ic_link), contentDescription = null) },
      title = { Text(stringResource(Res.string.edit_group_reset_title)) },
      text = { Text(stringResource(Res.string.edit_group_reset_body)) },
      confirmButton = {
        TextButton(onClick = accessCallbacks.onResetConfirm) { Text(stringResource(Res.string.edit_group_reset_confirm)) }
      },
      dismissButton = {
        TextButton(onClick = accessCallbacks.onResetDismiss) { Text(stringResource(Res.string.edit_group_access_cancel)) }
      },
    )
  }
  if (state.isDeleteDialogVisible) {
    ConfirmDeleteDialog(
      title = stringResource(Res.string.edit_group_delete_title, state.groupName),
      body = stringResource(Res.string.edit_group_delete_body),
      confirmLabel = stringResource(Res.string.edit_group_delete_confirm),
      dismissLabel = stringResource(Res.string.edit_group_delete_cancel),
      onConfirm = onDeleteConfirm,
      onDismiss = onDeleteDismiss,
    )
  }
}

/** The owner's list of who has access to the group, with a way to take it away, and the link reset. */
@Composable
private fun AccessSection(access: EditGroupViewModel.Access, callbacks: AccessCallbacks) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = stringResource(Res.string.edit_group_access),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = stringResource(Res.string.edit_group_access_body),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    access.members.forEach { member ->
      Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val avatar = member.avatar
        if (avatar != null) {
          ParticipantAvatar(avatar.initials, avatar.containerColor, avatar.contentColor, size = 32.dp, borderWidth = 0.dp)
        } else {
          ParticipantAvatar(
            initials = "?",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 32.dp,
            borderWidth = 0.dp,
          )
        }
        val name = member.name
        Text(
          text = when {
            name == null -> stringResource(Res.string.edit_group_access_unknown)
            member.isMe -> stringResource(Res.string.edit_group_access_you, name)
            else -> name
          },
          style = MaterialTheme.typography.bodyLarge,
          color = if (name == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (!member.isMe) {
          IconButton(onClick = { callbacks.onRemoveClick(member.uid) }) {
            Icon(
              painter = painterResource(Res.drawable.ic_do_not_disturb_on),
              contentDescription = stringResource(Res.string.edit_group_access_remove),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
    OutlinedButton(
      onClick = callbacks.onResetClick,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
      Icon(
        painter = painterResource(Res.drawable.ic_link),
        contentDescription = null,
        modifier = Modifier.size(ButtonDefaults.IconSize),
      )
      Text(
        text = stringResource(Res.string.edit_group_reset_link),
        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
      )
    }
    if (access.wasReset) {
      Text(
        text = stringResource(Res.string.edit_group_reset_done),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun DeleteGroupButton(onClick: () -> Unit) {
  OutlinedButton(
    onClick = onClick,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
  ) {
    Icon(
      painter = painterResource(Res.drawable.ic_delete),
      contentDescription = null,
      modifier = Modifier.size(ButtonDefaults.IconSize),
    )
    Text(
      text = stringResource(Res.string.edit_group_delete),
      modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
    )
  }
}

private fun previewState(
  isDeleteDialogVisible: Boolean = false,
  access: EditGroupViewModel.Access? = null,
): EditGroupViewModel.State {
  val currencies = CurrencyRepository()
  fun participant(key: Int, name: String, initials: String, container: Long, content: Long, isMe: Boolean = false) =
    ParticipantItem(
      key = key,
      name = name,
      firstName = name.substringBefore(' '),
      avatar = Avatar(initials, Color(container), Color(content)),
      isMe = isMe,
      removable = false,
    )
  return EditGroupViewModel.State(
    form = GroupFormState(
      icons = GroupIcon.entries.map {
        GroupIconOption(it.name, it.drawable, it.label, selected = it == GroupIcon.Landscape)
      },
      selectedIcon = GroupIcon.Landscape.drawable,
      name = "Oaxaca road trip",
      description = "Long weekend in the valley · mezcal, ruins, tlayudas",
      currencies = currencies.currencies,
      selectedCurrency = currencies.default,
      participants = listOf(
        participant(1, "Ana López", "AL", 0xFFFFD8E4, 0xFF3E001D),
        participant(2, "Luis Méndez", "LM", 0xFFD3E3FD, 0xFF041E49, isMe = true),
        participant(3, "Sofía Ruiz", "SR", 0xFFC4EED0, 0xFF0A3818),
        participant(4, "Diego Paredes", "DP", 0xFFFFDDB3, 0xFF3D2400),
      ),
      draftName = "",
      draftAvatar = Avatar("", Color(0xFFE8DEF8), Color(0xFF21005D)),
    ),
    groupName = "Oaxaca road trip",
    canSave = true,
    isDeleteDialogVisible = isDeleteDialogVisible,
    access = access,
  )
}

/** What the group's owner sees: who has access, one of them still to say who they are. */
private val PreviewAccess = EditGroupViewModel.Access(
  members = listOf(
    EditGroupViewModel.MemberItem("luis", "Luis Méndez", Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)), isMe = true),
    EditGroupViewModel.MemberItem("ana", "Ana López", Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), isMe = false),
    EditGroupViewModel.MemberItem("new", null, null, isMe = false),
  ),
  wasReset = true,
)

@Preview
@Composable
private fun EditGroupScreenLightPreview() {
  KokoTheme(darkTheme = false) { EditGroupScreen(previewState()) }
}

@Preview
@Composable
private fun EditGroupScreenDarkPreview() {
  KokoTheme(darkTheme = true) { EditGroupScreen(previewState()) }
}

@Preview
@Composable
private fun EditGroupDeleteDialogLightPreview() {
  KokoTheme(darkTheme = false) { EditGroupScreen(previewState(isDeleteDialogVisible = true)) }
}

@Preview
@Composable
private fun EditGroupDeleteDialogDarkPreview() {
  KokoTheme(darkTheme = true) { EditGroupScreen(previewState(isDeleteDialogVisible = true)) }
}

@Preview
@Composable
private fun EditGroupOwnerLightPreview() {
  KokoTheme(darkTheme = false) { EditGroupScreen(previewState(access = PreviewAccess)) }
}

@Preview
@Composable
private fun EditGroupOwnerDarkPreview() {
  KokoTheme(darkTheme = true) { EditGroupScreen(previewState(access = PreviewAccess)) }
}

// Tablet: the form centered at 600dp. Expanded windows show it in a 440dp dialog (KokoNavDisplay).

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun EditGroupScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { EditGroupScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun EditGroupScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { EditGroupScreen(previewState()) }
}
