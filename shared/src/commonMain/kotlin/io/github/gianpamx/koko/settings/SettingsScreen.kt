package io.github.gianpamx.koko.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.WindowLayout
import io.github.gianpamx.koko.designsystem.component.formatMoney
import io.github.gianpamx.koko.designsystem.windowLayout
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_currency_option
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.privacy_policy_url
import koko.shared.generated.resources.settings_back
import koko.shared.generated.resources.settings_cancel
import koko.shared.generated.resources.settings_crash_reports
import koko.shared.generated.resources.settings_crash_reports_body
import koko.shared.generated.resources.settings_default_currency
import koko.shared.generated.resources.settings_default_currency_body
import koko.shared.generated.resources.settings_number_format
import koko.shared.generated.resources.settings_number_format_system
import koko.shared.generated.resources.settings_privacy_policy
import koko.shared.generated.resources.settings_section_about
import koko.shared.generated.resources.settings_section_appearance
import koko.shared.generated.resources.settings_section_new_groups
import koko.shared.generated.resources.settings_section_privacy
import koko.shared.generated.resources.settings_theme
import koko.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(onBack: () -> Unit, inDialog: Boolean = false) {
  val viewModel = koinViewModel<SettingsViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  SettingsScreen(
    state = state,
    onBack = onBack,
    inDialog = inDialog,
    onThemeSelect = viewModel::onThemeSelect,
    onNumberLocaleSelect = viewModel::onNumberLocaleSelect,
    onDefaultCurrencySelect = viewModel::onDefaultCurrencySelect,
    onCrashReportsChange = viewModel::onCrashReportsChange,
  )
}

/** A setting whose choices open in a dialog. */
enum class SettingsChoice { Theme, NumberFormat, Currency }

/**
 * Settings as Android lays them out: rows under section headers, each with the setting's name and
 * its current value, opening a dialog of choices that saves as soon as one is picked.
 *
 * @param inDialog it's drawn in a dialog (wide windows), where the large title would waste room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  state: SettingsViewModel.State,
  onBack: () -> Unit = {},
  inDialog: Boolean = false,
  onThemeSelect: (ThemeOption) -> Unit = {},
  onNumberLocaleSelect: (String) -> Unit = {},
  onDefaultCurrencySelect: (String) -> Unit = {},
  onCrashReportsChange: (Boolean) -> Unit = {},
  /** The dialog open at first: for previews. */
  initialChoice: SettingsChoice? = null,
  onPrivacyPolicy: (String) -> Unit = LocalUriHandler.current::openUri,
) {
  var open by remember { mutableStateOf(initialChoice) }
  val symbol = stringResource(state.defaultCurrency.symbol)
  val numberFormatText: @Composable (NumberLocaleOption) -> String = {
    it.name ?: stringResource(Res.string.settings_number_format_system)
  }
  val sample = { option: NumberLocaleOption -> formatMoney(SampleMinorUnits, symbol, option.tag) }

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val large = !inDialog && windowLayout(maxWidth, maxHeight) != WindowLayout.Landscape
    val scrollBehavior = if (large) {
      TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    } else {
      TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    }
    Scaffold(
      modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
        val title = @Composable { Text(stringResource(Res.string.settings_title)) }
        val back = @Composable {
          IconButton(onClick = onBack) {
            Icon(
              painterResource(Res.drawable.ic_arrow_back),
              contentDescription = stringResource(Res.string.settings_back),
            )
          }
        }
        val colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
          scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
        if (large) {
          LargeTopAppBar(title = title, navigationIcon = back, colors = colors, scrollBehavior = scrollBehavior)
        } else {
          TopAppBar(title = title, navigationIcon = back, colors = colors, scrollBehavior = scrollBehavior)
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(Modifier.widthIn(max = 632.dp).fillMaxWidth().padding(bottom = 16.dp)) {
          SectionHeader(stringResource(Res.string.settings_section_appearance))
          SettingRow(
            title = stringResource(Res.string.settings_theme),
            value = stringResource(state.theme.label),
            onClick = { open = SettingsChoice.Theme },
          )
          SettingRow(
            title = stringResource(Res.string.settings_number_format),
            value = "${numberFormatText(state.numberLocale)} · ${sample(state.numberLocale)}",
            onClick = { open = SettingsChoice.NumberFormat },
          )
          SectionHeader(stringResource(Res.string.settings_section_new_groups))
          SettingRow(
            title = stringResource(Res.string.settings_default_currency),
            value = currencyText(state.defaultCurrency),
            note = stringResource(Res.string.settings_default_currency_body),
            onClick = { open = SettingsChoice.Currency },
          )
          state.crashReports?.let { crashReports ->
            SectionHeader(stringResource(Res.string.settings_section_privacy))
            SwitchRow(
              title = stringResource(Res.string.settings_crash_reports),
              note = stringResource(Res.string.settings_crash_reports_body),
              checked = crashReports,
              onCheckedChange = onCrashReportsChange,
            )
          }
          SectionHeader(stringResource(Res.string.settings_section_about))
          val privacyPolicyUrl = stringResource(Res.string.privacy_policy_url)
          SettingRow(
            title = stringResource(Res.string.settings_privacy_policy),
            value = privacyPolicyUrl.removePrefix("https://").removeSuffix("/"),
            onClick = { onPrivacyPolicy(privacyPolicyUrl) },
          )
        }
      }
    }
  }

  when (open) {
    SettingsChoice.Theme -> ChoiceDialog(
      title = stringResource(Res.string.settings_theme),
      options = ThemeOption.entries,
      selected = state.theme,
      text = { stringResource(it.label) },
      onSelect = onThemeSelect,
      onDismiss = { open = null },
    )
    SettingsChoice.NumberFormat -> ChoiceDialog(
      title = stringResource(Res.string.settings_number_format),
      options = state.numberLocales,
      selected = state.numberLocale,
      text = numberFormatText,
      detail = sample,
      onSelect = { onNumberLocaleSelect(it.key) },
      onDismiss = { open = null },
    )
    SettingsChoice.Currency -> ChoiceDialog(
      title = stringResource(Res.string.settings_default_currency),
      options = state.currencies,
      selected = state.defaultCurrency,
      text = { currencyText(it) },
      onSelect = { onDefaultCurrencySelect(it.code) },
      onDismiss = { open = null },
    )
    null -> Unit
  }
}

/** A category title, as Android's settings put above a group of rows. */
@Composable
private fun SectionHeader(text: String) {
  Text(
    text = text,
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
}

/** One setting: its name, its current value under it, and [note] below that. */
@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit, note: String? = null) {
  ListItem(
    headlineContent = { Text(title) },
    supportingContent = {
      Column {
        Text(value)
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall)
      }
    },
    modifier = Modifier.clickable(onClick = onClick),
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
  )
}

/** A setting that is on or off: the whole row toggles the switch at its end. */
@Composable
private fun SwitchRow(title: String, note: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(note) },
    trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
  )
}

/**
 * A setting's choices as radio buttons, as Android's list preferences show them: picking one saves
 * it and closes the dialog; Cancel closes it as it was. [detail] goes at the end of each row.
 */
@Composable
private fun <T> ChoiceDialog(
  title: String,
  options: List<T>,
  selected: T,
  text: @Composable (T) -> String,
  onSelect: (T) -> Unit,
  onDismiss: () -> Unit,
  detail: ((T) -> String)? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      // The dialog's own padding stays; the rows reach its edges so the whole row is the target.
      Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
        options.forEach { option ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 56.dp)
              .selectable(
                selected = option == selected,
                role = Role.RadioButton,
                onClick = {
                  onSelect(option)
                  onDismiss()
                },
              ),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = option == selected, onClick = null)
            Spacer(Modifier.width(16.dp))
            Text(
              text = text(option),
              modifier = Modifier.weight(1f),
              style = MaterialTheme.typography.bodyLarge,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
              Text(
                text = detail(option),
                modifier = Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
  )
}

/** "$ MXN · Mexican peso", as the group form's currency field writes it. */
@Composable
private fun currencyText(currency: Currency) = stringResource(
  Res.string.group_form_currency_option,
  stringResource(currency.symbol),
  currency.code,
  stringResource(currency.name),
)

/** Enough digits to show both separators: 1,234.50. */
private const val SampleMinorUnits = 123_450L

private val PreviewNumberLocale = NumberLocaleOption("German", "de-DE", "Deutsch (Deutschland)")

private fun previewState() = CurrencyRepository().let { currencies ->
  SettingsViewModel.State(
    theme = ThemeOption.System,
    numberLocale = PreviewNumberLocale,
    numberLocales = listOf(PreviewNumberLocale),
    defaultCurrency = currencies.default,
    currencies = currencies.currencies,
    crashReports = false,
  )
}

@Preview
@Composable
private fun SettingsScreenLightPreview() {
  KokoTheme(darkTheme = false) { SettingsScreen(previewState()) }
}

@Preview
@Composable
private fun SettingsScreenDarkPreview() {
  KokoTheme(darkTheme = true) { SettingsScreen(previewState()) }
}

@Preview
@Composable
private fun SettingsScreenChoiceLightPreview() {
  KokoTheme(darkTheme = false) { SettingsScreen(previewState(), initialChoice = SettingsChoice.Currency) }
}

@Preview
@Composable
private fun SettingsScreenChoiceDarkPreview() {
  KokoTheme(darkTheme = true) { SettingsScreen(previewState(), initialChoice = SettingsChoice.Currency) }
}

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun SettingsScreenLandscapeLightPreview() {
  KokoTheme(darkTheme = false) { SettingsScreen(previewState()) }
}

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun SettingsScreenLandscapeDarkPreview() {
  KokoTheme(darkTheme = true) { SettingsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun SettingsScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { SettingsScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun SettingsScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { SettingsScreen(previewState()) }
}

@Composable
private fun SettingsDialogPreviewContent(darkTheme: Boolean) {
  KokoTheme(darkTheme = darkTheme) {
    Box(
      modifier = Modifier.fillMaxSize().background(Color(0x52000000)),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(24.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
      ) {
        SettingsScreen(previewState(), inDialog = true)
      }
    }
  }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun SettingsScreenWideDialogLightPreview() {
  SettingsDialogPreviewContent(darkTheme = false)
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun SettingsScreenWideDialogDarkPreview() {
  SettingsDialogPreviewContent(darkTheme = true)
}
