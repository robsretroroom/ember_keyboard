# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc32**, second build, version code 35, commit `b481ebd` on `release-0.3.0`, kit beta (`d27003c`, 45 in the code). It replaced the first one (code 34, `9081872`) on Paul's word; he deleted that himself, because a chat may not delete a release. Newest full release: 0.2.2.

## List for the next version

**0.3.0-rc33 with kit gamma** (`a0cf8f7`, 46 in the code). Build only on Paul's "start". The round is `rounds/rc33.md` on the kit's `main` ("For every app" and "Ember"), the picture `mockups/30-ember-centred-keys.jpg`, B: read both again at the start.

**Where it stands (2 January):** built on `firelight-kit` (`4154761`), not released, references not updated yet. Paul agreed to the points below. Stopped before the release, waiting for his answer on three things: (1) card 2 of the tour shows the list on the G2 with normal letters; proposal: the keyboard without the sentence (a third text, `null`, as on card 3); (2) 411 wide with large letters: caps lock moves L1 to the bar, and the keyboard gets a row higher; proposal: the taller caps lock sign always decides for L1; (3) key size Small on narrow screens: the bar has one more row; proposal: leave it. Then one full run before the release.

- **Every letter and sign stands in the middle of its key,** with and without a badge, on every layer, key size and theme: `EmberBadge.down` goes. Comma and point in the middle by their ink, also without badges.
- **One badge:** 12 high, letters of 9, 2 from the key's edge. It replaces the two sizes, and the signs on the lower edge of low keys (rc24).
- **Where the badge would touch the sign** it goes, and the bar says that button. "Touch" here: less than 2 free between what is drawn of both.
- **Test:** every sign at the same place with and without badges. From the kit nothing else; the keyboard stays solid.
- **To settle with Paul before the start** (the proposal stands first):
  1. The tour's lowest keys have the badge beside the word, both together in the middle (rc31), so the word isn't. Proposed: the word in the middle there too, and the badge only where it has room.
  2. "Select" in the tour keeps its "Y" only from 5 (rc32). Proposed: the same rule as everywhere, so the 5 goes.
  3. The tour's keyboard has no bar to name a button without a badge. Proposed: card 2 shows its list as soon as one badge has no room.
  4. At 2 from the edge the focus ring (2 wide, inside the key) runs over the badge's outer corner on the focused key. Proposed: leave it at 2; the test that wants 1 free there allows it on that key only.

- The full 0.3.0, if everything is right, on his word (his plan of 31 December). The guide chat checks the whole app once before it.

## Only Paul can try

Empty: Paul closed the whole list on 2 January, 0.3.0-rc32 included. What he notices he reports as a fault.

Only what is new in a version comes here, in five short lines at most. It goes out again with the next version, unless he reports something.

## Open faults and known limits

- **Testing** goes by the kit's "Testing without waiting" since 2 January (`CLAUDE.md`, Tests). Only on `firelight-kit` so far: the release branch gets it with the next merge.
- **"Clear all" in the G2's recent apps took Ember's place as the default keyboard away** (Paul, 1 January), when Ember's settings were among them: a forced stop, after which Android chooses another keyboard for good. Since rc31 the settings stay out of the recent apps. Android can still show the app that was open last.
- In rc23 and older the left stick can move on by itself after it is let go; corrected in rc24.
- A PIN field that the app doesn't mark as one shows the key popups. Paul: fine.
- Ember can't know what is held when it opens: it goes by Android's repeats and ignores a direction for 0.3 seconds. A very quick new press can be missed.
- "Hearth is on this device" is left out when Hearth answers too late. Paul knows; leave it unless he sees it.
- Ember has never been tried on a phone, or on any device held upright or with a 4:3 screen: only the tests' pictures show those.
- On 480 x 320 the focused row of the "Controller" list touches the soft edge a little.

## Decisions that stand neither in the guide nor in the code's comments

- The final version is 0.3.0 "Firelight". Ember stays on Android 8. Accents are saved by position: new ones only at the end.
- **Sounds:** Android's media volume. "Follow Hearth's Sound volume" only with Hearth installed, off at first. "Key click sound" off, "Interface sounds" on. One press, one sound; ways back play Back, "Skip" plays Select, "Skip tour" Back.
- **Key popups:** the lighter brown with the thin accent edge; for keys that type one letter, digit or symbol, not emoji, ".com" or accents; never in password and PIN fields. On at first. The clear strip above the keys is there only when popups are; the app behind stays still, and a tap on the strip reaches it.
- **Setup:** Welcome (confirm button by a press, then Hearth), Turn on (can't be skipped), Your keys, Look, Tour and try, Done. "Look" is left out while Match Hearth is on and Hearth is there. "Next" on the first step brings the confirm question later; "I only use touch" goes on to the letter layout, which starts with the device's language on new installs only. "Run the setup again" asks nothing first and keeps the settings.
- **Without button hints** (narrow, no controller) the setup keeps its words; the one exception is "Tap here, then type", without tasks, "Skip" until something is typed. The tasks come back with a controller, and what was typed counts.
- "Skip" in "Try it yourself" is glass, not in the accent colour (Paul, 31 December). From the settings "Back" stands there alone.
- **The last page** (`SettingsActivity.lastPage`) is only in memory, as long as Ember's process lives; that is also as long as Ember is the keyboard. A row that opens a part of the setup gives its title (`openFromSettings`), and that row has the focus again afterwards.
- **The tour's cards:** where the hints show, only "Next" stands on the card; else Back, Skip tour and Next.
- **Hints by touch:** a finger takes the focus away (Android), so "A Select" does what A did on the thing that had it when the finger came down (`ConfirmTap`). After a page change by touch nothing has the focus yet, and it does nothing, as A.
- "Button layout" opened from the settings has no hint until the button was pressed: A and B are the answers there, so nothing has the focus, and Start cancels. Then it asks for the letter, unless Hearth sends it.
- **Symbols:** "More" took its room from the space bar alone, so every other key of the first page kept its place. L1 turns the page, with the focus in its place, and pressed again it goes back to the very key; Shift stays as it was. The second page keeps the numbers on top; its third row is ten keys wide, so all the signs fit.
- **The buttons on their keys** (Paul, 1 January, rc23; `Buttons.kt`): what a button does, where it is said and whether its badge fits is worked out there, from the room on the key. Each button is said once, on its key or in the bar. L2 and R2, and L3 and R3, go together. While accents are open there are none; on an entry of the clipboard X is in the bar.
  - Low keys (under 45.5 with the 3 around them: the size "Small", and some of the tour's) have a smaller badge, or their signs stand on the lower edge (Paul, 1 January, rc24).
  - The tour's lowest keys (under 37.5) have the badge beside the word, where it has room; else it goes and the word stands in the middle. The word never gets smaller (Paul, 1 January, rc31).
  - On card 3 of the tour "Y" goes where less than 5 is between it and "Select" (`SELECT_CLEAR`). The 5 counts only there: everywhere else the badges stay as they are (Paul, 2 January).
  - In the edit tools Select stands on "ABC"; where it has no room, B's "Letters" is enough. R1 works there too, so the bar names it. L3 and R3 also work on the other layers and are only named in the edit tools, as before.
  - On a wide screen the hints always show (the guide), so the badges do too, also by touch.
  - A narrow bar has one row where that is enough for every layer, else two (three at 320 with large letters), so no key moves when the layer changes. The number pad counts for itself.
  - Tour card 2 shows the letters with them; where the keys get too low, the list with the handheld ("More buttons, less moving").
- **"Follow system"** (Paul, 1 January; it replaces his earlier no): the last theme, Light or Dark as Android shows, never AMOLED. "Dark" stays the default. When Android switches, the same field goes on where it was for two seconds (`goesOn`), because Android or the app behind may open the keyboard again. Android's start screen has a style of its own for it (`EmberSystem`).
  - In the setup the four stand side by side where all fit whole (measured), else one row "Theme" opens the list. Both lists of choices are one window (`ChoiceList`); over the setup it has no hints, as the guide says.
- **Texts in the settings:** without "About this setting" beside them, rows show all their lines.
- **The settings' cards:** each line has shorter ones (`shorterLines`), and the longest that fits on one line is taken.
- **Messages** are Ember's own (`SettingsActivity.say`), never Android's. With an ember or a coal they chime in place of the sound of the press; so "Source code" and "Use root instead" make their sound only when it is clear how they end (`ownSound`).
- **A row that Hearth sets:** only a tap with the finger says "Hearth sets this. See Settings, Hearth". A does nothing, is silent and has no hint (Paul, 1 January). The comment at `onLockedTap` in kit alpha says otherwise and is wrong.
- "Show button hints" off always wins and hides the slim touch row too. The keyboard decides when it opens, so its height doesn't change while typing.
- "Use Hearth's button layout" locks "Button layout"; the letter is locked only when Hearth sends one. "Controller" is never locked.
- "A Select" leaves the bar, and A is silent, where A does nothing. "Start Close" stands in the settings' bar. In "Try it yourself" Start does nothing.
- The accent heading says "Set in Hearth" while Hearth sets the colour, also with the focus on a circle.
- "About this setting" is there only from 800 x 440; a test checks that every text fits.
- On 4:3 and square screens option cards stand one under the other as soon as a word would be cut (rc15, Claude's way to meet "no word is cut").
- "Latest debug build" (25 December, a Firelight build) stays; the full release replaces it.

- **Licences:** the kit leaves out lines made only of dashes or equals signs and joins the others; a test checks that no word is lost. The texts come from `LICENSE` and `NOTICE.md`; a new part goes into `NOTICE.md` and `emberLicences` (a test compares them). The settings stay behind the page unseen, so the focus is on its row again afterwards. Start does nothing there, as in the old window. At the top of Ember's own licence stands only the owner line.

- **An empty clipboard history** says "What you copy shows here" in the middle row: a key without an action but with a label (`CLIPS_EMPTY`). From 640 wide.
- **A, B and Start** count in the settings only when they went down there (`beganHere`); a cancelled press does nothing.

## Decided against

- For Ember: updates, "What changed", backup, an "Animations" switch (it follows Android), a row "Learn the confirm button", a splash, a quick menu, a page after a crash (2 January, in the guide: a keyboard comes back by itself, and its details must never hold what was typed).
- Android's backup: a restored one made Ember skip the setup after a new install.
- Cards instead of rows for the Hearth step; small accent circles with a ring; the darker popup (look 2).
- Sample words on the tour's third page where they have no room, as on the G2.

## Later

- **The full 0.3.0,** on Paul's word, best after a few days with the test version. The order of the apps: Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, Roost last; each one only when Paul says so. The workflow changes of `release-0.3.0` go into `main` with it. **Pushing a new version number to `main` publishes the full release at once.** These two files come to `main` then; until that day Paul tells a new chat the branch.
- Google's check of developers from 2027 on concerns all seven apps. Paul decides about it before the full versions; nothing to do here.
- The `kit-…-test` branches: the guide chat decides when they go.

## Learned while building and testing

- A test must close its activity (`close()`), or the next one finds every text twice. `HearthTheme` lives for the whole run: `forgetHearth()` before each test. Compose's wait takes two seconds when no screen is open.
- A controller in a test: `FireController.setInUse` by reflection, or "Controller" on. A key event without a device doesn't count as one.
- Compose keeps the focus off clickable things in touch mode; `FocusBox` sets `canFocus` itself. A frame in a `BoxWithConstraints` comes a moment later: ask for the focus with `ask()`.
- Android's touch mode in a test: `setInTouchMode` alone doesn't reach an open window; tell its `ViewTreeObserver` too (`afterAFingerTheFocusComesBackWithTheFirstButton`). `lastPage` lives for the whole run: set it to 0 first.
- In a `FireHint` name `onClick` when it isn't the lambda at the end: the fourth place is `onFirst` since kit 42.
- `delay()` in a test runs in real time: what ends by itself after a while uses the view's `postDelayed`. After a change of state a picture needs `rule.waitForIdle()`.
- **Android bundles quick movements into one event** and reads every moment in it. So does Ember (`moment`), or one push counts twice: as movement, and as a D-pad press that Android makes of the same push (`echoes`). `Android` in `EmberImeHeldTest` does what Android does: with the old code 40 pushes were 48 moves.
- **The stick** reaches Ember as movement, or, when the app got it first, as D-pad presses that Android makes (`FLAG_FALLBACK`). Their release has a `downTime` of its own: never compare it with the press. The stick keeps its direction until the other axis is 1.3 times as strong.
- The kit lifts the focused key: what is drawn on a key needs `zIndex`. In `Prefs`, `init` runs before the saved properties exist.
- GitHub's computer has a real `su` that waits for a password: a test of "Use root instead" sets `SettingsActivity.su`. The guide's rounds are in `rounds/` of the kit's repo.
- `QuickClock` stands in every test class: without it each picture was slower than the one before.
- Kit commits that a released version uses must never be deleted: the builds fetch them.
