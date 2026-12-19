# GulaMacro Design System

Retro-playful, teal–gold–coral visual language for an automation app.

Code source of truth: `app/src/main/java/id/gulamacro/ui/theme/`.

---

## Colors

| Token | Hex | Use in GulaMacro |
|---|---|---|
| Teal | `#2BA8A2` | App icon background, logo badge and card glow. Too light for text |
| Teal Dark | `#187A75` | `primary`: switches, text buttons, headlines, the macro tree. Dark enough for readable text |
| Teal BG | `#E8F6F5` | `primaryContainer`: subtle tinted areas |
| Gold | `#FFD23F` | `secondary`: main call to action (add/save macro), highlights |
| Gold Light | `#FFE47A` | `secondaryContainer`: soft highlight, "running" state |
| Gold Dark | `#E6B800` | Gold depth |
| Coral | `#EF6C4A` | `tertiary`: warnings, failed macro state |
| Coral Light | `#FF8A6A` | Soft coral tints |
| Coral Dark | `#D45233` | Coral depth |
| Cream | `#FFF8E7` | `surfaceVariant`: input fields |
| Sky Blue | `#5DADE2` | Info states |
| Surface Base | `#EFF8F7` | `background`: page background |
| Surface Card | `#FFFFFF` | `surface`: cards |
| Success | `#27AE60` | Completed run in the execution log |
| Error | `#C0392B` | `error`. Dark enough for readable text |
| Outline | `#6B8A88` | `outline`: switch borders and input lines, at least 3:1 on white and on the page background. |
| Outline Light | `#A9C4C1` | `outlineVariant`: chip borders, accent bar of disabled macros. |
| Ink | `#1F2D2C` | Body text (`onBackground`, `onSurface`, text on gold). |

Text and controls must reach WCAG AA contrast (4.5:1 for text, 3:1 for outlines) in both themes; `ThemeContrastTest` checks it.

### Dark theme

Follows the phone's setting, unless the user picks a theme in Settings.

| Token | Hex | Slot |
|---|---|---|
| Teal Light | `#5FD0C9` | `primary`, `onPrimaryContainer` |
| Night Base | `#101817` | `background` |
| Night Card | `#1A2524` | `surface`, dialogs, sheets and menus |
| Night Field | `#263331` | `surfaceVariant`: inputs; tracks of switched-off switches |
| Night Teal | `#1D3836` | `primaryContainer`: icon tiles |
| Night Gold | `#4D4219` | `secondaryContainer`: selected chips |
| Night Text | `#E1EBEA` | Text |
| Night Error | `#FF8A7A` | `error` |
| Night Outline / Soft | `#8AA5A2` / `#4A605D` | `outline` / `outlineVariant` |

Gold buttons and the status colors (success, coral, sky) are the same in both themes.

### Palettes

Users can pick other colors in Settings. Each palette in `ui/theme/Palettes.kt` has two colors: one for text, icons and surfaces, one for buttons and highlights. The light and dark schemes are calculated from them, and shades that would be hard to read are moved until they pass the contrast check. Status colors and the app icon stay the same.

## Typography

System font (Roboto), extra-bold headlines with slight letter spacing.

| Style | Android | Material3 slot |
|---|---|---|
| Display | 36 sp ExtraBold, +2 sp | `displaySmall` |
| h1 | 24 sp ExtraBold, +2 sp | `headlineMedium` |
| h2 | 18 sp ExtraBold, +1 sp | `titleLarge`, `headlineSmall` (dialog titles) |
| h3 | 16 sp Bold | `titleMedium` |
| body | 14 sp Medium | `bodyMedium`, `bodyLarge` |
| sm | 12 sp Medium | `bodySmall`, `labelMedium` |
| xs | 10 sp Medium | `labelSmall` |

## Spacing

Base unit 4 dp: xs 4, sm 8, md 12, lg 16, xl 24 dp.

## Corner radius

| Token | Android | Use | Material3 slot |
|---|---|---|---|
| sm | 4 dp | Tags | `extraSmall` |
| md | 8 dp | Inputs, small buttons | `small` |
| lg | 12 dp | Cards, panels, macro items | `medium` |
| xl | 16 dp | Hero cards, dialogs, bottom sheets, logo badge | `large`, `extraLarge` |
| round | 50% | Buttons, badges, chips | Material3 buttons are already pill-shaped |

## Elevation: colored glow

Interactive elements use colored shadows (`Modifier.shadow(spotColor = …, ambientColor = …)`, visible on Android 9+), never plain black:

- Card: teal at 10%, ~4 dp
- Primary CTA: gold at 40%, ~6 dp
- Warning/failed: coral at 35%, ~6 dp
- Info: sky blue at 30%, ~4 dp

## Components (GulaMacro mapping)

| Component | Spec |
|---|---|
| Buttons | Pill shape, min height **48 dp** (Android touch target), press scale 0.95 with a short bounce |
| Primary CTA | Gold fill, Ink text, gold glow |
| Header (macro list) | First item of the list, hidden during a search. One pill-shaped line that opens into the form on tap; Back or ✕ closes it. Primary fill in the light theme, `primaryContainer` in the dark one. A picture of the user fills the open form instead, under a shade that keeps white text at 4.5:1 |
| New macro button | Gold "+" in the bottom corner. The only gold button on the list while the header is closed |
| Macro card | White, 12 dp radius, teal glow, no accent bar: the switch shows whether it is on. Two lines: the name, and "triggers → action names" in muted text. A third line appears only while it runs (`primary`) or when the last run failed (`error`). A long press opens a menu |
| Category title | Name only; the number of macros appears while it is folded |
| Plugin icons | `drawable/plugin_*`: own line icons on a 24-unit grid, 2-unit round strokes, Teal Dark, 24 dp, on a 36 dp Teal BG tile with 8 dp radius. Every trigger, constraint and action has one, unique within its list, always next to its name |
| Entry cards (editor) | Tap to edit; a ⋮ menu holds Move up, Move down, Duplicate and Remove, plus Move into Yes/No below an if block, Move out inside a branch, and Change condition on an if block, so the text keeps its space |
| Macro tree (editor) | Triggers, constraints, actions and "End" joined by a 2 dp Teal Dark line behind the cards. A "+" on the line adds a step at that place; an empty list shows one dashed card instead. A step from outside that uses an app, an address or something of the user asks for a look in `primary` text until it is opened. After a run, finished steps get a check mark, an "If" names the branch it took and a failed step shows why; the marks go away once the steps are edited |
| If block (editor) | Gold accent card with the condition; below it a Yes branch (solid line) and a No branch (dashed line), indented 20 dp per level. An arrow on the card folds the branches and shows how many steps are hidden; folding is never saved |
| Section titles (editor: Triggers / Constraints / Actions) | h2 title with a dot on the line, 1.5 dp dashed bottom border |
| Inputs | Filled, cream background, 8 dp radius, label inside, a bottom line instead of a border (`GulaTextField`). Times use Android's own picker; durations are a number with ms/sec/min chips |
| Step settings (editor) | Bottom sheet above the keyboard: icon and name, scrolling fields, then Cancel and a gold Done button |
| Plugin picker (editor) | Bottom sheet with a heading per group and, for long lists, a search field |
| Save bar (editor) | Save button fixed below the scrolling content and above the keyboard, with a hint while something is missing |
| Execution log row | Left accent bar: success green, coral for failed, interrupted or missed, sky blue for skipped. Result, then start time, trigger and duration in small text. Equal results of one macro in a row share a card with "13×" that unfolds on tap. Rows are grouped by day and filtered with chips |
| Log summary | Card without bar: completed, failed and skipped of the last 7 days as `titleLarge` numbers over small labels. Below it "Needs attention": coral cards with the macro, how often, the result, one line of advice and a button to the permissions or the macro. Both are hidden while a filter is on |
| Share log | Icon button in the top bar; the dialog shows the exact text before the share menu opens |
| Run details (log) | Bottom sheet: result, start, trigger, duration, the steps that ran (20 dp indent per "if" level, the failed one in `error`), "Ask AI why it failed" for failures, and a button to the macro. Values such as texts, networks and places are never in the log |

## App icon

Teal background, the white gula logo (sugar cubes) in the center, and a gold macro badge (a loop arrow with a bolt, teal dark) overlapping its bottom-right corner. The logo is cut around the badge so the badge reads as lying on top. The themed (monochrome) icon draws the badge as an outline.

All icon assets are generated by `public/assets/generate-icons.js`: `ic_launcher_foreground`, `ic_launcher_monochrome`, `ic_gula_logo` (white logo for notifications) and `public/assets/app-icon.svg` (README and release pages).

## Motion

- Micro-interactions ≤ 300 ms, and respect the system "remove animations" setting.
- Editor: branches fold and new steps unfold in 200 ms. Removing a step shows a snackbar with a gold Undo.
- Allowed pulse: a "running" macro card may pulse gold (opacity 0.5–1.0, 2 s) while its actions run.
- No confetti or decorative loops: they cost battery and do not fit an automation tool.

## Do's and don'ts

1. Do use colors, type and shapes from `ui/theme`; never hardcode hex values or sizes in screens.
2. Do use pill-shaped buttons and colored glow shadows on interactive elements.
3. Do use cream for input surfaces and left accent bars for state.
4. Do use dashed dividers for editor sections.
5. Don't use plain black shadows on interactive elements.
6. Don't make touch targets smaller than 48 dp.
