package io.github.gianpamx.koko.newgroup

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.FormTopBar
import io.github.gianpamx.koko.designsystem.component.FormTopBarMaxWidth
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.groupform.GroupFormCallbacks
import io.github.gianpamx.koko.groupform.GroupFormContent
import io.github.gianpamx.koko.groupform.GroupFormState
import io.github.gianpamx.koko.groupform.GroupIconOption
import io.github.gianpamx.koko.groupform.ParticipantItem
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.new_group_add_later
import koko.shared.generated.resources.new_group_create
import koko.shared.generated.resources.new_group_title
import koko.shared.generated.resources.new_group_who_are_you
import koko.shared.generated.resources.new_group_who_are_you_body
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NewGroupScreen(
  template: GroupTemplate? = null,
  onClose: () -> Unit = {},
  onCreated: (groupId: String) -> Unit = {},
) {
  val start = NewGroupStart(
    icon = template?.icon ?: GroupIcon.Landscape,
    name = template?.let { stringResource(it.title) }.orEmpty(),
  )
  val viewModel = koinViewModel<NewGroupViewModel> { parametersOf(start) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnCreated by rememberUpdatedState(onCreated)
  LaunchedEffect(state.createdGroupId) {
    state.createdGroupId?.let { currentOnCreated(it) }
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
  NewGroupScreen(
    state = state,
    callbacks = callbacks,
    onClose = onClose,
    onCreate = viewModel::onCreate,
  )
}

@Composable
fun NewGroupScreen(
  state: NewGroupViewModel.State,
  callbacks: GroupFormCallbacks = GroupFormCallbacks(),
  onClose: () -> Unit = {},
  onCreate: () -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      FormTopBar(
        title = stringResource(Res.string.new_group_title),
        actionLabel = stringResource(Res.string.new_group_create),
        actionEnabled = state.canCreate,
        maxContentWidth = FormTopBarMaxWidth,
        onClose = onClose,
        onAction = onCreate,
      )
    },
  ) { innerPadding ->
    GroupFormContent(
      state = state.form,
      callbacks = callbacks,
      participantsFootnote = stringResource(Res.string.new_group_add_later),
      meTitle = stringResource(Res.string.new_group_who_are_you),
      meBody = stringResource(Res.string.new_group_who_are_you_body),
      modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
    )
  }
}

internal fun previewState(): NewGroupViewModel.State {
  val currencies = CurrencyRepository()
  return NewGroupViewModel.State(
    form = GroupFormState(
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
    ),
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

// Tablet: the form centered at 600dp. Expanded windows show it in a 440dp dialog (KokoNavDisplay).

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun NewGroupScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { NewGroupScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun NewGroupScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { NewGroupScreen(previewState()) }
}
