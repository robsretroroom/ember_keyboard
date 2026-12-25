# Moving Ember to Firelight

The list of Ember's real screens, the board each one should look like, and the layout or parts of the kit that
draw it, in the order to move them. It belongs to Ember only; docs/FIRELIGHT.md is the guide for all four apps.

## How to move a screen

1. Read docs/FIRELIGHT.md first: the kit, the rules, and the table that says which layout draws which board.
2. Open the board on the canvas "Kindling UI rework", page "Firelight — all four apps", and the picture of the layout
   (`FirelightShotsTest` writes it to `build/screens/`; the build prints each picture in its log as `FIREPIC name`).
3. Change only what the screen **draws**. Every focus requester, `onFocus`, `focusProperties`, key handler, long press,
   scroll-into-view and the order of focusable items stay exactly as they are. Where a layout of the kit takes
   `itemModifier` / `rowModifier` / `tabModifier` / `cardModifier` / `keyModifier` / `modifierOf`, pass the app's own
   focus and click modifiers through it, unchanged.
4. If a board seems to need a change in behaviour (another focus order, another button), stop and ask first.
5. Check the screen: its picture in the build next to its board. The `real_…` pictures show the real app.
   Then read the step "Compare the Firelight pictures": only this screen's pictures may have changed. Make them the new
   references in the same commit (docs/FIRELIGHT.md, "Picture comparison").
6. Add the moved screen to `FirelightShotsTest` as `real_<screen>`, drawn by the app's own code with sample data, and
   save its picture as a reference (docs/FIRELIGHT.md, "Moving a real screen").
7. A part with no board of its own follows the closest board named in the table below, built only from kit parts and
   `FirePal`. If nothing fits, or it needs a new part, stop and ask first.
8. One screen per commit, so a screen that looks wrong can be undone alone.

## Step 0: the bridge (done)

`firelight/ember/EmberBridge.kt` turns Ember's palette into the Firelight palette and draws an item the Firelight way:

- Wrap the root once in `ProvideFire { … }`: `EmberApp` (SettingsActivity) and `SetupScreen`. The keyboard already has it.
- In Ui.kt and SettingsUi.kt (`FocusBox`, `Pill`, `Toggle`, `ToggleRow`, `ActionRow`, `SegRow`, `Swatch`), replace only the drawing (background, border, shadow, focus ring) with `Modifier.fireItem(focused, …)` and
  the text colours with `onItem(focused)` / `onItemSub(focused)`. Keep every focus and click modifier, in its order.
  After this step every screen already has Firelight's colours, focus and surfaces; the steps below give each screen
  its Firelight layout.

## The screens, in order

| # | Screen | Code today | Board | Layout and parts |
|---|---|---|---|---|
| 1 | Keyboard | KeyboardUi.kt `KeyboardView`, `FireKeyCap`; Ui.kt `Hint` | Ember — Letters, Edit tools, ?123, =\<, accents | **Done**: `FireEmberKey`, sheet, chip and hints. The rows of Layouts.kt stay as they are. |
| 2 | Settings home | SettingsUi.kt `SettingsScreen`, `SettingsHome` | Settings — Ember | **Done**: `FireCard`s in Ember's own grid (three or two to a row, 138 high, as Hearth's), `FireHeader`, `FireBrand`, `FireBottomBar`. The cards: Typing, Try it, Hearth; Look and sound, Controls, System. |
| 3 | Settings pages | `SettingsPage`, `TypingTab`, `TryTab`, `HearthTab`, `LookTab`, `ControllerTab`, `AboutTab`, `AccentRow`, `Swatch`, `Preview` | Settings pages (Look and sound, Controls, System, Typing) | **Done**: `FireTabs` (tapped, L1/R1), the rows in a glass panel, `FireSettingGroup`, `FireSettingRow`, `FireSwitch`, `FireSettingValue`, swatches as `FireSwatches` (each one a focus stop, as before), `FireAboutPanel` 244 wide at the right on wide screens. |
| 4 | Not your keyboard | `NotYourKeyboard` | Empty and error screens | **Done**: `FireStateScreen` with `FireDimMark` in place of the cards, the fix focused, "Show the settings" beside it. |
| 5 | Licences | LicencesPopup.kt | Licences | **Done**, as the guide's first form (Ember has only its own licences): `FireScrim` and `FireDialogCard` 640 wide (`FireDialogSpec.WIDE`) with NOTICE.md then LICENSE and Close; the D-pad scrolls it. Not `FireLicences`. |
| 6 | Setup | Setup.kt `SetupScreen`, `Frame`, `Welcome`, `TurnOn`, `Step`, `FollowHearth`, `ConfirmButton`, `ButtonLetter`, `TryIt`, `Ready` | Setup — Ember, step 2 | **Done**: `EmberSetupFrame` (ember), the kit's setup frame from its parts, sized to a handheld; five steps as embers; Next on every step (Confirm is answered by pressing; Back is for a finger); `HandheldPicture` stays. |
| 7 | Tour | Setup.kt `Tour`, `EditTour`, `TypeCallouts`, `ShortcutCallouts`, `Callout` | Tour — Ember | **Done**: `FireTourVeil` round the whole handheld drawing (pages 1 and 2) and the whole keyboard (page 3); `FireTourCard` on page 3, `EmberTourStrip` (its parts in a row) on pages 1 and 2. |

## Notes

- Ember has no splash and no quick menu.
- `Handheld.kt` draws the handheld for setup: keep it, only its colours come from `LocalFire`.
- A tour step lights the **whole** element it names: measure the outermost element (`onGloballyPositioned` of the
  focusable item, with its grow), never a part inside it. The hole is 12 larger on every side.
