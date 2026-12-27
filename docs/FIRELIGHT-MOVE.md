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
| 2 | Settings home | SettingsUi.kt `SettingsScreen`, `SettingsHome` | Settings — Ember | **Done**: the kit's `FireSettingsHome` with Hearth's header (`FireScreenTitle`: the round back button, a focus stop, and "Settings"; no clock). The cards: Typing, Try it, Hearth; Look and sound, Controls, System. Ember keeps their focus and keys (`cardModifier`). |
| 3 | Settings pages | `SettingsPage`, `TypingTab`, `TryTab`, `HearthTab`, `LookTab`, `ControllerTab`, `AboutTab`, `AccentRow`, `Swatch`, `Preview` | Settings pages (Look and sound, Controls, System, Typing) | **Done**: the kit's `FireSettingsPage` with its tabs (tapped, L1/R1). Choices are one `FireSettingRow` per option with an ember on the chosen one; a row Hearth sets is `locked`. The accent colours are Ember's own round swatches, each a focus stop, in one row or two of six; set in Hearth, the lock is beside their heading. `FireAboutPanel` 244 wide at the right from 800 wide. |
| 4 | Not your keyboard | `NotYourKeyboard` | Empty and error screens | **Done**: `FireStateScreen` with `FireDimMark` in place of the cards, the fix focused, "Show the settings" beside it. |
| 5 | Licences | LicencesPopup.kt | Licences | **Done**, as the guide's first form (Ember has only its own licences): `FireScrim` and `FireDialogCard` 640 wide (`FireDialogSpec.WIDE`) with NOTICE.md then LICENSE and Close; the D-pad scrolls it. Not `FireLicences`. |
| 6 | Setup | Setup.kt `SetupScreen`, `Frame`, `Welcome`, `TurnOn`, `ChooseLayout`, `FollowHearth`, `ConfirmButton`, `ButtonLetter`, `TryIt`, `Ready` | Setup — Ember, step 2 | **Done**: the kit's `FireSetupFrame`, five steps as embers, the logo's flame grows with them and its two sparks fly off one after the other; choices and tasks are `FireOptionCard`s with an ember ("Use root instead" is `quiet`, without one). The first step asks for the confirm button and that press goes on (Ember's exception in the guide; Next there is for a finger; with Hearth's button layout on it shows Next and A Select). From the second step on A selects and B goes back; no step goes on by itself, Next does. `ConfirmButton` only comes when the first step was passed by touch, or from the settings. Try it (`TryIt`) has its own layout with `EmberSetupPanel`, so its field keeps the focus while the keyboard opens. A part opened from the settings has their header and no panel (`EmberSetupFrame`). `HandheldPicture` stays. |
| 7 | Tour | Setup.kt `Tour`, `EditTour`, `TypeCallouts`, `ShortcutCallouts`, `Callout` | Tour — Ember | **Done**: `FireTourVeil` round the whole handheld drawing (pages 1 and 2) and the whole keyboard (page 3). The card on every page: the kit's `FireTourCard` where there is room (from 500 high, page 3 from 560), else, as on the G2, `EmberTourStrip` (its parts in one row across the top). Page 3 shows the words being edited only where there is room between the card and the keys. The callouts' button badges are the hint keys. |

## Notes

- Ember has no splash and no quick menu.
- On a narrow screen (under 640) without a controller there are no hints (`LocalHintsShown`, on the keyboard `Kb.touch`): the
  kit's hint bar lies below the edge (`withoutBar`), the tour has a Back button, the setup asks nothing about buttons, and the
  keyboard has `SlimRow` (settings, Close). On every narrow screen the clipboard's entries stand in a row above the edit tools (`ClipKey`).
- `Handheld.kt` draws the handheld for setup: keep it, only its colours come from `LocalFire`.
- A tour step lights the **whole** element it names: measure the outermost element (`onGloballyPositioned` of the
  focusable item, with its grow), never a part inside it. The hole is 12 larger on every side.
