# Status

Up to date on 31 December 2026. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc20**, version code 28, commit `70c1823` on `release-0.3.0`, kit 42 (`cbb11ad`). Newest full release: 0.2.2.

## List for the next version

Not started: wait for Paul's "start". Four points on the tour (Paul, 31 December), each with a test:

1. **Square screen with a controller:** X, Y and B of the card "Move and type" can't be seen or reached. Check the card "More buttons, less moving" too. Everything has to show without scrolling, for example with a smaller drawing. If that doesn't fit, also with large letters: show Paul a mockup first.
2. **4:3:** the text of the list almost touches the frame at the right. Give it the same space there as in the kit's other panels, on the small screen too.
3. **The last card, "Fix text with Select":** the hint of A says "Try it", as its button does, not "Next" (the guide: only a last card names what A does there).
4. **The same card, every screen size:** the lit frame round the edit tools runs to the left and right edge of the screen, and its glow is cut off (the guide: clear of the screen edge, the same air on every side). Claude's mockup, waiting for Paul's yes: the keyboard as wide as the card above it, 12 clear at the bottom, all four corners round. Only in the tour; the real keyboard keeps its full width.

Compare the three tour cards in 16:9, 4:3, square and on a phone, upright and sideways, with and without a controller, also with large letters.

- Then the full 0.3.0, if everything is right, on his word (his plan of 31 December). Ember has no menus to change.

## Only Paul can try

Ember has never been tried on a phone, or on any device held upright or with a 4:3 screen. He hasn't reported on any of this yet:

- **G2:** key popups of the top row over an app: the app stays still, and a tap just above the keyboard reaches it. Popups on the number pad and at key size "Large".
- **G2:** from a normal field straight into a password field and back: no jump or flicker, and no popups there.
- **G2:** Match Hearth switched on in the first step with the real Hearth: 6 steps become 5. The letter of the confirm button coming from the real Hearth.
- **G2:** the setup with the controller, "Try it yourself" while the keyboard opens and closes, the "Controller" list, the red icon.
- **G2, new in rc20:** only the owner line at the top of Ember's licence.
- **G2, since rc19:** the settings open on the last page's card, also from the Ember icon on the keyboard; the focus is back on the row after a window, the tour and "Try it", also after a finger; Android's back gesture; Start on every card of the tour.
- **G2, since rc17:** the setup's large buttons with the controller and by touch, B in "Back"; "Try it yourself" while the keyboard opens. A finger on "A Select" in the settings: it does what A does on the row that had the focus. The windows' own hints.
- **G2, since rc16:** "About Ember", "Source code" (opens the browser) and the licences: up and down in the list, L1 and R1 for the text, B back to the row. Whether the long text of the first row opens without a wait.
- **Phone or 4:3:** the setup by touch, the logo at the top held upright, its buttons above Android's own bar and above the open keyboard, then a controller's first press. Typing fast with two fingers.

## Open faults and known limits

- No open faults.
- A PIN field that the app doesn't mark as one shows the key popups. Paul: fine.
- Ember can't know what is held when it opens: it goes by Android's repeats and ignores a direction for 0.3 seconds. A very quick new press can be missed.
- "Hearth is on this device" is left out when Hearth answers too late. Paul knows; leave it unless he sees it.
- On 480 x 320 the focused row of the "Controller" list touches the soft edge a little.

## Decisions that stand neither in the guide nor in the code's comments

- The final version is 0.3.0 "Firelight". Ember stays on Android 8. Accents are saved by position: new ones only at the end.
- **Sounds:** Android's media volume. "Follow Hearth's Sound volume" only with Hearth installed, off at first. "Key click sound" off, "Interface sounds" on. One press, one sound; ways back play Back, "Skip" plays Select, "Skip tour" Back.
- **Key popups:** the lighter brown with the thin accent edge; for keys that type one letter, digit or symbol, not emoji, ".com" or accents; never in password and PIN fields. On at first. The clear strip above the keys is there only when popups are.
- **Setup:** Welcome (confirm button by a press, then Hearth), Turn on (can't be skipped), Your keys, Look, Tour and try, Done. "Look" is left out while Match Hearth is on and Hearth is there. "Next" on the first step brings the confirm question later; "I only use touch" goes on to the letter layout, which starts with the device's language on new installs only. "Run the setup again" asks nothing first and keeps the settings.
- **Without button hints** (narrow, no controller) the setup keeps its words; the one exception is "Tap here, then type", without tasks, "Skip" until something is typed. The tasks come back with a controller, and what was typed counts.
- "Skip" in "Try it yourself" is glass, not in the accent colour (Paul, 31 December).
- **The last page** (`SettingsActivity.lastPage`) is only in memory, as long as Ember's process lives; that is also as long as Ember is the keyboard. A row that opens a part of the setup gives its title (`openFromSettings`), and that row has the focus again afterwards.
- **The tour's cards:** where the hints show, only "Next" stands on the card; else Back, Skip tour and Next.
- **Hints by touch:** a finger takes the focus away (Android), so "A Select" does what A did on the thing that had it when the finger came down (`ConfirmTap`). After a page change by touch nothing has the focus yet, and it does nothing, as A.
- "Button layout" opened from the settings has no hint until the button was pressed: A and B are the answers there.
- "Show button hints" off always wins and hides the slim touch row too. The keyboard decides when it opens, so its height doesn't change while typing.
- "Use Hearth's button layout" locks "Button layout"; the letter is locked only when Hearth sends one. "Controller" is never locked.
- "A Select" leaves the bar, and A is silent, where A does nothing. Start closes the settings without a hint.
- The accent heading says "Set in Hearth" while Hearth sets the colour, also with the focus on a circle.
- "About this setting" is there only from 800 x 440; a test checks that every text fits.
- On 4:3 and square screens option cards stand one under the other as soon as a word would be cut (rc15, Claude's way to meet "no word is cut").
- "Latest debug build" (25 December, a Firelight build) stays; the full release replaces it.

- **Licences:** the kit leaves out lines made only of dashes or equals signs and joins the others; a test checks that no word is lost. The texts come from `LICENSE` and `NOTICE.md`; a new part goes into `NOTICE.md` and `emberLicences` (a test compares them). The settings stay behind the page unseen, so the focus is on its row again afterwards. Start does nothing there, as in the old window.

## Decided against

- For Ember: updates, "What changed", backup, "Follow system", an "Animations" switch (it follows Android), a row "Learn the confirm button", a splash, a quick menu.
- Android's backup: a restored one made Ember skip the setup after a new install.
- Cards instead of rows for the Hearth step; small accent circles with a ring; the darker popup (look 2).
- Sample words on the tour's third page on the G2: no room.

## Later

- **The full 0.3.0,** on Paul's word, best after a few days with the test version. The order of the apps: Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, Roost last; each one only when Paul says so. The workflow changes of `release-0.3.0` go into `main` with it. **Pushing a new version number to `main` publishes the full release at once.** These two files come to `main` then; until that day Paul tells a new chat the branch.
- Google's check of developers from 2027 on concerns all seven apps. The guide chat takes care of it; nothing to do here.
- The `kit-…-test` branches: the guide chat decides when they go.

## Learned while building and testing

- A test must close its activity (`close()`), or the next one finds every text twice. `HearthTheme` lives for the whole run: `forgetHearth()` before each test. Compose's wait takes two seconds when no screen is open.
- A controller in a test: `FireController.setInUse` by reflection, or "Controller" on. A key event without a device doesn't count as one.
- Compose keeps the focus off clickable things in touch mode; `FocusBox` sets `canFocus` itself. A frame in a `BoxWithConstraints` comes a moment later: ask for the focus with `ask()`.
- Android's touch mode in a test: `setInTouchMode` alone doesn't reach an open window; tell its `ViewTreeObserver` too (`afterAFingerTheFocusComesBackWithTheFirstButton`). `lastPage` lives for the whole run: set it to 0 first.
- In a `FireHint` name `onClick` when it isn't the lambda at the end: the fourth place is `onFirst` since kit 42.
- The kit lifts the focused key: what is drawn on a key needs `zIndex`. In `Prefs`, `init` runs before the saved properties exist.
- Kit commits that a released version uses must never be deleted: the builds fetch them.
