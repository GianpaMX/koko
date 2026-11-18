package io.github.gianpamx.koko.editgroup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.FormTopBar
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.groupform.GroupFormCallbacks
import io.github.gianpamx.koko.groupform.GroupFormContent
import io.github.gianpamx.koko.groupform.GroupFormState
import io.github.gianpamx.koko.groupform.GroupIconOption
import io.github.gianpamx.koko.groupform.ParticipantItem
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.edit_group_delete
import koko.shared.generated.resources.edit_group_delete_body
import koko.shared.generated.resources.edit_group_delete_cancel
import koko.shared.generated.resources.edit_group_delete_confirm
import koko.shared.generated.resources.edit_group_delete_title
import koko.shared.generated.resources.edit_group_locked_note
import koko.shared.generated.resources.edit_group_save
import koko.shared.generated.resources.edit_group_title
import koko.shared.generated.resources.edit_group_you_are
import koko.shared.generated.resources.edit_group_you_are_body
import koko.shared.generated.resources.ic_delete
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
  )
}

@Composable
fun EditGroupScreen(
  state: EditGroupViewModel.State,
  callbacks: GroupFormCallbacks = GroupFormCallbacks(),
  onClose: () -> Unit = {},
  onSave: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
  onDeleteDismiss: () -> Unit = {},
  onDeleteConfirm: () -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      FormTopBar(
        title = stringResource(Res.string.edit_group_title),
        actionLabel = stringResource(Res.string.edit_group_save),
        actionEnabled = state.canSave,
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
      DeleteGroupButton(onClick = onDeleteClick)
    }
  }
  if (state.isDeleteDialogVisible) {
    DeleteGroupDialog(state.groupName, onDismiss = onDeleteDismiss, onConfirm = onDeleteConfirm)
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

@Composable
private fun DeleteGroupDialog(groupName: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(painterResource(Res.drawable.ic_delete), contentDescription = null) },
    title = { Text(stringResource(Res.string.edit_group_delete_title, groupName)) },
    text = { Text(stringResource(Res.string.edit_group_delete_body)) },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
      ) {
        Text(stringResource(Res.string.edit_group_delete_confirm))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(Res.string.edit_group_delete_cancel))
      }
    },
  )
}

private fun previewState(isDeleteDialogVisible: Boolean = false): EditGroupViewModel.State {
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
  )
}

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
