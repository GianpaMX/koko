# Expense sharing app: design reference

These files are the source of the design mockups. Each `*.dc.html` file is one phone screen (390×844
dp). Read them as a **spec**, not as code to port. Rebuild each screen natively in Jetpack Compose
with Material 3.

## Screens

| File                     | Screen                               | Notes                                                                                                                                                                                                                                                 |
|--------------------------|--------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `Main.dc.html`           | Group list                           | Cards: icon, name, description, overlapping participant avatars, currency, total spent. Extended FAB "New group".                                                                                                                                     |
| `NewGroup.dc.html`       | New group (full-screen dialog)       | Icon picker, name, description, currency dropdown, participants (add by name; avatar = initials + color, tap to cycle color), **"Who are you?"** chips. "Create" is disabled until a participant is chosen as "me".                                   |
| `EditGroup.dc.html`      | Edit group                           | Same as New group, prefilled. "You are" chips change who "me" is. Participants who have expenses can't be removed (lock icon). "Delete group" button.                                                                                                 |
| `Group.dc.html`          | Group: Expenses tab                  | Header (icon, description, currency, avatars + add-participant button, total). Primary tabs: Expenses / Balances. Expense row: category icon, name, date, amount, legend "payer avatars → beneficiary avatars". Extended FAB "Add expense".           |
| `Balances.dc.html`       | Group: Balances tab                  | Per participant: paid, spent (share), net (+ gets back / − owes) with a diverging bar. "How to settle up": suggested transfers (fewest payments) with a "Mark paid" toggle.                                                                           |
| `AddParticipant.dc.html` | Add participant (full-screen dialog) | Live initials preview, name field, 8 avatar colors, existing members.                                                                                                                                                                                 |
| `NewExpense.dc.html`     | New expense                          | Name, date, auto total. **Paid by**: one or more payer rows (participant + amount), "Add payer", remove. **For whom**: checkbox per participant, all checked by default, select all / clear, live equal share per person. Error if nobody is checked. |
| `EditExpense.dc.html`    | Edit expense                         | Same as New expense, prefilled (Mezcal tasting: Ana 1,400 + Sofía 1,000, split between all 4), plus delete.                                                                                                                                           |

## How to read a file

- **Layout and styling** are in the markup between `<x-dc>` and `</x-dc>`. Inline styles give exact
  sizes in px (treat as dp), radii, gaps and type sizes. `{{c.xxx}}` is a color role (see below).
- **Behavior and data** are in the `<script type="text/x-dc">` block, in `renderVals()`: the state,
  sample data, derived values (totals, shares, balances, settle-up algorithm) and event handlers.
- `<sc-for>` is a list, and `<sc-if>` is conditional content.
- Icons are Material Symbols Outlined, referenced by name (for example `receipt_long`,
  `person_add`). In Compose, use the matching `Icons.Outlined.*` / `Icons.Filled.*` or the Material
  Symbols font.
- Font: Roboto Flex. Use the M3 type scale (`MaterialTheme.typography`) rather than the px values
  where they match a role.

## Color roles → Compose `ColorScheme`

The `scheme()` method in each file is an approximation of Material dynamic color, used only for the
mockup. **Don't port it.** On Android 12+ use `dynamicLightColorScheme(context)` /
`dynamicDarkColorScheme(context)`. On older devices, use a fallback scheme generated from seed
`#2E7D5B` (for example with material-color-utilities or the Material Theme Builder).

| Mockup                   | ColorScheme                                                            |
|--------------------------|------------------------------------------------------------------------|
| `pri` / `onPri`          | `primary` / `onPrimary`                                                |
| `priC` / `onPriC`        | `primaryContainer` / `onPrimaryContainer`                              |
| `sec`, `secC` / `onSecC` | `secondary`, `secondaryContainer` / `onSecondaryContainer`             |
| `ter`, `terC` / `onTerC` | `tertiary`, `tertiaryContainer` / `onTertiaryContainer`                |
| `sf` / `on`              | `surface` / `onSurface`                                                |
| `onV`                    | `onSurfaceVariant`                                                     |
| `ol` / `olV`             | `outline` / `outlineVariant`                                           |
| `s0` … `s4`              | `surfaceContainerLowest`, `Low`, `surfaceContainer`, `High`, `Highest` |
| `err`, `errC` / `onErrC` | `error`, `errorContainer` / `onErrorContainer`                         |

Participant avatar colors are fixed per participant (user-chosen). They don't come from the scheme.

## Data model implied by the design

- **Group**: id, name, description, icon, currency, participants, `meParticipantId`.
- **Participant**: id, name, color. Initials are derived from the name: first letters of the first
  two words, or the first two letters of a single word.
- **Expense**: id, name, icon, date, `payers: [{participantId, amount}]`, `beneficiaryIds` (split
  equally).
- Store money as integer minor units (cents), not floating point.
- Balances: net = paid − share. Settle up = greedy matching of debtors to creditors.
