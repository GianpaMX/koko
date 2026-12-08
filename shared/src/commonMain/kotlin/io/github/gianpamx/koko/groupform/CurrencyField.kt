package io.github.gianpamx.koko.groupform

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_form_currency
import koko.shared.generated.resources.group_form_currency_menu_item
import koko.shared.generated.resources.group_form_currency_option
import koko.shared.generated.resources.ic_arrow_drop_down
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A read-only outlined field showing "$ MXN · Mexican peso" that opens a menu of [currencies]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CurrencyField(
  selected: Currency,
  currencies: List<Currency>,
  onSelect: (code: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = it },
    modifier = modifier,
  ) {
    OutlinedTextField(
      value = currencyText(selected),
      onValueChange = {},
      modifier = Modifier
        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        .fillMaxWidth(),
      readOnly = true,
      singleLine = true,
      label = { Text(stringResource(Res.string.group_form_currency)) },
      trailingIcon = {
        Icon(
          painter = painterResource(Res.drawable.ic_arrow_drop_down),
          contentDescription = null,
          modifier = Modifier.rotate(if (expanded) 180f else 0f),
        )
      },
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      currencies.forEach { currency ->
        DropdownMenuItem(
          text = {
            Text(
              stringResource(
                Res.string.group_form_currency_menu_item,
                currency.code,
                stringResource(currency.name),
              ),
            )
          },
          // A fixed width keeps the symbols, which vary from "$" to "FCFA", lined up as a column.
          leadingIcon = { Text(stringResource(currency.symbol), Modifier.width(40.dp)) },
          onClick = {
            onSelect(currency.code)
            expanded = false
          },
          contentPadding = MenuDefaults.DropdownMenuItemContentPadding,
        )
      }
    }
  }
}

@Composable
private fun currencyText(currency: Currency) = stringResource(
  Res.string.group_form_currency_option,
  stringResource(currency.symbol),
  currency.code,
  stringResource(currency.name),
)

@Composable
private fun CurrencyFieldPreviewContent() {
  val repository = CurrencyRepository()
  Surface {
    CurrencyField(
      selected = repository.default,
      currencies = repository.currencies,
      onSelect = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview
@Composable
private fun CurrencyFieldLightPreview() {
  KokoTheme(darkTheme = false) { CurrencyFieldPreviewContent() }
}

@Preview
@Composable
private fun CurrencyFieldDarkPreview() {
  KokoTheme(darkTheme = true) { CurrencyFieldPreviewContent() }
}
