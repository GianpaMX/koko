# Koko: design reference

Koko is an expense-sharing app. These files are the source of the design mockups. Each `*.dc.html` file is one phone screen (390×844 dp). Read them as a **spec**, not as code to port. Rebuild each screen natively in Jetpack Compose with Material 3.

> **Replacing an older export?** Delete the old `design/` folder before unzipping. `AddParticipant.dc.html` no longer exists: participants are now added from New group / Edit group.

## Screens

| File | Screen | Notes |
|---|---|---|
| `Welcome.dc.html` | First launch | Koko lockup, headline. **Pick a starting point** (Trip, Home, Night out, Event) opens New group with that icon selected and the name filled in. "Blank group" opens it empty. **Joining an existing group?** → Join opens the *Join a group* dialog (Link field; Join disabled until a link is pasted). |
| `Main.dc.html` | Group list | Logo in the top bar, plus a **link** icon (opens the same Join dialog), search and settings. Group cards: icon, name, description, overlapping participant avatars, currency, total spent. Extended FAB "New group". |
| `NewGroup.dc.html` | New group (full-screen dialog) | Icon picker, name, description, currency, participants (add by name; avatar = initials + color, tap to cycle color), **"Who are you?"** chips. "Create" is disabled until a participant is chosen as "me". Accepts an optional `template` (`trip`, `home`, `night`, `event`, `blank`) that preselects the icon and fills in the name, starting with no participants. |
| `EditGroup.dc.html` | Edit group | Same as New group, prefilled. "You are" chips change who "me" is. Participants who have expenses can't be removed (lock icon). New participants are added here. "Delete group" button. |
| `Group.dc.html` | Group: Expenses tab | Top bar: back, name, **share**, edit. Header: icon, description, currency, participant avatars, total spent. Primary tabs: Expenses / Balances. Expense row: category icon, name, date, amount, legend "payer avatars → beneficiary avatars". Extended FAB "Add expense". |
| `EmptyGroup.dc.html` | Group: no expenses yet | Same header and tabs as above. Total $0.00 and a centered empty state (receipt icon, "No expenses yet", helper text). Extended FAB "Add expense". |
| `Balances.dc.html` | Group: Balances tab | Same top bar and header. Per participant: paid, spent (share), net (+ gets back / − owes) with a diverging bar. "How to settle up": suggested transfers (fewest payments) with a "Mark paid" toggle. |
| `NewExpense.dc.html` | New expense | Name, date, auto total. **Paid by**: one or more payer rows (participant + amount), "Add payer", remove. **For whom**: checkbox per participant, all checked by default, select all / clear, live equal share per person. Error if nobody is checked. |
| `EditExpense.dc.html` | Edit expense | Same as New expense, prefilled (Mezcal tasting: Ana 1,400 + Sofía 1,000, split between all 4), plus delete. |

### Navigation

Welcome → (starting point) New group → Group · no expenses → Add expense.
Groups → group card → Group (Expenses ⇄ Balances) → expense → Edit expense.
Groups / Welcome → link / Join → Join dialog → Group.
Group → edit → Edit group. Group → share → system share sheet with the group's invite link (not designed yet).

## How to read a file

- **Layout and styling** are in the markup between `<x-dc>` and `</x-dc>`. Inline styles give exact sizes in px (treat as dp), radii, gaps and type sizes. `{{c.xxx}}` is a color role (see below).
- **Behavior and data** are in the `<script type="text/x-dc">` block, in `renderVals()`: the state, sample data, derived values (totals, shares, balances, settle-up algorithm) and event handlers.
- `<sc-for>` is a list, and `<sc-if>` is conditional content (dialogs, disabled/enabled buttons).
- `<dc-import name="NewGroup" template="…">` in Welcome means "open New group with this template". Treat it as navigation with an argument.
- Icons are Material Symbols Outlined, referenced by name (for example `receipt_long`, `share`, `link`). In Compose, use the matching `Icons.Outlined.*` / `Icons.Filled.*` or the Material Symbols font.
- UI font: Roboto Flex. Use the M3 type scale (`MaterialTheme.typography`) where the px values match a role.

## Brand

- **Logo:** two overlapping circles (left `#252B35` navy, right `#A99BDB` lavender, lavender on top) plus the lowercase **koko** wordmark in Manrope Bold (letter-spacing ≈ −0.055em). The full lockup adds the tagline "Share the good stuff." in Inter Medium. Use the official SVG/vector asset in the app, not the inline drawing in these files.
- The lockup appears on Welcome. The symbol + wordmark appears in the top bar of Groups only. Other screens use a standard back/close top bar.
- **Dark mode (proposal, needs brand sign-off):** the navy circle and the wordmark switch to `#E9E5F5`, and the lavender circle stays the same. These are the `ink` / `brand` values in `scheme()`.

## Color roles → Compose `ColorScheme`

The `scheme()` method in each file is an approximation of Material dynamic color, used only for the mockup. **Don't port it.** On Android 12+ use `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`. On older devices, use a fallback scheme generated from the brand seed **`#A99BDB`** (for example with material-color-utilities or the Material Theme Builder).

| Mockup | ColorScheme |
|---|---|
| `pri` / `onPri` | `primary` / `onPrimary` |
| `priC` / `onPriC` | `primaryContainer` / `onPrimaryContainer` |
| `sec`, `secC` / `onSecC` | `secondary`, `secondaryContainer` / `onSecondaryContainer` |
| `ter`, `terC` / `onTerC` | `tertiary`, `tertiaryContainer` / `onTertiaryContainer` |
| `sf` / `on` | `surface` / `onSurface` |
| `onV` | `onSurfaceVariant` |
| `ol` / `olV` | `outline` / `outlineVariant` |
| `s0` … `s4` | `surfaceContainerLowest`, `Low`, `surfaceContainer`, `High`, `Highest` |
| `err`, `errC` / `onErrC` | `error`, `errorContainer` / `onErrorContainer` |
| `ink`, `brand` | Fixed brand colors for the logo only (not part of `ColorScheme`) |

Participant avatar colors are fixed per participant (user-chosen). They don't come from the scheme.

## Data model implied by the design

- **Group**: id, name, description, icon, currency, participants, `meParticipantId`, invite link.
- **Participant**: id, name, color. Initials are derived from the name: first letters of the first two words, or the first two letters of a single word.
- **Expense**: id, name, icon, date, `payers: [{participantId, amount}]`, `beneficiaryIds` (split equally).
- Store money as integer minor units (cents), not floating point.
- Balances: net = paid − share. Settle up = greedy matching of debtors to creditors.
- Joining by link implies groups sync between members' devices (backend not designed here).
