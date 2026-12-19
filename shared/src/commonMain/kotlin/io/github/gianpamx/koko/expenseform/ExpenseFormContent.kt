package io.github.gianpamx.koko.expenseform

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.FormMaxWidth
import io.github.gianpamx.koko.designsystem.component.IconTile
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.designsystem.component.ParticipantAvatar
import io.github.gianpamx.koko.designsystem.component.format
import io.github.gianpamx.koko.designsystem.component.formatDate
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.expense_form_add_payer
import koko.shared.generated.resources.expense_form_amount_invalid
import koko.shared.generated.resources.expense_form_amount_paid_by
import koko.shared.generated.resources.expense_form_change_icon
import koko.shared.generated.resources.expense_form_clear_all
import koko.shared.generated.resources.expense_form_date
import koko.shared.generated.resources.expense_form_date_cancel
import koko.shared.generated.resources.expense_form_date_ok
import koko.shared.generated.resources.expense_form_for_whom
import koko.shared.generated.resources.expense_form_name
import koko.shared.generated.resources.expense_form_name_placeholder
import koko.shared.generated.resources.expense_form_no_share
import koko.shared.generated.resources.expense_form_nobody
import koko.shared.generated.resources.expense_form_paid_by
import koko.shared.generated.resources.expense_form_payer
import koko.shared.generated.resources.expense_form_remove_payer
import koko.shared.generated.resources.expense_form_select_all
import koko.shared.generated.resources.expense_form_split_between
import koko.shared.generated.resources.expense_form_total
import koko.shared.generated.resources.expense_icon_drinks
import koko.shared.generated.resources.expense_icon_general
import koko.shared.generated.resources.ic_add
import koko.shared.generated.resources.ic_arrow_drop_down
import koko.shared.generated.resources.ic_calendar_today
import koko.shared.generated.resources.ic_check
import koko.shared.generated.resources.ic_do_not_disturb_on
import koko.shared.generated.resources.ic_local_bar
import koko.shared.generated.resources.ic_receipt_long
import kotlinx.coroutines.flow.drop
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The scrolling body of New expense: icon and name, date and total, "Paid by" and "For whom".
 *
 * The name field is focused on open (when [focusNameOnOpen]), so typing can start right away. A
 * payer added later gets their amount field focused instead.
 */
@Composable
internal fun ExpenseFormContent(
  state: ExpenseFormState,
  callbacks: ExpenseFormCallbacks,
  modifier: Modifier = Modifier,
  focusNameOnOpen: Boolean = true,
) {
  val nameFocus = remember { FocusRequester() }
  // Saveable so it happens once, not again after rotation or coming back to the screen.
  var nameFocused by rememberSaveable { mutableStateOf(!focusNameOnOpen) }
  LaunchedEffect(Unit) {
    if (!nameFocused) {
      nameFocused = true
      nameFocus.requestFocus()
    }
  }

  val amountFocus = remember { mutableMapOf<Int, FocusRequester>() }
  val newestPayer = state.payers.maxOf { it.key }
  // Payer keys only grow, so "the highest key focused so far" tells rows added since from the ones
  // the form opened with, which aren't focused.
  var focusedUpTo by rememberSaveable { mutableIntStateOf(newestPayer) }
  LaunchedEffect(newestPayer) {
    if (newestPayer > focusedUpTo) {
      focusedUpTo = newestPayer
      amountFocus[newestPayer]?.requestFocus()
    }
  }

  // Scrolls across the whole width, with the form centered at most 600dp wide (design/README.md).
  Column(
    modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = FormMaxWidth + 32.dp)
        .fillMaxWidth()
        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        ExpenseIconButton(state.selectedIcon, state.icons, callbacks.onIconSelect)
        ExpenseNameField(state.name, callbacks.onNameChange, Modifier.weight(1f).focusRequester(nameFocus))
      }
      DateAndTotal(state, callbacks.onDateSelect)
      PayerSection(state, callbacks) { key -> amountFocus.getOrPut(key) { FocusRequester() } }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      ForWhomSection(state, callbacks)
    }
  }
}

/** The expense icon on a tile; tapping it opens a menu of every icon. */
@Composable
private fun ExpenseIconButton(
  selected: DrawableResource,
  icons: List<ExpenseIconOption>,
  onSelect: (key: String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val description = stringResource(Res.string.expense_form_change_icon)
  Box {
    IconTile(
      icon = painterResource(selected),
      modifier = Modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(role = Role.Button) { expanded = true }
        .semantics { contentDescription = description },
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      size = 56.dp,
      iconSize = 28.dp,
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      icons.forEach { option ->
        DropdownMenuItem(
          text = { Text(stringResource(option.label)) },
          leadingIcon = { Icon(painterResource(option.drawable), contentDescription = null) },
          trailingIcon = if (option.selected) {
            { Icon(painterResource(Res.drawable.ic_check), contentDescription = null) }
          } else {
            null
          },
          onClick = {
            onSelect(option.key)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
private fun ExpenseNameField(name: String, onNameChange: (String) -> Unit, modifier: Modifier) {
  OutlinedTextField(
    value = name,
    onValueChange = onNameChange,
    modifier = modifier,
    label = { Text(stringResource(Res.string.expense_form_name)) },
    placeholder = { Text(stringResource(Res.string.expense_form_name_placeholder)) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(
      capitalization = KeyboardCapitalization.Sentences,
      imeAction = ImeAction.Next,
    ),
  )
}

/**
 * The date and the total, half the width each. So the date is never cut off, its icon goes if there's
 * no room for both, and with large text it takes a line of its own.
 */
@Composable
private fun DateAndTotal(state: ExpenseFormState, onDateSelect: (LocalDate) -> Unit) {
  val dateWidth = rememberTextMeasurer().measure(state.date.formatDate(), MaterialTheme.typography.bodyLarge).size.width
  BoxWithConstraints {
    val gap = 12.dp
    val room = (maxWidth - gap) / 2 - with(LocalDensity.current) { dateWidth.toDp() }
    if (room >= DateFieldPadding) {
      Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Bottom) {
        DateField(state.date, onDateSelect, Modifier.weight(1f), showIcon = room >= DateFieldPaddingWithIcon)
        TotalBox(state.total, state.currencyCode, Modifier.weight(1f))
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        DateField(state.date, onDateSelect, Modifier.fillMaxWidth())
        TotalBox(state.total, state.currencyCode, Modifier.fillMaxWidth())
      }
    }
  }
}

/** What [DateField] needs besides its text: an outlined field's padding, and a leading icon's space. */
private val DateFieldPadding = 34.dp
private val DateFieldPaddingWithIcon = 70.dp

/** A read-only field showing "Nov 11, 2024"; tapping it opens a date picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
  date: LocalDate,
  onDateSelect: (LocalDate) -> Unit,
  modifier: Modifier,
  showIcon: Boolean = true,
) {
  var picking by rememberSaveable { mutableStateOf(false) }
  val label = stringResource(Res.string.expense_form_date)
  Box(modifier) {
    OutlinedTextField(
      value = date.formatDate(),
      onValueChange = {},
      modifier = Modifier.fillMaxWidth(),
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      leadingIcon = if (showIcon) {
        {
          Icon(
            painter = painterResource(Res.drawable.ic_calendar_today),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
        }
      } else {
        null
      },
    )
    // A read-only text field swallows taps, so a transparent layer on top opens the picker. It
    // stops 8dp short of the top so it doesn't cover the label's notch.
    Box(
      Modifier
        .matchParentSize()
        .padding(top = 8.dp)
        .clip(RoundedCornerShape(4.dp))
        .clickable(role = Role.Button, onClickLabel = label) { picking = true },
    )
  }
  if (picking) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = date.toEpochMillis())
    DatePickerDialog(
      onDismissRequest = { picking = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { onDateSelect(it.toLocalDate()) }
            picking = false
          },
        ) { Text(stringResource(Res.string.expense_form_date_ok)) }
      },
      dismissButton = {
        TextButton(onClick = { picking = false }) {
          Text(stringResource(Res.string.expense_form_date_cancel))
        }
      },
    ) {
      DatePicker(pickerState)
    }
  }
}

// The date picker works in UTC milliseconds at midnight.
private const val MillisPerDay = 86_400_000L

private fun LocalDate.toEpochMillis(): Long = toEpochDays() * MillisPerDay

private fun Long.toLocalDate(): LocalDate = LocalDate.fromEpochDays(floorDiv(MillisPerDay))

/** "Total · MXN" over the live total, on a tinted box the height of the date field. */
@Composable
private fun TotalBox(total: MoneyAmount, currencyCode: String, modifier: Modifier) {
  Column(
    modifier = modifier
      .height(56.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.primaryContainer)
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.End,
  ) {
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    Text(
      text = stringResource(Res.string.expense_form_total, currencyCode),
      style = MaterialTheme.typography.labelMedium,
      color = color,
    )
    Text(
      text = total.format(),
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
      color = color,
      maxLines = 1,
    )
  }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
  Row(
    modifier = modifier.fillMaxWidth().heightIn(min = 40.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    action()
  }
}

@Composable
private fun PayerSection(
  state: ExpenseFormState,
  callbacks: ExpenseFormCallbacks,
  focusRequesterFor: (key: Int) -> FocusRequester,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SectionHeader(stringResource(Res.string.expense_form_paid_by)) {
      if (state.canAddPayer) {
        TextButton(
          onClick = callbacks.onAddPayer,
          contentPadding = PaddingValues(start = 8.dp, end = 12.dp),
        ) {
          Icon(painterResource(Res.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
          Text(stringResource(Res.string.expense_form_add_payer), Modifier.padding(start = 6.dp))
        }
      }
    }
    state.payers.forEachIndexed { index, payer ->
      // Keyed, so each amount field keeps its own text state when a payer above it is removed.
      key(payer.key) {
        PayerRow(
          payer = payer,
          position = index + 1,
          currencyCode = state.currencyCode,
          currencySymbol = state.currencySymbol,
          amountPlaceholder = state.amountPlaceholder,
          callbacks = callbacks,
          amountFocusRequester = focusRequesterFor(payer.key),
        )
        if (payer.isAmountInvalid) {
          Text(
            text = stringResource(Res.string.expense_form_amount_invalid),
            // The field reads it out itself.
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            style = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.End),
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

/** Avatar, a menu to pick who paid, the amount they paid and, with several payers, a remove button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayerRow(
  payer: PayerItem,
  position: Int,
  currencyCode: String,
  currencySymbol: StringResource?,
  amountPlaceholder: String,
  callbacks: ExpenseFormCallbacks,
  amountFocusRequester: FocusRequester,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PlainAvatar(payer.avatar, size = 40)
    var expanded by remember { mutableStateOf(false) }
    val menuLabel = stringResource(Res.string.expense_form_payer, position)
    ExposedDropdownMenuBox(
      expanded = expanded,
      onExpandedChange = { expanded = it },
      modifier = Modifier.weight(1f),
    ) {
      TextField(
        value = payer.name,
        onValueChange = {},
        modifier = Modifier
          .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
          .fillMaxWidth()
          .semantics { contentDescription = menuLabel },
        readOnly = true,
        singleLine = true,
        trailingIcon = {
          Icon(
            painter = painterResource(Res.drawable.ic_arrow_drop_down),
            contentDescription = null,
            modifier = Modifier.rotate(if (expanded) 180f else 0f),
          )
        },
      )
      ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        payer.choices.forEach { choice ->
          DropdownMenuItem(
            text = { Text(choice.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { PlainAvatar(choice.avatar, size = 28) },
            onClick = {
              callbacks.onPayerChange(payer.key, choice.id)
              expanded = false
            },
          )
        }
      }
    }
    val amountLabel = stringResource(Res.string.expense_form_amount_paid_by, payer.name)
    val amountInvalid = stringResource(Res.string.expense_form_amount_invalid)
    val amountStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End, fontFeatureSettings = "tnum")
    val amountState = rememberTextFieldState(payer.amountText)
    val onAmountChange by rememberUpdatedState(callbacks.onAmountChange)
    LaunchedEffect(amountState) {
      snapshotFlow { amountState.text.toString() }.drop(1).collect { onAmountChange(payer.key, it) }
    }
    // Takes in text the form sets itself, e.g. when an expense loads.
    LaunchedEffect(payer.amountText) {
      if (amountState.text.toString() != payer.amountText) amountState.setTextAndPlaceCursorAtEnd(payer.amountText)
    }
    TextField(
      state = amountState,
      modifier = Modifier
        .width(112.dp)
        .focusRequester(amountFocusRequester)
        .semantics {
          contentDescription = amountLabel
          if (payer.isAmountInvalid) error(amountInvalid)
        },
      textStyle = amountStyle,
      placeholder = {
        Text(
          text = amountPlaceholder,
          modifier = Modifier.fillMaxWidth(),
          style = amountStyle,
        )
      },
      prefix = { Text(currencySymbol?.let { stringResource(it) } ?: currencyCode) },
      isError = payer.isAmountInvalid,
      lineLimits = TextFieldLineLimits.SingleLine,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
    )
    if (payer.removable) {
      IconButton(onClick = { callbacks.onRemovePayer(payer.key) }, modifier = Modifier.size(32.dp, 40.dp)) {
        Icon(
          painter = painterResource(Res.drawable.ic_do_not_disturb_on),
          contentDescription = stringResource(Res.string.expense_form_remove_payer, payer.name),
          modifier = Modifier.size(20.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ForWhomSection(state: ExpenseFormState, callbacks: ExpenseFormCallbacks) {
  Column {
    SectionHeader(stringResource(Res.string.expense_form_for_whom), Modifier.padding(bottom = 4.dp)) {
      TextButton(onClick = callbacks.onToggleAll) {
        Text(
          stringResource(if (state.allChecked) Res.string.expense_form_clear_all else Res.string.expense_form_select_all),
        )
      }
    }
    state.beneficiaries.forEach { beneficiary ->
      BeneficiaryRow(beneficiary, onToggle = { callbacks.onBeneficiaryToggle(beneficiary.id) })
    }
    // Lined up with the names: checkbox (40) + gap (12).
    val footerModifier = Modifier.padding(start = 52.dp, top = 4.dp)
    if (state.checkedCount == 0) {
      Text(
        text = stringResource(Res.string.expense_form_nobody),
        modifier = footerModifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    } else {
      Text(
        text = pluralStringResource(Res.plurals.expense_form_split_between, state.checkedCount, state.checkedCount),
        modifier = footerModifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/** The whole row toggles; the checkbox only shows the state. */
@Composable
private fun BeneficiaryRow(beneficiary: BeneficiaryItem, onToggle: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(56.dp)
      .toggleable(value = beneficiary.checked, role = Role.Checkbox, onValueChange = { onToggle() }),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
      Checkbox(checked = beneficiary.checked, onCheckedChange = null)
    }
    PlainAvatar(beneficiary.avatar, size = 36)
    Text(
      text = beneficiary.name,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    val share = beneficiary.share
    Text(
      text = share?.format() ?: stringResource(Res.string.expense_form_no_share),
      style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
      color = if (share != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/** A standalone avatar: no ring, since it doesn't overlap anything. */
@Composable
private fun PlainAvatar(avatar: Avatar, size: Int) {
  ParticipantAvatar(
    initials = avatar.initials,
    containerColor = avatar.containerColor,
    contentColor = avatar.contentColor,
    size = size.dp,
    borderWidth = 0.dp,
  )
}

private fun previewAvatar(initials: String, container: Long, content: Long) =
  Avatar(initials, Color(container), Color(content))

internal val PreviewExpenseFormState: ExpenseFormState
  get() {
    val ana = previewAvatar("AL", 0xFFFFD8E4, 0xFF3E001D)
    val luis = previewAvatar("LM", 0xFFD3E3FD, 0xFF041E49)
    val sofia = previewAvatar("SR", 0xFFC4EED0, 0xFF0A3818)
    val diego = previewAvatar("DP", 0xFFFFDDB3, 0xFF3D2400)
    fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)
    return ExpenseFormState(
      icons = listOf(
        ExpenseIconOption("Receipt", Res.drawable.ic_receipt_long, Res.string.expense_icon_general, selected = false),
        ExpenseIconOption("Drinks", Res.drawable.ic_local_bar, Res.string.expense_icon_drinks, selected = true),
      ),
      selectedIcon = Res.drawable.ic_local_bar,
      name = "Mezcal tasting",
      date = LocalDate(2024, 11, 8),
      currencyCode = "MXN",
      currencySymbol = Res.string.currency_symbol_mxn,
      total = mxn(240_000),
      amountPlaceholder = "0.00",
      payers = listOf(
        PayerItem(1, "ana", "Ana López", ana, "1400.00", emptyList(), removable = true),
        PayerItem(2, "sofia", "Sofía Ruiz", sofia, "1000.00", emptyList(), removable = true),
      ),
      canAddPayer = true,
      beneficiaries = listOf(
        BeneficiaryItem("ana", "Ana López", ana, checked = true, share = mxn(80_000)),
        BeneficiaryItem("luis", "Luis Méndez", luis, checked = true, share = mxn(80_000)),
        BeneficiaryItem("sofia", "Sofía Ruiz", sofia, checked = true, share = mxn(80_000)),
        BeneficiaryItem("diego", "Diego Paredes", diego, checked = false, share = null),
      ),
      allChecked = false,
      checkedCount = 3,
    )
  }

@Composable
private fun ExpenseFormContentPreviewContent() {
  Surface { ExpenseFormContent(PreviewExpenseFormState, ExpenseFormCallbacks(), focusNameOnOpen = false) }
}

@Preview
@Composable
private fun ExpenseFormContentLightPreview() {
  KokoTheme(darkTheme = false) { ExpenseFormContentPreviewContent() }
}

@Preview
@Composable
private fun ExpenseFormContentDarkPreview() {
  KokoTheme(darkTheme = true) { ExpenseFormContentPreviewContent() }
}
