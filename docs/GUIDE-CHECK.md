# Ember against the guide

A report only: nothing was changed for it. Ember 0.3.0-rc21 (commit `1802c37`, kit 42) against `FIRELIGHT.md` on the main branch of `firelight_kit`, commit `c67b004`, 31 December 2026.

- **Looked at:** the guide, the code of every screen, and the pictures in `docs/firelight-pictures` (216, most of them; names below are without `.png`).
- **Shapes:** 16:9 is the G2 (830 x 467) and 1280 x 720; 4:3 is 622 x 467; square is 480 x 480; phones are 320 to 411 wide upright, 830 x 411 sideways.
- **Code** without a folder is in `app/src/main/kotlin/app/hearth/ember/`.
- **Not in the list,** because the guide itself names them as Ember's way: Android 8, Android's status bar instead of a clock, no splash, no updates, no "Follow system", no "Animations" switch, no own volume, keys of 28 in the keyboard, "Close" in its bar, the first press as confirm button, "Turn on" that can't be skipped, settings that close at once.
- **Ember doesn't have** a quick menu, a Start menu, a search, game pages, a backup or downloads, so nothing was compared there.
- **Points:** A 15, B 39, C 10, D 15.

## A. Different on purpose

### A1. Tour, cards 1 and 2: a list instead of labels around the handheld

- **Where:** 4:3, square, phone upright and sideways, 640 x 360; by touch and with a controller
- **Guide:** "Screens", Tours: on a short screen the card is one row across the top, "so the picture and its labels keep their full size".
- **Now:** The labels stand around the drawing only from about 720 x 272 of free room. Below that the drawing gets smaller and the buttons stand in a list beside or under it. All of it shows without scrolling.
- **Why:** Paul decided it, 31 December (in the work chat): everything has to show without scrolling, for example with a smaller drawing. The list itself is older: don't know.
- **Picture:** tour_43_controller, tour_square_controller, tour_upright, tour_sideways_controller
- **Code:** Setup.kt, Tour and TourList
- **Suggestion:** keep it, and add it to the guide

### A2. Tour, cards 1 and 2: the list also on wide screens with large letters

- **Where:** 16:9 with Android's large letters; by touch and with a controller
- **Guide:** "Screens", Tours: the labels keep their full size.
- **Now:** From 1.05 times the usual letters on, the list replaces the labels around the handheld.
- **Why:** my own decision (31 December): the labels have a fixed width, and larger words would be cut.
- **Picture:** tour_g2_large_controller, tour_shortcuts_g2_large_controller
- **Code:** Setup.kt, Tour
- **Suggestion:** keep it

### A3. Tour, card 2: the list in two columns

- **Where:** Phone sideways with large letters, 640 x 360; with a controller
- **Guide:** "Screens", Tours: says nothing about lists.
- **Now:** The five buttons stand in two columns beside a small drawing.
- **Why:** my own decision (31 December): one column was too high for the screen.
- **Picture:** tour_shortcuts_sideways_large_controller, tour_shortcuts_small_controller
- **Code:** Setup.kt, TourList
- **Suggestion:** keep it

### A4. Tour: the buttons under the title

- **Where:** Square; by touch
- **Guide:** "Screens", Tours: a card in one row across the top, with the title, Skip tour and Next.
- **Now:** Back, Skip tour and Next have a line of their own under the title.
- **Why:** my own decision (31 December): beside three buttons the title was cut ("More buttons, ...").
- **Picture:** tour_shortcuts_square, tour_edit_square
- **Code:** firelight/ember/EmberSetup.kt, EmberTourStrip
- **Suggestion:** keep it

### A5. Tour: "Next" on a line of its own

- **Where:** Phone 320 wide, and 360 wide with large letters; by touch
- **Guide:** "Screens", Tours: "Back", "Skip tour", and "Next" at the far right.
- **Now:** Where the three don't fit beside each other, Next stands under them, still at the right.
- **Why:** my own decision (31 December): the word on the button was cut.
- **Picture:** no picture (a test covers it)
- **Code:** Setup.kt, TourButtons
- **Suggestion:** keep it

### A6. Tour, card 3: the keyboard is drawn smaller than the real one

- **Where:** Square, phone upright; by touch and with a controller
- **Guide:** "Screens", Tours: the hole takes the whole element, "with the same air on every side and clear of the screen edge".
- **Now:** The keyboard is as wide as the card and 12 clear at the bottom. On narrow screens it is the real one made smaller as a whole, always with the usual letters, also when Android's letters are large.
- **Why:** Paul decided it, 31 December (in the work chat) for the width, the bottom and the round corners. Making it smaller as a whole, and the usual letters, is my own decision: "Select" broke into two lines.
- **Picture:** tour_edit_square_controller, tour_edit_upright, tour_edit_upright_large
- **Code:** Setup.kt, EditTour
- **Suggestion:** keep it

### A7. Tour, card 3: lower keys and a shorter text

- **Where:** 640 x 360 and smaller, also phone sideways with large letters; with a controller
- **Guide:** "Screens", Tours: says nothing about it.
- **Now:** The keys get lower. When they would be under 30 high, the text says only "Select or B brings the letters back", then nothing.
- **Why:** my own decision (31 December): else the card and the keyboard don't fit the screen.
- **Picture:** tour_edit_small_controller, tour_edit_sideways_large_controller
- **Code:** Setup.kt, EditTour
- **Suggestion:** keep it

### A8. Setup cards under each other

- **Where:** 4:3 and square; by touch and with a controller
- **Guide:** "Screens", Setup, 4:3 and square: "two cards per row, as on a wide screen".
- **Now:** Two per row only while no word would be cut, else one under the other.
- **Why:** my own decision, rc15 (docs/STATUS.md): the guide also wants no word cut.
- **Picture:** cards_43 and cards_square show two per row; no picture of the other case
- **Code:** Setup.kt, cardsBeside
- **Suggestion:** keep it, and add it to the guide

### A9. "Try it yourself" while the keyboard is open

- **Where:** All shapes; by touch and with a controller
- **Guide:** "Screens", Setup: the large row of buttons is the same on every screen and stays in the same place; the logo and the steps are in the panel.
- **Now:** No panel, no logo, a small title. Back and Skip are small buttons beside the field.
- **Why:** my own decision (reason in the code): only 140 to 160 units are left above the keys on the G2.
- **Picture:** real_setup_try_typing_handheld
- **Code:** Setup.kt, TryIt
- **Suggestion:** keep it, and name it in the guide

### A10. Parts of the setup opened from the settings

- **Where:** "Try Ember" and "Button layout"; all shapes
- **Guide:** "Screens", Setup: large row of buttons, no hints.
- **Now:** They keep the header of the settings and the hint bar. Their buttons are small ones under the step.
- **Why:** don't know (the code only says that a part opened from the settings keeps the settings' header)
- **Picture:** real_try_from_settings_handheld
- **Code:** Setup.kt, Frame and TryIt
- **Suggestion:** keep the header and the hints; see C7

### A11. "About this setting" only from 800 x 440

- **Where:** Settings pages; 4:3, square, phones
- **Guide:** "Screens", Settings: the panel's text always has to fit; it doesn't say from which size the panel is there.
- **Now:** The panel is left out below 800 x 440, also on a phone held sideways (830 x 411).
- **Why:** don't know (listed as a decision in docs/STATUS.md, without who and when)
- **Picture:** square_set_look_circles, phone_set_controls
- **Code:** SettingsUi.kt, SettingsScreen
- **Suggestion:** keep it, and put the size into the guide

### A12. No row "Learn the confirm button"

- **Where:** Settings, Controls; all shapes
- **Guide:** "Further decisions", Same order everywhere: Controller, Button layout, Learn the confirm button, Letter on the button.
- **Now:** "Button layout" itself opens the step where the button is pressed.
- **Why:** don't know (docs/STATUS.md, "Decided against", without who and when)
- **Picture:** real_set_controls_handheld
- **Code:** SettingsUi.kt, ControllerTab
- **Suggestion:** keep it, and name Ember's exception in the guide

### A13. Start closes the settings without a hint

- **Where:** Settings; all shapes, with a controller
- **Guide:** "Screen layout", 3: a hint shows what a button does.
- **Now:** Start leaves the settings from every page, and nothing says so.
- **Why:** don't know (listed as a decision in docs/STATUS.md, without who and when)
- **Picture:** real_settings_home_handheld
- **Code:** SettingsActivity.kt, dispatchKeyEvent
- **Suggestion:** keep it

### A14. "Private by design" shows all of its text

- **Where:** Settings, System; all shapes
- **Guide:** "Screens", Settings: beside the panel "About this setting" a row's second text is one line; a row is 54 high.
- **Now:** The row is as high as its text, drawn by Ember itself. It is only read.
- **Why:** don't know (the row exists so that the text can be read in full)
- **Picture:** phone_set_system, phone_320_set_system
- **Code:** SettingsUi.kt, ReadRow and WholeWords
- **Suggestion:** keep it

### A15. "Try it yourself" without tasks

- **Where:** Narrow screens without a controller; by touch
- **Guide:** "Screens", Setup: tasks inside a step are coals until they are done.
- **Now:** Only the field. "Skip" becomes "Next" as soon as something is typed.
- **Why:** don't know (listed as a decision in docs/STATUS.md, without who and when)
- **Picture:** phone_setup_try, square_setup_try
- **Code:** Setup.kt, TryIt
- **Suggestion:** keep it

## B. Still to correct

### B1. The number pad says "LETTERS"

- **Where:** Keyboard, number pad; wide screens with hints
- **Guide:** "Shared parts", Ember's layers: a lit ember on the active layer.
- **Now:** The sign beside the ember names the wrong layer: "LETTERS" on the number pad.
- **Why:** don't know (a fault: the number pad was forgotten there)
- **Picture:** popup_numbers_handheld
- **Code:** KeyboardUi.kt, HintBar
- **Suggestion:** change it: "NUMBERS"

### B2. Long clipboard entries are cut hard

- **Where:** Keyboard, edit tools with the clipboard history; wide screens
- **Guide:** "Further decisions", Long names: one line, cut with "...".
- **Now:** The text runs to both edges of its key without dots, and the time after it ("12 min") is gone. On narrow screens it is right.
- **Why:** don't know (a fault)
- **Picture:** ember_real_clipboard, flare_amoled_clipboard
- **Code:** firelight/ember/EmberFire.kt, FireEmberKey
- **Suggestion:** change it: dots, and the time always whole

### B3. Two messages are Android's own

- **Where:** "Use root instead" without root; "Source code" without a browser; all shapes
- **Guide:** "Shared parts", Messages at the bottom: a solid pill with a coal for failed, 12 above the bar, 3 seconds.
- **Now:** Both are Android toasts, for about 2 seconds, in Android's look.
- **Why:** don't know
- **Picture:** no picture
- **Code:** SettingsActivity.kt, useRoot and openSource
- **Suggestion:** change it: FireMessage

### B4. Tour, card 3 is wider than 400

- **Where:** Large wide screens (1280 x 720); with and without a controller
- **Guide:** "Screens", Tours: "The card is 400 wide." "Lessons from Hearth", Dialog width: the maximum comes before the width.
- **Now:** 55 % of the screen: 672 wide. Cards 1 and 2 are at most 400.
- **Why:** don't know (a fault)
- **Picture:** real_tour_edit
- **Code:** Setup.kt, EditTour
- **Suggestion:** change it

### B5. Tour, card 1: the labels at the right are near the frame

- **Where:** 16:9 (the G2); with and without a controller
- **Guide:** No number in the guide; the list on the other shapes now keeps 24.
- **Now:** "Hold for ä, é and more" ends about 13 before the frame.
- **Why:** don't know
- **Picture:** real_tour_type_handheld
- **Code:** Setup.kt, TypeCallouts and Callout
- **Suggestion:** change it: 24, as in the list

### B6. Tour, card 3: the sample words behind the card

- **Where:** 4:3 by touch; phone upright, by touch and with a controller
- **Guide:** "Lessons from Hearth": nothing covers the content.
- **Now:** On 4:3 "Meet me at eight" is squeezed between the card and the frame, inside its glow. Held upright the field lies behind the card, and its upper edge peeks out as a thin line.
- **Why:** don't know
- **Picture:** tour_edit_43, tour_edit_upright
- **Code:** Setup.kt, EditTour (sample)
- **Suggestion:** change it: leave it out where it has no room of its own

### B7. Tour, cards 1 and 2 still scroll on the smallest screens

- **Where:** 480 x 320; 320 x 640 with large letters
- **Guide:** "Screens", Tours, and Paul's point of 31 December: everything shows without scrolling.
- **Now:** By the numbers the list doesn't fit there. Only a finger can scroll it, a controller can't.
- **Why:** my own decision (31 December): no drawing would be left. Not shown to Paul as a picture.
- **Picture:** no picture
- **Code:** Setup.kt, TourList
- **Suggestion:** change it: leave the drawing out there

### B8. "Skip" and "Back" do the same

- **Where:** "Try Ember" opened from the settings; all shapes
- **Guide:** "Screens", What a setup asks: "Two buttons never do the same."
- **Now:** Both lead back to the settings, and so does "Next" later.
- **Why:** don't know
- **Picture:** real_try_from_settings_handheld
- **Code:** Setup.kt, TryIt; SettingsActivity.kt, next and back
- **Suggestion:** change it: only one button

### B9. "L1 Shift" on the symbols

- **Where:** Keyboard, symbols; wide and narrow screens with hints
- **Guide:** "Screen layout", 3: a hint is only there while its button does something.
- **Now:** The hint stands there, but no symbol changes. L1 only switches Shift on for the letters, unseen.
- **Why:** don't know
- **Picture:** ember_real_symbols
- **Code:** KeyboardUi.kt, HintBar; EmberIme.kt, press of L1
- **Suggestion:** change it: leave the hint out there

### B10. "Select Edit tools" shows only inside the edit tools

- **Where:** Keyboard; wide and narrow screens with hints
- **Guide:** "Screen layout", 3: the word says what the button does there; when two buttons do the same, one hint is enough.
- **Now:** In the edit tools Select goes back to the letters, as B does, but the hint says "Edit tools". On the letters, where Select opens them, there is no hint.
- **Why:** don't know
- **Picture:** ember_real_edit, ember_real_letters
- **Code:** KeyboardUi.kt, HintBar
- **Suggestion:** change it: show it on the letters, leave it out in the edit tools

### B11. The order of the hints in the keyboard

- **Where:** Keyboard, every layer; wide screens
- **Guide:** "Screen layout", 3, Order: L and R keys, A, X, Y, B, Select, Start.
- **Now:** A, X, Y, B, then L1 and R1 (or L3 and R3), then Select and Start.
- **Why:** don't know
- **Picture:** ember_real_letters, ember_real_edit
- **Code:** KeyboardUi.kt, HintBar
- **Suggestion:** see C3; if the order counts there, change it

### B12. "ABC" is in the accent colour

- **Where:** Keyboard, symbols and emoji; all shapes
- **Guide:** The boards "Ember - numbers and symbols" and "more symbols": ABC is a quiet key; only Enter has the accent.
- **Now:** On the symbols and the emoji ABC is as bright as Enter. In the edit tools it is quiet.
- **Why:** don't know
- **Picture:** ember_real_symbols, ember_real_emoji, against ember_numbers
- **Code:** Layouts.kt, symbols and emoji
- **Suggestion:** change it: quiet everywhere

### B13. There is no layer "more symbols"

- **Where:** Keyboard; all shapes
- **Guide:** "From the canvas to the code": boards for numbers and symbols, and for more symbols.
- **Now:** One layer of symbols with other rows than the boards. Signs such as the euro, the pound, the degree and the copyright sign can't be typed at all.
- **Why:** don't know
- **Picture:** ember_real_symbols, against ember_numbers and ember_symbols
- **Code:** Layouts.kt, symbols
- **Suggestion:** change it, or take the boards out of the guide

### B14. The accents take the place of the number row

- **Where:** Keyboard, a held letter; all shapes
- **Guide:** The board "accents" (FireEmberAccents): a solid row just above the keyboard, over the letter it belongs to.
- **Now:** The accents stand in the middle of the top row, in place of the numbers.
- **Why:** don't know
- **Picture:** no picture of the real one; ember_accents is the board
- **Code:** KeyboardUi.kt, KeyboardView
- **Suggestion:** keep it and change the guide: nothing over the app moves

### B15. Glass inside the keyboard

- **Where:** Keyboard; all shapes
- **Guide:** "Surfaces": solid inside the keyboard, "never glass there".
- **Now:** The sign with the layer's name, the button "Close" and the emoji tabs use the kit's glass look (without blur).
- **Why:** don't know
- **Picture:** ember_real_letters, phone_letters, ember_real_emoji
- **Code:** KeyboardUi.kt, HintBar, SlimRow and EmojiTabs
- **Suggestion:** change it; see C1

### B16. The focus on the keys fades in part, also with animations off

- **Where:** Keyboard; all shapes
- **Guide:** "Focus", Losing focus is soft: fill, text and outline fade together. "Screens": with animations off everything stands still.
- **Now:** Fill and letter change at once, the outline fades. The keyboard never tells its keys that Android's animations are off.
- **Why:** don't know
- **Picture:** no picture (movement)
- **Code:** KeyboardUi.kt, FireKeyCap; firelight/ember/EmberFire.kt, FireEmberKey
- **Suggestion:** change it

### B17. The emoji have no soft ends

- **Where:** Keyboard, emoji; all shapes
- **Guide:** "The same everywhere", 5: lists that scroll are cut off with a soft fade.
- **Now:** They move by whole rows, with a hard end above and below. Nothing shows that there is more.
- **Why:** don't know
- **Picture:** ember_real_emoji, phone_emoji
- **Code:** KeyboardUi.kt, KeyboardView
- **Suggestion:** keep it (whole rows) and name it in the guide, or add a sign that there is more

### B18. TalkBack doesn't read the keyboard's hints as one

- **Where:** Keyboard; all shapes with hints
- **Guide:** "Further decisions", TalkBack: the hint bar reads "A, Open".
- **Now:** The key and its word are two separate texts.
- **Why:** don't know
- **Picture:** no picture
- **Code:** Ui.kt, Hint
- **Suggestion:** change it

### B19. The camera of a phone held sideways

- **Where:** Settings, setup, keyboard; phone sideways
- **Guide:** "Further decisions", Phones keep clear of the camera: fireClearOfCamera once, with a gap of 8.
- **Now:** The settings and the setup keep Android's own safe area, without the 8. The keyboard only keeps clear of Android's navigation bar, so a camera can lie over its outer keys.
- **Why:** don't know
- **Picture:** no picture
- **Code:** SettingsUi.kt, EmberApp; KeyboardUi.kt, KeyboardView
- **Suggestion:** change it

### B20. Second lines longer than one line

- **Where:** Settings, Typing and Controls; 16:9 (the G2), beside the panel
- **Guide:** "Screens", Settings: beside the panel a row's second text is one line.
- **Now:** "Clipboard history", "Keys" and "Speed up while holding" need two lines on the G2. The kit cuts after two, so "Clipboard history" may lose its last words.
- **Why:** don't know
- **Picture:** phone_set_controls shows two lines on a phone; no picture of these rows on the G2
- **Code:** SettingsUi.kt, TypingTab and ControllerTab
- **Suggestion:** change it: short lines, the rest in the panel

### B21. "Button layout" doesn't ask for the letter

- **Where:** Settings, Controls; all shapes, with a controller
- **Guide:** "Screens", The confirm button: after the press the app asks once "Which letter is on that button?".
- **Now:** From the settings the step ends after the press. The letter has its own rows below.
- **Why:** don't know
- **Picture:** no picture
- **Code:** SettingsActivity.kt, next
- **Suggestion:** change it

### B22. No message "Confirm button set"

- **Where:** Setup and settings; with a controller
- **Guide:** "Screens", The confirm button: the message is "Confirm button set".
- **Now:** The step itself changes to "Ember confirms with A" and waits for Next.
- **Why:** don't know
- **Picture:** no picture of the answered step
- **Code:** Setup.kt, ConfirmButton
- **Suggestion:** keep it and change the guide, since Ember has a step of its own

### B23. The focus is on a button that A doesn't press

- **Where:** Setup, "Press the button you use to confirm"; all shapes, with a controller
- **Guide:** "Focus" and "Screen layout": what has the focus is what A presses.
- **Now:** "I only use touch" is cream, but A and B are both the answer to the question.
- **Why:** don't know
- **Picture:** controller_setup_confirm_handheld, upright_setup_confirm_controller
- **Code:** Setup.kt, ConfirmButton
- **Suggestion:** change it: no focus there until the press

### B24. "It is one of the four on the right"

- **Where:** Setup, the same step; all shapes
- **Guide:** "Screens", The confirm button: no text speaks of the bottom or the right button.
- **Now:** The sentence points at the four buttons at the right of the device.
- **Why:** don't know
- **Picture:** controller_setup_confirm_handheld
- **Code:** Setup.kt, ConfirmButton
- **Suggestion:** change it: the guide's words, "Then choose the letter on it."

### B25. The first step says more than one sentence

- **Where:** Setup, Welcome; all shapes, when no button is asked for
- **Guide:** "Screens", What a setup asks, 1: "what the app is, in one sentence".
- **Now:** It lists the parts of the setup and says that there is no internet access.
- **Why:** don't know
- **Picture:** real_setup_welcome_known_handheld, phone_setup_welcome
- **Code:** Setup.kt, Welcome
- **Suggestion:** change it: one sentence, with the one about the internet kept

### B26. Cards are 4 narrower than the field and the buttons

- **Where:** Setup; all shapes
- **Guide:** "Screens", Setup: the words, the cards and the row of buttons are equally wide.
- **Now:** Each card keeps 4 at each side for its glow, so its edge doesn't line up with the title, the field and the buttons.
- **Why:** don't know (the code names the glow)
- **Picture:** controller_setup_try_handheld, phone_setup_try_controller
- **Code:** Setup.kt, CardRow
- **Suggestion:** change it, if the kit's own cards stand flush

### B27. A card's line is cut

- **Where:** Settings, first page, "Look and sound"; phone upright
- **Guide:** "Screens", Settings: a card's line should fit; the shared three have short ones.
- **Now:** "Theme, accent, ke..."
- **Why:** don't know
- **Picture:** phone_settings_home
- **Code:** SettingsUi.kt, emberSharedCards
- **Suggestion:** change it: a shorter line

### B28. The list of "Controller" on a very small screen

- **Where:** 480 x 320; with a controller
- **Guide:** "The same everywhere", 5: the row with the focus always stands clear of the fade.
- **Now:** Its edges touch the soft ends a little.
- **Why:** don't know (docs/STATUS.md, "known limits")
- **Picture:** small_controller_list
- **Code:** SettingsUi.kt, ControllerList
- **Suggestion:** change it, or keep it as a known limit

### B29. Buttons are 42 high

- **Where:** Settings, windows, tour; all shapes
- **Guide:** The kit's button (FireButton) is 44 high.
- **Now:** Ember asks for 42 everywhere outside the setup.
- **Why:** don't know
- **Picture:** real_about_handheld, tour_43_controller
- **Code:** SettingsUi.kt, Pill and ControllerList; Licences.kt, AboutEmber
- **Suggestion:** change it: the kit's own height

### B30. Quiet lines are too thin

- **Where:** Tour lists and labels; the field of "Try it"; all shapes
- **Guide:** "Colours, type and logos", Plain text: Medium, also in quiet lines, through fireText.
- **Now:** Ember's own text part T writes them in Normal. The field has its own text style, 18 large.
- **Why:** don't know
- **Picture:** tour_43_controller, real_setup_try_done_handheld
- **Code:** Ui.kt, T; Setup.kt, TryField
- **Suggestion:** change it

### B31. Two wordings for the same thing in the tour

- **Where:** Cards 1 and 2; labels (16:9) against lists (the other shapes)
- **Guide:** "Further decisions": same thing, same name.
- **Now:** "Close keyboard" and "Close the keyboard"; "Move" and "Move between the keys"; "Or Search, Done" and "Or Search, Go, Done".
- **Why:** don't know (the code says of one: short, so it stays clear of the edge)
- **Picture:** real_tour_type_handheld against tour_43_controller
- **Code:** Setup.kt, TypeCallouts, ShortcutCallouts, typeTour and shortcutTour
- **Suggestion:** change it: the short words everywhere

### B32. Different signs for the same thing

- **Where:** Keyboard; all shapes
- **Guide:** "Screens": the sliders are for settings. The board "Letters" has a pencil for the edit tools.
- **Now:** The key "Settings" in the edit tools has a gear, the button below it the sliders. The edit tools have the text caret, which is also the sign of the card "Try it".
- **Why:** don't know
- **Picture:** ember_real_edit, ember_real_letters, real_settings_home_handheld
- **Code:** Ui.kt, iconPaths; Layouts.kt, edit and editKey
- **Suggestion:** change it: the sliders, and one sign for the edit tools

### B33. Only some edit tools have an icon

- **Where:** Keyboard, edit tools; wide screens
- **Guide:** "The same everywhere", 3: icons in every row or in none.
- **Now:** Copy, Cut, Paste, Undo and Redo have one; Select all, Word and Line start / end have none.
- **Why:** don't know
- **Picture:** ember_real_edit
- **Code:** Layouts.kt, edit
- **Suggestion:** change it, or say in the guide that the rule is not for keys

### B34. "Letter on the button" is a group with two rows

- **Where:** Settings, Controls; all shapes
- **Guide:** "Further decisions", Button layout: "Letter on the button" (A or B) is a row in the group "Buttons".
- **Now:** A group of its own with the rows A and B.
- **Why:** don't know
- **Picture:** real_set_controls_handheld
- **Code:** SettingsUi.kt, ControllerTab
- **Suggestion:** change it: one row

### B35. Start goes on in "Try it yourself" without a hint

- **Where:** Setup, and opened from the settings (there with a hint bar); all shapes, with a controller
- **Guide:** "Screen layout", 3: a hint shows what a button does.
- **Now:** Start does what Skip or Next does. No hint names it.
- **Why:** don't know
- **Picture:** real_try_from_settings_handheld
- **Code:** SettingsActivity.kt, dispatchKeyEvent
- **Suggestion:** change it: a hint in the settings' bar, or no Start there

### B36. No test against glass on windows, tour cards and tips

- **Where:** Tests
- **Guide:** "Shared parts", Dialogs (new since kit 42): each app has a test for this.
- **Now:** The buttons are right in the code (Quiet or accent), but no test guards it.
- **Why:** the rule is newer than Ember's kit 42
- **Picture:** no picture
- **Code:** EmberTouchTest.kt
- **Suggestion:** change it, with the next kit

### B37. "Ember is not your keyboard": the button's focus

- **Where:** Settings; all shapes
- **Guide:** "Shared parts", Empty screens: the button "takes focus, Grow".
- **Now:** The button has the ring inside (Dense), as every button of the kit.
- **Why:** don't know
- **Picture:** real_not_your_keyboard
- **Code:** SettingsUi.kt, NotYourKeyboard
- **Suggestion:** keep it and change the guide, if the other apps look the same

### B38. Old code that isn't used

- **Where:** Not on screen
- **Guide:** "The same everywhere", 2: one look per element.
- **Now:** KeyCap still has the look from before Firelight. EmberSetupFrame has a panel nobody asks for. A comment names docs/FIRELIGHT.md as the guide.
- **Why:** don't know
- **Picture:** no picture
- **Code:** Ui.kt, KeyCap; firelight/ember/EmberSetup.kt, EmberSetupFrame; SettingsUi.kt, LocalDeadRows
- **Suggestion:** change it: take it out

### B39. Large letters in the keyboard on a phone

- **Where:** Keyboard, edit tools; phone upright with Android's large letters
- **Guide:** "Further decisions", Text size: Ember follows Android up to 1.3 times. No word is cut.
- **Now:** In a run of 31 December the keyboard, 371 to 387 wide, showed "Sele / ct" and lost "end" of "Line start / end". The tour is corrected; the real keyboard has the same keys and was not drawn that way.
- **Why:** don't know
- **Picture:** no picture
- **Code:** firelight/ember/EmberFire.kt, FireEmberKey
- **Suggestion:** change it: check it with a picture, then keep the labels on narrow keys at their usual size

The list in `docs/STATUS.md` has no other open points for the next version.

## C. Unclear in the guide

### C1. Glass in the keyboard

- **Where:** Keyboard; all shapes
- **Guide:** "Surfaces" says never glass inside the keyboard. The board's own part (FireEmberKeyboard) draws the layer's name in glass.
- **Now:** As the board.
- **Why:** don't know
- **Picture:** ember_letters, ember_real_letters
- **Code:** firelight/ember/EmberFire.kt, FireEmberKeyboard
- **Suggestion:** change the guide: say which one counts

### C2. "Layer tabs in the top row"

- **Where:** Keyboard; all shapes
- **Guide:** "Shared parts", Ember's layers: "the layer tabs in the top row, a lit ember on the active one". No board shows such tabs.
- **Now:** No tabs. The active layer's name stands beside an ember in the bar under the keys. Only the emoji groups have tabs. On narrow screens nothing names the layer.
- **Why:** don't know
- **Picture:** ember_real_letters, phone_letters
- **Code:** KeyboardUi.kt, HintBar
- **Suggestion:** change the guide: the name in the bar

### C3. Which bar rules count inside the keyboard

- **Where:** Keyboard; all shapes
- **Guide:** "Screen layout", 3 gives the order, 20 between hints and 56 to touch. It names the keyboard only for the smaller keys (28), and says "only its keyboard stays as it is".
- **Now:** Own order, 14 between hints, 38 to touch (32 on narrow screens).
- **Why:** don't know
- **Picture:** ember_real_letters, phone_clipboard_controller
- **Code:** KeyboardUi.kt, HintBar
- **Suggestion:** change the guide: say that the keyboard's bar is its own, or which rules count

### C4. Hearth or the confirm button first

- **Where:** Setup, first step; all shapes, with Hearth on the device
- **Guide:** "What a setup asks", 1: first everything about Hearth, then the confirm button, unless Hearth sets it, and no step of its own for Hearth. "Tasks inside a setup step": Ember's first step asks for the button with the first press.
- **Now:** The press comes first, then "Hearth is on this device" as the second page of the first step. Someone who then takes Hearth's button layout was asked for nothing.
- **Why:** don't know
- **Picture:** real_setup_welcome_handheld, controller_setup_hearth_handheld
- **Code:** Setup.kt, Welcome and FollowHearth; SettingsActivity.kt, next
- **Suggestion:** change the guide: name Ember's order

### C5. The tour on other shapes than the G2's

- **Where:** Tour; 4:3, square, phones, large letters
- **Guide:** "Screens", Tours speaks only of "a short screen like the G2's".
- **Now:** See A1 to A7.
- **Why:** Paul's points and my own decisions, as named there
- **Picture:** tour_43_controller, tour_square_controller, tour_upright
- **Code:** Setup.kt, Tour, TourList and EditTour
- **Suggestion:** change the guide: lists, smaller drawings, buttons on two lines

### C6. The space between words and a frame

- **Where:** Tour, panels; all shapes
- **Guide:** No number in the guide. The kit's licence page has 24, on narrow screens 18.
- **Now:** The tour's lists have the same: 24, on screens narrower than 600 18.
- **Why:** Paul decided it, 31 December (in the work chat) (the same space as in the kit's other panels); the numbers are my reading of the kit
- **Picture:** tour_43_controller, tour_square_controller
- **Code:** Setup.kt, TourList
- **Suggestion:** change the guide: put the number in

### C7. Setup steps opened from the settings

- **Where:** "Try Ember", "Button layout"; all shapes
- **Guide:** "The setup has no hints" and "one large row" of buttons. Nothing about a single step opened from the settings.
- **Now:** Header, hints and small buttons, as a settings page.
- **Why:** don't know
- **Picture:** real_try_from_settings_handheld
- **Code:** Setup.kt, Frame and TryIt
- **Suggestion:** change the guide: say how it looks

### C8. The header of a licence's own page

- **Where:** Licences; narrow screens
- **Guide:** "Screens", Settings: the same header as the settings pages, with "Settings" beside the name; left out only where it doesn't fit.
- **Now:** The list has "Settings" beside "Licences", the page of a text has not. It is the kit's part.
- **Why:** the kit draws it
- **Picture:** phone_licences, phone_licences_text, licences_own_43
- **Code:** kit: FireLicencePage
- **Suggestion:** a question for the kit

### C9. Large letters and the keys

- **Where:** Keyboard; phones
- **Guide:** "Text size": Ember follows Android up to 1.3. Nothing about keys whose words don't fit then.
- **Now:** The keys follow; in the tour on narrow screens they don't.
- **Why:** my own decision for the tour (31 December); the rest: don't know
- **Picture:** tour_edit_upright_large
- **Code:** firelight/ember/EmberFire.kt, FireEmberKey; Setup.kt, EditTour
- **Suggestion:** change the guide: may the labels on keys stay at their usual size?

### C10. Is Ember's last tour card a last card?

- **Where:** Tour, card 3; all shapes
- **Guide:** "Only a last card names what A does there." A last card ends the tour; Ember's leads to the step "Try it yourself".
- **Now:** A says "Try it", on the card and in the bar. "Start Skip tour" stays, because the button doesn't only end the tour.
- **Why:** Paul decided it, 31 December (in the work chat)
- **Picture:** real_tour_edit_handheld
- **Code:** Setup.kt, hintsOf and TourButtons
- **Suggestion:** keep it

## D. Not checked

### D1. Settings on 4:3

- **Missing:** no picture of any page or of the cards (622 x 467); square has only "Look and sound" (square_set_look_circles); a phone held sideways has none
- **How:** pictures

### D2. Settings on a phone with a controller

- **Missing:** pictures only by touch, apart from the row of colours and the 320 wide System page
- **How:** pictures

### D3. The pages "Hearth" and "Try it"

- **Missing:** only on 1280 x 720 (real_set_hearth, real_set_try); none on the G2, a phone, 4:3 or square
- **How:** pictures

### D4. Settings rows further down

- **Missing:** Typing (Clipboard history, Keys, Accents) and Controls (Deleting, Moving) on the G2
- **How:** pictures; belongs to B20

### D5. Setup steps on 4:3, square and a phone sideways

- **Missing:** 4:3 and sideways have only the letters and the tour; square also "Look" and "Try it yourself". Missing: Welcome (with the small logo), Turn on, Hearth, confirm button, letter, Done
- **How:** pictures

### D6. The answered confirm step

- **Missing:** "Ember confirms with A", and the step opened from "Button layout"
- **How:** pictures

### D7. Tour on the smallest screens

- **Missing:** 480 x 320, 640 x 360 by touch or with large letters, 320 x 640, tablets
- **How:** pictures; belongs to B7

### D8. The keyboard on 4:3, square and a phone sideways

- **Missing:** no picture. On phones none of the symbols, the number pad, the accents and QWERTZ or AZERTY; no size "Small"
- **How:** pictures

### D9. Large letters outside the tour

- **Missing:** settings, windows, licences and the keyboard; only two setup steps have pictures (phone_320_setup_turn_on_large, phone_320_setup_hearth_large)
- **How:** pictures; belongs to B39

### D10. Light, AMOLED and other accents

- **Missing:** only Flare on five screens, and one key popup on Light. No setup step but "Try it yourself", no tour card, no window and no licence on Light or AMOLED
- **How:** pictures

### D11. Messages and rare states

- **Missing:** the two toasts, "Another keyboard is chosen", Hearth missing or too old while Match Hearth is on
- **How:** pictures

### D12. A camera in the display

- **Missing:** no picture with a cutout, upright or sideways
- **How:** a picture with a cutout set; belongs to B19

### D13. Movement, sounds, vibration, TalkBack

- **Missing:** read in the code only: fades, animations off, one sound for each press, how loud the key sounds are
- **How:** only on a device

### D14. Only Paul can try, on the G2

- **Missing:** key popups over a real app; from a normal field into a password field and back; Match Hearth and the letter with the real Hearth; the setup and "Try it yourself" while the keyboard opens; the back gesture; the three tour cards of rc21; about Ember, the source code in the browser and the licences
- **How:** on the device

### D15. Only Paul can try, on other devices

- **Missing:** Ember has never run on a phone, held upright, on a 4:3 or a square screen, with two fingers typing fast, or with a camera in the display
- **How:** on the device
