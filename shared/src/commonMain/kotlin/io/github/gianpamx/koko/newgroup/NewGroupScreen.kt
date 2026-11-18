package io.github.gianpamx.koko.newgroup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.groupform.AddParticipantField
import io.github.gianpamx.koko.groupform.CurrencyField
import io.github.gianpamx.koko.groupform.GroupIconOption
import io.github.gianpamx.koko.groupform.GroupIconPicker
import io.github.gianpamx.koko.groupform.MeSelector
import io.github.gianpamx.koko.groupform.ParticipantItem
import io.github.gianpamx.koko.groupform.ParticipantRow
import io.github.gianpamx.koko.groupform.ParticipantsHeader
import io.github.gianpamx.koko.groupform.RemoveParticipantButton
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_close
import koko.shared.generated.resources.group_form_description
import koko.shared.generated.resources.group_form_description_placeholder
import koko.shared.generated.resources.group_form_name
import koko.shared.generated.resources.group_form_name_required
import koko.shared.generated.resources.group_form_optional
import koko.shared.generated.resources.ic_close
import koko.shared.generated.resources.new_group_add_later
import koko.shared.generated.resources.new_group_create
import koko.shared.generated.resources.new_group_title
import koko.shared.generated.resources.new_group_who_are_you
import koko.shared.generated.resources.new_group_who_are_you_body
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewGroupScreen(
  onClose: () -> Unit = {},
  onCreated: (groupId: String) -> Unit = {},
) {
  val viewModel = koinViewModel<NewGroupViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnCreated by rememberUpdatedState(onCreated)
  LaunchedEffect(state.createdGroupId) {
    state.createdGroupId?.let { currentOnCreated(it) }
  }
  NewGroupScreen(
    state = state,
    onClose = onClose,
    onCreate = viewModel::onCreate,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGroupScreen(
  state: NewGroupViewModel.State,
  onClose: () -> Unit = {},
  onCreate: () -> Unit = {},
  onIconSelect: (key: String) -> Unit = {},
  onNameChange: (String) -> Unit = {},
  onDescriptionChange: (String) -> Unit = {},
  onCurrencySelect: (code: String) -> Unit = {},
  onCycleColor: (key: Int) -> Unit = {},
  onRemoveParticipant: (key: Int) -> Unit = {},
  onDraftNameChange: (String) -> Unit = {},
  onAddParticipant: () -> Unit = {},
  onMeSelect: (key: Int) -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(Res.string.new_group_title)) },
        navigationIcon = {
          IconButton(onClick = onClose) {
            Icon(
              painter = painterResource(Res.drawable.ic_close),
              contentDescription = stringResource(Res.string.group_form_close),
            )
          }
        },
        actions = {
          Button(
            onClick = onCreate,
            enabled = state.canCreate,
            modifier = Modifier.padding(end = 12.dp),
          ) {
            Text(stringResource(Res.string.new_group_create))
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .consumeWindowInsets(innerPadding)
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      GroupIconPicker(state.selectedIcon, state.icons, onIconSelect)
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        NameField(state.name, onNameChange)
        OutlinedTextField(
          value = state.description,
          onValueChange = onDescriptionChange,
          modifier = Modifier.fillMaxWidth(),
          label = { Text(stringResource(Res.string.group_form_description)) },
          placeholder = { Text(stringResource(Res.string.group_form_description_placeholder)) },
          supportingText = { Text(stringResource(Res.string.group_form_optional)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
          ),
        )
        CurrencyField(
          selected = state.selectedCurrency,
          currencies = state.currencies,
          onSelect = onCurrencySelect,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ParticipantsHeader()
        state.participants.forEach { participant ->
          ParticipantRow(participant, onCycleColor = { onCycleColor(participant.key) }) {
            RemoveParticipantButton(
              participant.name,
              onClick = { onRemoveParticipant(participant.key) },
            )
          }
        }
        AddParticipantField(
          draftName = state.draftName,
          draftAvatar = state.draftAvatar,
          onDraftNameChange = onDraftNameChange,
          onAdd = onAddParticipant,
        )
        Text(
          text = stringResource(Res.string.new_group_add_later),
          modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      MeSelector(
        title = stringResource(Res.string.new_group_who_are_you),
        body = stringResource(Res.string.new_group_who_are_you_body),
        participants = state.participants,
        onSelect = onMeSelect,
      )
    }
  }
}

/** The required name. It shows an error only once the user has been in the field and left it blank. */
@Composable
private fun NameField(name: String, onNameChange: (String) -> Unit) {
  var visited by rememberSaveable { mutableStateOf(false) }
  var focused by rememberSaveable { mutableStateOf(false) }
  val showError = visited && !focused && name.isBlank()
  OutlinedTextField(
    value = name,
    onValueChange = onNameChange,
    modifier = Modifier.fillMaxWidth().onFocusChanged {
      if (focused && !it.isFocused) visited = true
      focused = it.isFocused
    },
    label = { Text(stringResource(Res.string.group_form_name)) },
    isError = showError,
    supportingText = if (showError) {
      { Text(stringResource(Res.string.group_form_name_required)) }
    } else {
      null
    },
    singleLine = true,
    keyboardOptions = KeyboardOptions(
      capitalization = KeyboardCapitalization.Sentences,
      imeAction = ImeAction.Next,
    ),
  )
}

private fun previewState(): NewGroupViewModel.State {
  val currencies = CurrencyRepository()
  return NewGroupViewModel.State(
    icons = GroupIcon.entries.map {
      GroupIconOption(it.name, it.drawable, it.label, selected = it == GroupIcon.Landscape)
    },
    selectedIcon = GroupIcon.Landscape.drawable,
    name = "Oaxaca road trip",
    description = "Long weekend in the valley",
    currencies = currencies.currencies,
    selectedCurrency = currencies.default,
    participants = listOf(
      ParticipantItem(1, "Ana López", "Ana", Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), isMe = false),
      ParticipantItem(2, "Luis Méndez", "Luis", Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)), isMe = false),
    ),
    draftName = "Sofía Ruiz",
    draftAvatar = Avatar("SR", Color(0xFFC4EED0), Color(0xFF0A3818)),
    canCreate = false,
  )
}

@Preview
@Composable
private fun NewGroupScreenLightPreview() {
  KokoTheme(darkTheme = false) { NewGroupScreen(previewState()) }
}

@Preview
@Composable
private fun NewGroupScreenDarkPreview() {
  KokoTheme(darkTheme = true) { NewGroupScreen(previewState()) }
}
