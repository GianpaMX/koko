package io.github.gianpamx.koko.groupform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.FormMaxWidth
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_description
import koko.shared.generated.resources.group_form_description_placeholder
import koko.shared.generated.resources.group_form_name
import koko.shared.generated.resources.group_form_name_required
import koko.shared.generated.resources.group_form_optional
import koko.shared.generated.resources.new_group_add_later
import koko.shared.generated.resources.new_group_who_are_you
import koko.shared.generated.resources.new_group_who_are_you_body
import org.jetbrains.compose.resources.stringResource

/**
 * The scrolling body of New group and Edit group: icon, name, description, currency, participants
 * and the "me" card. The screens differ only in the texts they pass and in [footer], which goes
 * last (Edit group puts its Delete button there).
 */
@Composable
internal fun GroupFormContent(
  state: GroupFormState,
  callbacks: GroupFormCallbacks,
  participantsFootnote: String,
  meTitle: String,
  meBody: String,
  modifier: Modifier = Modifier,
  footer: @Composable () -> Unit = {},
) {
  // Scrolls across the whole width, with the form centered at most 600dp wide (design/README.md).
  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = FormMaxWidth + 32.dp)
        .fillMaxWidth()
        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      GroupIconPicker(state.selectedIcon, state.icons, callbacks.onIconSelect)
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        NameField(state.name, state.nameMissing, state.failedSubmits, callbacks.onNameChange)
        OutlinedTextField(
          value = state.description,
          onValueChange = callbacks.onDescriptionChange,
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
          onSelect = callbacks.onCurrencySelect,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ParticipantsHeader()
        state.participants.forEach { participant ->
          ParticipantRow(participant, onCycleColor = { callbacks.onCycleColor(participant.key) }) {
            if (participant.removable) {
              RemoveParticipantButton(
                participant.name,
                onClick = { callbacks.onRemoveParticipant(participant.key) },
              )
            } else {
              LockedParticipantIcon()
            }
          }
        }
        AddParticipantField(
          draftName = state.draftName,
          draftAvatar = state.draftAvatar,
          onDraftNameChange = callbacks.onDraftNameChange,
          onAdd = callbacks.onAddParticipant,
        )
        Text(
          text = participantsFootnote,
          modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      MeSelector(
        title = meTitle,
        body = meBody,
        participants = state.participants,
        onSelect = callbacks.onMeSelect,
        missing = state.meMissing,
        // The name comes first: only bring the card into view when the name isn't what's missing.
        revealOnChange = state.failedSubmits.takeIf { !state.nameMissing },
      )
      footer()
    }
  }
}


/**
 * The required name. It shows an error once the user has been in the field and left it blank, or
 * when Create/Save was tapped without it ([missing]), which also focuses it.
 */
@Composable
private fun NameField(name: String, missing: Boolean, failedSubmits: Int, onNameChange: (String) -> Unit) {
  var visited by rememberSaveable { mutableStateOf(false) }
  var focused by rememberSaveable { mutableStateOf(false) }
  val showError = (visited && !focused || missing) && name.isBlank()
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(failedSubmits) {
    if (failedSubmits > 0 && missing) focusRequester.requestFocus()
  }
  OutlinedTextField(
    value = name,
    onValueChange = onNameChange,
    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged {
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

@Composable
private fun GroupFormContentPreviewContent() {
  val currencies = CurrencyRepository()
  Surface {
    GroupFormContent(
      state = GroupFormState(
        icons = GroupIcon.entries.map {
          GroupIconOption(it.name, it.drawable, it.label, selected = it == GroupIcon.Landscape)
        },
        selectedIcon = GroupIcon.Landscape.drawable,
        name = "Oaxaca road trip",
        description = "Long weekend in the valley",
        currencies = currencies.currencies,
        selectedCurrency = currencies.default,
        participants = listOf(
          ParticipantItem(1, "Ana López", "Ana", Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)), isMe = true),
          ParticipantItem(2, "Luis Méndez", "Luis", Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)), isMe = false),
        ),
        draftName = "",
        draftAvatar = Avatar("", Color(0xFFC4EED0), Color(0xFF0A3818)),
      ),
      callbacks = GroupFormCallbacks(),
      participantsFootnote = stringResource(Res.string.new_group_add_later),
      meTitle = stringResource(Res.string.new_group_who_are_you),
      meBody = stringResource(Res.string.new_group_who_are_you_body),
    )
  }
}

@Preview
@Composable
private fun GroupFormContentLightPreview() {
  KokoTheme(darkTheme = false) { GroupFormContentPreviewContent() }
}

@Preview
@Composable
private fun GroupFormContentDarkPreview() {
  KokoTheme(darkTheme = true) { GroupFormContentPreviewContent() }
}
