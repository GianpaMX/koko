package io.github.gianpamx.koko.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.WindowLayout
import io.github.gianpamx.koko.designsystem.windowLayout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.formatMoney
import io.github.gianpamx.koko.groupform.CurrencyField
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.privacy_policy_path
import koko.shared.generated.resources.settings_back
import koko.shared.generated.resources.settings_privacy_policy
import koko.shared.generated.resources.settings_default_currency
import koko.shared.generated.resources.settings_default_currency_body
import koko.shared.generated.resources.settings_number_format
import koko.shared.generated.resources.settings_number_format_system
import koko.shared.generated.resources.settings_theme
import koko.shared.generated.resources.settings_title
import koko.shared.generated.resources.ic_arrow_drop_down
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(onBack: () -> Unit) {
  val viewModel = koinViewModel<SettingsViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  SettingsScreen(
    state = state,
    onBack = onBack,
    onThemeSelect = viewModel::onThemeSelect,
    onNumberLocaleSelect = viewModel::onNumberLocaleSelect,
    onDefaultCurrencySelect = viewModel::onDefaultCurrencySelect,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  state: SettingsViewModel.State,
  onBack: () -> Unit = {},
  onThemeSelect: (ThemeOption) -> Unit = {},
  onNumberLocaleSelect: (String) -> Unit = {},
  onDefaultCurrencySelect: (String) -> Unit = {},
  onPrivacyPolicy: (String) -> Unit = LocalUriHandler.current::openUri,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val compact = windowLayout(maxWidth, maxHeight) == WindowLayout.Landscape
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
        if (compact) {
          Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(start = 4.dp, end = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              IconButton(onClick = onBack) {
                Icon(
                  painterResource(Res.drawable.ic_arrow_back),
                  contentDescription = stringResource(Res.string.settings_back),
                )
              }
              Text(
                text = stringResource(Res.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        } else {
          TopAppBar(
            title = { Text(stringResource(Res.string.settings_title)) },
            navigationIcon = {
              IconButton(onClick = onBack) {
                Icon(
                  painterResource(Res.drawable.ic_arrow_back),
                  contentDescription = stringResource(Res.string.settings_back),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
          )
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 632.dp).fillMaxWidth()
            .padding(
              start = 16.dp,
              top = if (compact) 4.dp else 8.dp,
              end = 16.dp,
              bottom = if (compact) 16.dp else 32.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stringResource(Res.string.settings_theme),
              modifier = Modifier.padding(horizontal = 4.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            DropdownField(
              label = stringResource(Res.string.settings_theme),
              selected = state.theme,
              options = ThemeOption.entries,
              text = { stringResource(it.label) },
              onSelect = onThemeSelect,
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
          }
          Text(
            text = stringResource(Res.string.settings_number_format),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          val symbol = stringResource(state.defaultCurrency.symbol)
          DropdownField(
            label = stringResource(Res.string.settings_number_format),
            selected = state.numberLocale,
            options = state.numberLocales,
            text = { it.name ?: stringResource(Res.string.settings_number_format_system) },
            sample = { formatMoney(SampleMinorUnits, symbol, it.tag) },
            onSelect = { onNumberLocaleSelect(it.key) },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          )
          Text(
            text = stringResource(Res.string.settings_default_currency),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(Res.string.settings_default_currency_body),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          CurrencyField(
            selected = state.defaultCurrency,
            currencies = state.currencies,
            onSelect = onDefaultCurrencySelect,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          )
          val privacyPolicyUrl = state.webAppUrl + stringResource(Res.string.privacy_policy_path)
          TextButton(
            onClick = { onPrivacyPolicy(privacyPolicyUrl) },
            modifier = Modifier.padding(top = if (compact) 8.dp else 16.dp),
          ) {
            Text(stringResource(Res.string.settings_privacy_policy))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DropdownField(
  label: String,
  selected: T,
  options: List<T>,
  text: @Composable (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  /** An example of what the option does, shown with it. */
  sample: ((T) -> String)? = null,
) {
  var expanded by remember { mutableStateOf(false) }
  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = it },
    modifier = modifier,
  ) {
    OutlinedTextField(
      value = text(selected),
      onValueChange = {},
      modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      supportingText = sample?.let { { Text(it(selected)) } },
      trailingIcon = {
        Icon(
          painterResource(Res.drawable.ic_arrow_drop_down),
          contentDescription = null,
          modifier = Modifier.rotate(if (expanded) 180f else 0f),
        )
      },
    )
    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(text(option)) },
          trailingIcon = sample?.let { { Text(it(option), style = MaterialTheme.typography.bodyMedium) } },
          onClick = {
            onSelect(option)
            expanded = false
          },
        )
      }
    }
  }
}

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
    webAppUrl = "https://koko.web.app/",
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
        SettingsScreen(previewState())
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
