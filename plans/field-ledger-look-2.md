---
slug: field-ledger-look-2
title: Field Ledger look 2 (depth, shape and type of the app)
spec: context/DESIGN.md
size: T2
status: draft
created: 2026-12-11T13:00:00Z
---

# Plan: Field Ledger look 2 (depth, shape and type of the app) (from context/DESIGN.md)

## 1. Goal and boundaries
Goal: the app reads as a current Android app and not as a ported web form.
The plan changes four things of the Field Ledger design system: corner radii, depth, type and press feedback.
It keeps every color value, every color-use rule and every accessibility rule.

Source: the owner's words in session on 2026-12-11, about prototype v1:
"UIUXUE 不行啊 你自己截图看下这个不是app 只是webform 移植 没有任何美学 界面再简介再fancy morden 去掉所有的AI 注释解释词 让界面简洁简单 有质感 log plan cards then".
Prototype v2 answers these words. It is `_local/prototype/myinspection-v1-prototype.html` on the owner's machine, with screenshots in `_local/prototype/shots/`; both are gitignored.
Prototype v2 uses the color values of `context/DESIGN.md` unchanged. Its look differs from DESIGN.md in radii, shadows, type and press feedback only.
At registration the owner has not yet approved prototype v2. T2-LOOK2-DIRECTION stops without the owner's approval.

In scope, registered with this plan (wave 1): the five cards of section 7. They change the design documents and the Compose theme tokens.

Cut:
- Any color value, color-use rule or contrast pair.
- Any accessibility rule: a label on every navigation destination, 48dp touch targets, 56dp actions, the 16dp gutter, no all-caps sentence, reduced motion.
- What a page holds and how it behaves. Where prototype v2 and DESIGN.md differ on page content, DESIGN.md is right.
- Glass, blur and an animation that never ends. DESIGN.md forbids them and prototype v2 has none.
- `MainActivity.kt`. T2-CAPTURE-UI owns it and applies the theme at the root.

Deferred to a revision of this plan, after wave 1 has merged (no card is registered for these now):
- Component forms in DESIGN.md: a navigation bar and an action dock that float over content, and a property card cover built from existing color tokens with a text contrast rule.
- Shared composables for surfaces, actions and selectors, and a debug-only gallery screen for a check on a device.
- The restyle of the merged screens: notice, schedule, retention settings and photo quality settings.
- A tracked copy of the visual reference for card worktrees, which do not hold `_local/`.

Reopened from this list: the dark palette of the Compose theme. Its code values differed from DESIGN.md, for example dark primary `#88D0C5` in code and `#94D7CA` in DESIGN.md.
The owner reopened it on 2026-12-21 (issue #602, option A). `plans/contrast-gate.md` holds its two cards, T1-CONTRAST-DARK-PALETTE and T1-CONTRAST-DARK-DERIVED.

Success: the five cards merge; DESIGN.md and the Compose theme hold the same radii, shadow levels and type values; `FieldLedgerTheme` exists for the screen cards to apply.

## 2. Minimal acceptable loop
T2-LOOK2-DIRECTION and T2-LOOK2-THEME-SHAPES together put the same radii and shadow levels in the design file and in the Compose theme.

## 3. Tech stack
none this version

## 4. Directory structure
none this version

## 4.5 Module design
- `context/DESIGN.md` is the normative design file. Its front matter holds the tokens; its prose holds the rules.
- `docs/UI-UX-ELEMENTS.md` repeats the rules in short form. Its lines 14, 17 and 18 name fonts, radii and shadows.
- `:app` `nz.myinspection.app.ui.theme` holds `FieldLedgerTheme.kt`: the color schemes, status colors, typography and shapes. After this plan it also holds the elevation levels, the press scale and the composable `FieldLedgerTheme`.
- No screen applies the theme today: `MainActivity.kt` wraps `SkeletonScreen()` in a bare `MaterialTheme`. The cards of this plan change no visible pixel. The screen cards make the change visible.

## 5. Data model and state machine
none this version

## 6. Contracts and core interfaces
Token values, before and after:

| Token | Before | After |
|---|---|---|
| `rounded.sm` / `md` / `lg` / `xl` | 4 / 8 / 12 / 16 px | 8 / 16 / 24 / 28 px |
| `rounded.none`, `rounded.full` | 0px, 9999px | unchanged |
| `elevation.flat` / `raised` / `floating` | absent | 0 / 4 / 12 px, light theme; the dark theme draws no shadow |
| `elevation.shadowColor` | absent | `{colors.on-surface}` |
| `motion.pressScale` | absent | 0.97 |
| `typography.display-md` | sans-serif-condensed 32/38, 700, -0.01em | sans-serif 34/40, 700, -0.02em |
| `typography.headline-lg` letterSpacing | -0.01em | -0.02em |
| `typography.label-lg` | 16/20, 700, 0.01em | 16/22, 600, 0em |
| `typography.label-md` | sans-serif-condensed 13/18, 700, 0.04em | sans-serif 13/18, 600, 0.01em |
| `typography.data-lg` | sans-serif-condensed 28/32, 700, -0.01em | sans-serif 28/32, 700, -0.02em, tabular figures |

The `rounded` keys keep their names. Each of the 19 component blocks that names a key takes the new value with no edit: buttons, inputs and tiles 16dp (`md`), cards 24dp (`lg`), the phrase sheet 28dp (`xl`). `bottom-action-dock` keeps `rounded.none`. No component block names `rounded.sm`.
The title tokens do not change.

Kotlin names, all in `FieldLedgerTheme.kt`:
- `data class FieldLedgerElevation(val flat: Dp, val raised: Dp, val floating: Dp)`, `fieldLedgerLightElevation` (0, 4, 12 dp) and `fieldLedgerDarkElevation` (0, 0, 0 dp). A caller draws the shadow in the scheme color `onSurface`.
- `const val FIELD_LEDGER_PRESS_SCALE = 0.97f`.
- `fieldLedgerShapes`: extraSmall 8dp, small 16dp, medium 24dp, large 28dp, extraLarge 28dp.
- `fieldLedgerTypography` and `fieldLedgerDataLargeTextStyle` use `FontFamily.SansSerif` only; the data style sets `fontFeatureSettings = "tnum"`.
- `fieldLedgerColorScheme(isDark)`, `fieldLedgerStatusColors(isDark)`, `fieldLedgerElevation(isDark)`, `LocalFieldLedgerStatusColors`, `LocalFieldLedgerElevation`.
- `@Composable fun FieldLedgerTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`. It never reads a wallpaper color.

## Files that change
- plans/field-ledger-look-2.md (new)
- specs/tasks/T2-LOOK2-DIRECTION.md (new)
- specs/tasks/T2-LOOK2-TYPE-DOC.md (new)
- specs/tasks/T2-LOOK2-THEME-SHAPES.md (new)
- specs/tasks/T2-LOOK2-THEME-TYPE.md (new)
- specs/tasks/T2-LOOK2-THEME-WRAPPER.md (new)
- context/DESIGN.md
- docs/UI-UX-ELEMENTS.md
- android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
- android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
- android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerElevationContractTest.kt (new)
- android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTypeFamilyTest.kt (new)
- android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeSelectionTest.kt (new)

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds this plan and the five cards. It changes no existing card.
2. The owner opens prototype v2 and approves the look, or names what to change. A changed token value is an owner amendment of the cards before any run starts.
3. T2-LOOK2-DIRECTION, which records the owner's approval.
4. T2-LOOK2-TYPE-DOC and T2-LOOK2-THEME-SHAPES, in parallel.
5. T2-LOOK2-THEME-TYPE.
6. T2-LOOK2-THEME-WRAPPER.
7. A revision of this plan splits the deferred work into cards.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget (sketch) |
|---|---|---|---|---|---|
| T2-LOOK2-DIRECTION | MUST | DESIGN.md radii, elevation tokens, press scale, depth and shape rules; UI-UX-ELEMENTS lines 17 and 18; the owner's approval on record | - | W1 | 40 (28) |
| T2-LOOK2-TYPE-DOC | MUST | DESIGN.md typography on one font family; UI-UX-ELEMENTS line 14 | T2-LOOK2-DIRECTION | W2 | 45 (33) |
| T2-LOOK2-THEME-SHAPES | MUST | Compose shapes, `FieldLedgerElevation`, press scale | T2-LOOK2-DIRECTION | W2 | 70 (55) |
| T2-LOOK2-THEME-TYPE | MUST | Compose typography on one font family, tabular figures for data | T2-LOOK2-TYPE-DOC, T2-LOOK2-THEME-SHAPES | W3 | 105 (83) |
| T2-LOOK2-THEME-WRAPPER | MUST | composable `FieldLedgerTheme` with status colors and elevation | T2-LOOK2-THEME-TYPE | W4 | 75 (57) |

Each budget counts production, test and document lines; the card's PR summary and evidence sections do not count.
The sketch count in brackets is the changed lines (added plus deleted) of a complete sketch of the card on 0655c60d (2026-12-11); each budget is at least 1.25 times it.
T2-LOOK2-DIRECTION comes before both W2 cards because it holds the owner's approval. T2-LOOK2-TYPE-DOC and T2-LOOK2-DIRECTION edit the same file. The three theme cards edit `FieldLedgerTheme.kt` and run one after the other.
No existing card gains a dependency. T2-CAPTURE-UI can apply the theme with or without `FieldLedgerTheme`; the token values reach it through the theme objects either way.

## Risks
- The owner has not approved prototype v2 at registration. A rejected look means the cards are amended or dropped before any run; T2-LOOK2-DIRECTION cannot pass without the owner's words.
- No gate compares DESIGN.md with the Compose theme. The contract tests pin the code values, and each theme card repeats the values of its document card.
- A shadow fades in bright light. DESIGN.md therefore keeps tone as the first separator: every surface with a shadow also differs in tone, and the dark theme draws no shadow.
- A larger radius can turn a short control into a pill. On 0655c60d the three button blocks and `input-field` take 16dp and are at least 56dp high (`heightMin: {spacing.action}`), so none becomes a pill. A screen card checks any shorter control it adds.
- A Material 3 component reads its shape from `fieldLedgerShapes` by its own default slot. A screen card that needs another radius names the shape itself.
- A cold Gradle run of the theme tests in a new checkout took 540 s and 623 s on a loaded machine, and the loop stops a DoD at 540 s. The RED run by hand compiles the worktree first; the supplied logs contain five warm DoD runs taking 124 s to 254 s.
- `fontFeatureSettings` is a new key in the typography block of DESIGN.md. No tool in this repository reads that block.

## Proof
- Each card runs its declared DoD and records its RED evidence.
- Sketch trials on 0655c60d (2026-12-11), each DoD run through the platform shell as the loop runs it: the two document DoDs exit 1 on base, exit 0 on their sketch and exit 1 on each of 12 mutants.
- The three theme DoDs, each on the sketch state before its card and on its own sketch state, under Gradle (offline): exit 1 with `[DOD-FAIL] no test result for <the new class>`, then exit 0 with 10, 12 and 14 theme tests in 2, 3 and 4 classes.
- Prototype v2: a scripted click test passes 40 of 40 checks in light and dark, English and Chinese.

## 10. After merge
none this version (development-only target)
