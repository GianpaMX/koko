# Koko: design reference

Koko is an expense-sharing app. These files are the source of the design mockups. Read them as a **spec**, not as code to port: rebuild each screen natively in Jetpack Compose with Material 3 and adaptive layouts (window size classes).

> **Replacing an older export?** Delete the old `design/` folder before unzipping. New since the last export: `Receipt.dc.html` and `History.dc.html`, plus receipts, group history, the ⋮ menu, "Mark paid" and the moved Join button on tablet landscape and desktop.

## Folder layout

- `design/*.dc.html`: the **screen sources**. These hold the real layout, styling and logic.
- `design/sizes/*.dc.html`: **size placements** only. Each shows a source screen at one size, with some options (see "Adaptive layouts"). They contain no design of their own.

## Screens (phone portrait, 390×844)

| File | Screen | Notes |
|---|---|---|
| `Welcome.dc.html` | First launch (also the "no groups yet" state) | Koko lockup, headline. **Pick a starting point** (Trip, Home, Night out, Event) opens New group with that icon selected and the name filled in; "Blank group" opens it empty. **Joining an existing group?** → Join opens the *Join a group* dialog (Link field; Join disabled until a link is pasted). |
| `Main.dc.html` | Groups | Top app bar: logo, **link (Join a group)**, search, settings. Group cards: icon, name, description, avatars, currency, total spent. Extended FAB "New group". |
| `NewGroup.dc.html` | New group | Icon picker, name, description, currency, participants (initials + color), **"Who are you?"** chips; "Create" disabled until "me" is chosen. Optional `template` preselects icon and name. |
| `EditGroup.dc.html` | Edit group | Same form, prefilled. "You are" chips change "me". Participants with expenses can't be removed. "Delete group". |
| `Group.dc.html` | Group details | Top bar: back, name, **receipt** (group receipt), **share**, **⋮ menu → Group history, Edit group**. Header: icon, description, currency, avatars, total. Tabs **Expenses / Balances** switch in place. **Expenses**: rows with icon, name, date, amount, legend "payers → beneficiaries"; FAB "Add expense". **Balances**: "Who paid what" rows (tap → Balance details), "How to settle up" with "x of y settled" and **Mark paid** per transfer; FAB **"Receipt"** (balances receipt). Holds the data for all 4 sample groups (`groupId`). |
| `Receipt.dc.html` | Receipts (3 kinds) | Paper receipt in a full screen / dialog: header (back, title, share), white paper with zig-zag edges, monospace text, dashed and double rules, koko logo at the bottom. Kinds: **Group receipt** (every expense: name, date, payer initials → all/beneficiaries, amount; TOTAL), **Balances receipt** (who paid what with net per person, how to settle up with settled count; TOTAL SPENT), **Balance details** (one person: PAID rows + total, THEIR SHARE rows "1 of N · date" + total; Paid / Share / GETS BACK or OWES). The paper stays white in dark mode so it shares well as an image. |
| `History.dc.html` | Group history | List grouped by day; each entry: author avatar, "X added Y · amount" / "X changed …", optional detail line, time. (Mockup entries are generated from the sample expenses.) |
| `EmptyGroup.dc.html` | Group details, no expenses yet | Header and tabs, total $0.00, centered empty state. |
| `NewExpense.dc.html` | New expense | Name, date, auto total. **Paid by**: one or more payer rows. **For whom**: checkbox per participant, all checked, live equal share. |
| `EditExpense.dc.html` | Edit expense | Same, prefilled, plus delete. |
| `Balances.dc.html` | *(outdated)* | Old standalone Balances screen. Superseded by the Balances tab inside `Group.dc.html`. |

In the mockup the expense form always lists the Oaxaca trip's 4 participants. In the app it uses the current group's participants and currency.

## Adaptive layouts

| Window | Size in mockup | Welcome | Groups | Group details | New/Edit group, New/Edit expense, Receipts, History |
|---|---|---|---|---|---|
| Phone portrait (compact) | 390×844 | `Welcome` | `Main` (1 column) | `Group` | full screen |
| Phone landscape (compact height) | 844×390 | `WelcomeL`: two columns | `Main`, 2 columns, large title hidden | `Group`, summary in top bar subtitle | full screen, content centered |
| Tablet portrait (medium) | 800×1280 | `WelcomeTablet`: centered column | `Main`, 2 columns | `Group`, content max 720 dp | full screen, content centered (forms max 600 dp, receipt paper max 400 dp) |
| Tablet landscape (expanded) | 1280×800 | `WelcomeWide` | **`GroupsWide`: list-detail** | right pane of `GroupsWide` | **dialogs** over list-detail (group forms 440 dp; expense forms, receipts, history 480 dp) |
| Desktop | fluid, shown at 1440×900 | `WelcomeWide` | `GroupsWide` | right pane | dialogs |

Rules:

- **Join a group button**: in the **top app bar** on phone, phone landscape and tablet portrait. In list-detail (tablet landscape, desktop) it sits **next to "New group"** in the groups list header, and the top bar keeps only the logo and settings.
- **Single pane** (compact/medium): one screen at a time, content centered with a max width, group cards 2 columns from 600 dp.
- **List-detail** (expanded): groups list on the left (≈340 dp), selected group on the right in a rounded outlined pane with no back arrow.
- **Dialogs on large screens**: New/Edit group, New/Edit expense, Join, the three receipts and Group history open as modal dialogs; closing keeps the selected group.

`design/sizes/` naming: `P*` = phone portrait, `*L` = phone landscape, `*T` = tablet portrait, `*TL` = tablet landscape, `*D` = desktop. `Rcpt*` = receipts (Group, Bal = balances, Person = balance details).

## How to read a file

- **Layout and styling** are in the markup between `<x-dc>` and `</x-dc>`. Inline px = dp. `{{c.xxx}}` is a color role. `max(16px, calc(50% - 300px))` padding means "center content at max 600 dp".
- **Behavior and data** are in `<script type="text/x-dc">`, `renderVals()`: state, sample data (`groupsData()`), derived values (`balances()`: totals, shares, net, settle-up moves) and handlers. In `Group.dc.html`, `buildReceipt()` and `buildHistory()` show exactly what each receipt and history entry contains.
- `<sc-for>` = list, `<sc-if>` = conditional content. `<dc-import name="X" …>` = "show screen X here with these arguments" (a dialog, a pane, a full-screen overlay).
- Icons: Material Symbols Outlined by name. UI font: Roboto Flex. Receipt text: JetBrains Mono (any monospace works).

### Navigation

Welcome → starting point → New group → Group details (empty) → Add expense.
Groups → group → Group details (Expenses ⇄ Balances) → expense → Edit expense.
Group details → receipt icon → Group receipt. Balances tab → "Receipt" → Balances receipt. Balances row → Balance details.
Group details → ⋮ → Group history / Edit group. Share → system share sheet (not designed).
Groups (top bar or list header) / Welcome → Join → Join dialog → Group details.

## Brand

- **Logo:** two overlapping circles (left `#252B35`, right `#A99BDB`, lavender on top) + lowercase **koko** wordmark in Manrope Bold (letter-spacing ≈ −0.055em). Full lockup adds "Share the good stuff." in Inter Medium. Use the official vector asset.
- Lockup on Welcome; symbol + wordmark in the Groups top bar and at the bottom of every receipt.
- Dark mode proposal (needs sign-off): navy circle and wordmark → `#E9E5F5`, lavender unchanged (`ink` / `brand`).

## Color roles → Compose `ColorScheme`

`scheme()` approximates Material dynamic color for the mockup only. **Don't port it.** Use `dynamicLightColorScheme` / `dynamicDarkColorScheme` on Android 12+, fallback from brand seed **`#A99BDB`**.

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
| `ink`, `brand` | Fixed logo colors (not in `ColorScheme`) |

Receipt paper uses fixed colors: paper `#FFFFFF`, text `#1D1B20`, muted `#625B71`, negative `#B3261E`, rules `#79747E` / `#49454F`. Participant avatar colors are user-chosen, not from the scheme.

## Data model implied by the design

- **Group**: id, name, description, icon, currency (code, name, symbol), participants, `meParticipantId`, invite link.
- **Participant**: id, name, color; initials from the name.
- **Expense**: id, name, icon, date, `payers: [{participantId, amount}]`, `beneficiaryIds` (equal split).
- **Settlement**: from, to, amount, `settledAt` (for "Mark paid" and "x of y settled").
- **History event**: author, timestamp, type (expense added/changed/deleted, group changed, participant added…), summary and optional detail (e.g. "Currency: MXN → GBP").
- Money in integer minor units. Balances: net = paid − share; settle-up = greedy matching of debtors to creditors.
