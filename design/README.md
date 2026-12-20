# Koko: design reference

Koko is an expense-sharing app. These files are the source of the design mockups. Read them as a **spec**, not as code to port: rebuild each screen natively in Jetpack Compose with Material 3 and adaptive layouts (window size classes).

> **Replacing an older export?** Delete the old `design/` folder before unzipping. Compared with the previous export: `AddParticipant.dc.html` is gone, there are wide-screen sources (`WelcomeL`, `WelcomeTablet`, `WelcomeWide`, `GroupsWide`), `sizes/` shows every screen at every size, and New/Edit expense now resize and open as dialogs on large screens.

## Folder layout

- `design/*.dc.html`: the **screen sources**. These hold the real layout, styling and logic.
- `design/sizes/*.dc.html`: **size placements** only. Each one shows a source screen at a given size with some options (see "Adaptive layouts" below). They contain no design of their own: use them to see which source and options apply at each size.

## Screens (phone portrait, 390×844)

| File | Screen | Notes |
|---|---|---|
| `Welcome.dc.html` | First launch (also the empty state: no groups yet) | Koko lockup, headline. **Pick a starting point** (Trip, Home, Night out, Event) opens New group with that icon selected and the name filled in. "Blank group" opens it empty. **Joining an existing group?** → Join opens the *Join a group* dialog (Link field; Join disabled until a link is pasted). |
| `Main.dc.html` | Groups | Logo in the top bar, plus **link** (opens the Join dialog), search and settings. Group cards: icon, name, description, overlapping participant avatars, currency, total spent. Extended FAB "New group". |
| `NewGroup.dc.html` | New group | Icon picker, name, description, currency, participants (add by name; avatar = initials + color, tap to cycle color), **"Who are you?"** chips. "Create" is disabled until a participant is chosen as "me". Optional `template` (`trip`, `home`, `night`, `event`, `blank`) preselects the icon and fills in the name. |
| `EditGroup.dc.html` | Edit group | Same as New group, prefilled. "You are" chips change who "me" is. Participants who have expenses can't be removed (lock icon). New participants are added here. "Delete group" button. |
| `Group.dc.html` | Group details | Top bar: back, name, **receipt**, **share** (the link to join), ⋮ menu (history, edit); the mockup still has edit. Header: icon, description, currency, participant avatars, total spent. Tabs: Expenses / Balances. Expense row: category icon, name, date, amount, legend "payer avatars → beneficiary avatars". Extended FAB "Add expense". Holds the data for all 4 sample groups (`groupId`). |
| `EmptyGroup.dc.html` | Group details, no expenses yet | Same header and tabs, total $0.00, centered empty state (receipt icon, "No expenses yet", helper text). |
| `Balances.dc.html` | Group details, Balances tab | Per participant: paid, spent (share), net (+ gets back / − owes) with a diverging bar. "How to settle up": suggested transfers (fewest payments) with a "Mark paid" toggle. |
| *(no mockup)* | Expense details | The expense as a paper receipt: torn edges, monospaced text, payers, equal shares, total, Koko logo. Share as an image; Edit. |
| *(no mockup)* | Balance details | Same receipt style, opened by tapping someone on the Balances tab: what they paid, their share of each expense, recorded payments, and the net it adds up to. Expense lines open Expense details. Share as an image. |
| *(no mockup)* | Group receipt | Same receipt style, opened from Group details' top bar: the group's description, every expense with its date and the initials of who paid → for whom ("AL, SR → LM", or "AL → all"), and the total. Expense lines open Expense details. Share as an image. |
| *(no mockup)* | Balances receipt | Same receipt style, opened from the Balances tab's extended FAB "Receipt": what everyone paid and spent and their net, then every payment (those made say "Settled") and the total spent. Share as an image. |
| *(no mockup)* | History | Opened from Group details' ⋮ menu: who did what and when (expenses, payments, group changes, access), newest first, under a heading per day, with what changed before and after. Entries about an expense that's still there open it. Done offline: when it was done and when it synced. An expense's own history goes under its receipt, outside the paper and the shared image. |
| `NewExpense.dc.html` | New expense | Full screen on phone; dialog on expanded widths. Name, date, auto total. **Paid by**: one or more payer rows (participant + amount). **For whom**: checkbox per participant, all checked by default, live equal share. Error if nobody is checked. |
| `EditExpense.dc.html` | Edit expense | Same as New expense, prefilled, plus delete. |

In the mockup the expense form always lists the Oaxaca trip's 4 participants. In the app it uses the current group's participants and currency.

## Adaptive layouts

| Window | Size in mockup | Welcome | Groups | Group details | New / Edit group | New / Edit expense |
|---|---|---|---|---|---|---|
| Phone portrait (compact) | 390×844 | `Welcome` | `Main` (1 column) | `Group` | full screen | full screen |
| Phone landscape (compact height) | 844×390 | `WelcomeL`: two columns (brand · starting points + Join) | `Main` with `cols=2`; large "Groups" title hidden | `Group`, compact: group summary moved into the top bar subtitle | full screen, form centered | full screen, form centered |
| Tablet portrait (medium) | 800×1280 | `WelcomeTablet`: centered column, 4 starting points in a row | `Main` with `cols=2` | `Group`, content centered at max 720 dp | full screen, form centered at max 600 dp | full screen, form centered at max 600 dp |
| Tablet landscape (expanded) | 1280×800 | `WelcomeWide`: brand panel + "Get started" panel | **`GroupsWide`: list-detail** (the join button is next to "New group", not in the top bar as in the mockup) | right pane of `GroupsWide` (`Group` with `pane`) | **dialog** (440 dp wide) over list-detail | **dialog** (480 dp wide) over list-detail |
| Desktop (expanded/large) | fluid, shown at 1440×900 | `WelcomeWide` | `GroupsWide` | right pane | dialog | dialog |

Rules behind it:

- **Single pane** (compact/medium): one screen at a time. Content is centered with a max width (form ≈ 600 dp, lists ≈ 720 dp) instead of stretching, and group cards go 2 columns from 600 dp wide.
- **List-detail** (expanded): groups list on the left (≈ 340 dp, "New group" button in its header), selected group on the right in a rounded, outlined pane. The pane has no back arrow, and its Expenses/Balances tabs switch in place. Search, join and settings sit in the top app bar.
- **Dialogs on large screens**: New group, Edit group, New expense, Edit expense and Join open as modal dialogs over the list-detail screen instead of full screen. Close/Save dismiss the dialog and keep the selected group. In the detail pane, "Add expense" and tapping an expense open the expense dialogs.
- **Phone landscape**: anything tall is split into two columns or condensed into the top bar, because only 390 dp of height is available.

## How to read a file

- **Layout and styling** are in the markup between `<x-dc>` and `</x-dc>`. Inline styles give exact sizes in px (treat as dp), radii, gaps and type sizes. `{{c.xxx}}` is a color role (see below). `max(16px, calc(50% - 300px))` padding means "center the content at max 600 dp wide".
- **Behavior and data** are in the `<script type="text/x-dc">` block, in `renderVals()`: state, sample data (`groupsData()`), derived values (`balances()` computes totals, shares, net and the settle-up moves) and event handlers.
- `<sc-for>` is a list, and `<sc-if>` is conditional content (dialogs, enabled/disabled buttons, compact vs full layout).
- `<dc-import name="X" prop="…">` embeds screen X with those options: treat it as "show screen X here, with these arguments" (for example a dialog, or the detail pane).
- Dates include the year, everywhere: "Sat, Nov 9, 2024", and "Nov 9, 2024" in the date field. The mockups leave it out.
- Icons are Material Symbols Outlined, referenced by name. UI font: Roboto Flex. Use the M3 type scale where the px values match a role.

### Navigation

Welcome → starting point → New group → Group details (empty) → Add expense.
Groups → group → Group details (Expenses ⇄ Balances) → expense → Edit expense.
Balances → person → Balance details → expense.
Group details → receipt → Group receipt → expense.
Group details → Balances → FAB → Balances receipt.
Group details → ⋮ → History → expense.
Groups / Welcome → link / Join → Join dialog → Group details.
Group details → ⋮ → Edit group. Group details → share → system share sheet with the invite link (not designed yet).

## Brand

- **Logo:** two overlapping circles (left `#252B35` navy, right `#A99BDB` lavender, lavender on top) plus the lowercase **koko** wordmark in Manrope Bold (letter-spacing ≈ −0.055em). The full lockup adds "Share the good stuff." in Inter Medium. Use the official vector asset in the app.
- The lockup appears on Welcome (all sizes). The symbol + wordmark appears in the top bar of Groups only.
- **Dark mode (proposal, needs brand sign-off):** the navy circle and the wordmark switch to `#E9E5F5`, and the lavender circle stays the same (`ink` / `brand` in `scheme()`).

## Color roles → Compose `ColorScheme`

`scheme()` approximates Material dynamic color for the mockup only. **Don't port it.** Use `dynamicLightColorScheme` / `dynamicDarkColorScheme` on Android 12+, and a fallback generated from brand seed **`#A99BDB`**.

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
| `ink`, `brand` | Fixed brand colors for the logo only |

Participant avatar colors are fixed per participant (user-chosen). They don't come from the scheme.

## Data model implied by the design

- **Group**: id, name, description, icon, currency (code, name, symbol), participants, `meParticipantId`, invite link.
- **Participant**: id, name, color. Initials are derived from the name: first letters of the first two words, or the first two letters of a single word.
- **Expense**: id, name, icon, date, `payers: [{participantId, amount}]`, `beneficiaryIds` (split equally).
- Store money as integer minor units (cents), not floating point.
- Balances: net = paid − share. Settle up = greedy matching of debtors to creditors (`balances()` in any screen file).
- Joining by link implies groups sync between members' devices (backend not designed here).
