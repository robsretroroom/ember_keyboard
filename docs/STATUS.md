# Status

Up to date on 30 December 2026. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc15**, version code 23, commit `7e8eb80` on `release-0.3.0`, kit 39 (`243a43c`). Newest full release: 0.2.2.

## List for the next version

**0.3.0-rc16 with kit 40** (`56e4fca`), Paul's list of 30 December. Not started: wait for his "start". Read "Kit 40" in the kit's `CHANGES.md`, and in the
guide "About", "Licences", "Same order everywhere", "Long names" and "Going back by going forward".

1. **System:** Access ("Android keyboard list"), Help, About. About: "About Ember", "Source code", "Licences" (`FireAboutDialog`, `FireAboutWords`), then "Private by design". The version row goes.
2. **Licences:** the kit's page (`FireLicences`, narrow `FireLicencePage`), one row for each part, with owner and full text, instead of Ember's own window.
3. **Look and sound:** "Sound and feel" last: Interface sounds, Key click sound, Follow Hearth's Sound volume, Vibration. **Controls** starts with "Buttons": Controller, Button layout, Letter on the button; no "Learn the confirm button". Rows only move, every saved setting stays.
4. **Long titles** take a second line on a narrow screen (the kit does it). `WholeToggleRow` goes if no word is cut without it, also in the line under the title; else keep it and tell Paul.
5. **"Going back by going forward"** goes into `CLAUDE.md`.

## Only Paul can try

Ember has never been tried on a phone, or on any device held upright or with a 4:3 screen. He hasn't reported on any of this yet:

- **G2:** key popups of the top row over an app: the app stays still, and a tap just above the keyboard reaches it. Popups on the number pad and at key size "Large".
- **G2:** from a normal field straight into a password field and back: no jump or flicker, and no popups there.
- **G2:** Match Hearth switched on in the first step with the real Hearth: 6 steps become 5. The letter of the confirm button coming from the real Hearth.
- **G2:** the setup with the controller, "Try it yourself" while the keyboard opens and closes, the "Controller" list, the red icon.
- **Phone or 4:3:** the setup by touch, its last line above Android's own bar and above the open keyboard, then a controller's first press. Typing fast with two fingers.

## Open faults and known limits

- No open faults.
- A PIN field that the app doesn't mark as one shows the key popups. Paul: fine.
- Ember can't know what is held when it opens: it goes by Android's repeats and ignores a direction for 0.3 seconds. A very quick new press can be missed.
- "Hearth is on this device" is left out when Hearth answers too late. Paul knows; leave it unless he sees it.
- On 480 x 320 the focused row of the "Controller" list touches the soft edge a little.
- In the picture of the licences "Close" looks unfocused: only the test.

## Decisions that stand neither in the guide nor in the code's comments

- The final version is 0.3.0 "Firelight". Ember stays on Android 8. Accents are saved by position: new ones only at the end.
- **Sounds:** Android's media volume. "Follow Hearth's Sound volume" only with Hearth installed, off at first. "Key click sound" off, "Interface sounds" on. One press, one sound; ways back play Back, "Skip" plays Select, "Skip tour" Back.
- **Key popups:** the lighter brown with the thin accent edge; for keys that type one letter, digit or symbol, not emoji, ".com" or accents; never in password and PIN fields. On at first. The clear strip above the keys is there only when popups are.
- **Setup:** Welcome (confirm button by a press, then Hearth), Turn on (can't be skipped), Your keys, Look, Tour and try, Done. "Look" is left out while Match Hearth is on and Hearth is there. "Next" on the first step brings the confirm question later; "I only use touch" goes on to the letter layout, which starts with the device's language on new installs only. "Run the setup again" asks nothing first and keeps the settings.
- **Without button hints** (narrow, no controller) the setup keeps its words; the one exception is "Tap here, then type", without tasks, "Skip" until something is typed. The tasks come back with a controller, and what was typed counts.
- "Show button hints" off always wins and hides the slim touch row too. The keyboard decides when it opens, so its height doesn't change while typing.
- "Use Hearth's button layout" locks "Button layout"; the letter is locked only when Hearth sends one. "Controller" is never locked.
- "A Select" leaves the bar, and A is silent, where A does nothing. Start closes the settings without a hint.
- The accent heading says "Set in Hearth" while Hearth sets the colour, also with the focus on a circle.
- "About this setting" is there only from 800 x 440; a test checks that every text fits.
- On a narrow screen option cards stand one under the other as soon as a word would be cut (rc15, Claude's way to meet "no word is cut").
- "Latest debug build" (25 December, a Firelight build) stays; the full release replaces it.

## Decided against

- For Ember: updates, "What changed", backup, "Follow system", an "Animations" switch (it follows Android), a row "Learn the confirm button", a splash, a quick menu.
- Android's backup: a restored one made Ember skip the setup after a new install.
- Cards instead of rows for the Hearth step; small accent circles with a ring; the darker popup (look 2).
- Sample words on the tour's third page on the G2: no room.

## Later

- **The full 0.3.0,** on Paul's word, best after a few days with a test version. The order of the apps: Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, Roost last; each one only when Paul says so. The workflow changes of `release-0.3.0` go into `main` with it. **Pushing a new version number to `main` publishes the full release at once.** These two files come to `main` then; until that day Paul tells a new chat the branch.
- Google's check of developers from 2027 on concerns all seven apps. The guide chat takes care of it; nothing to do here.
- The `kit-…-test` branches: the guide chat decides when they go.

## Learned while building and testing

- A test must close its activity (`close()`), or the next one finds every text twice. `HearthTheme` lives for the whole run: `forgetHearth()` before each test. Compose's wait takes two seconds when no screen is open.
- A controller in a test: `FireController.setInUse` by reflection, or "Controller" on. A key event without a device doesn't count as one.
- Compose keeps the focus off clickable things in touch mode; `FocusBox` sets `canFocus` itself. A frame in a `BoxWithConstraints` comes a moment later: ask for the focus with `ask()`.
- The kit lifts the focused key: what is drawn on a key needs `zIndex`. In `Prefs`, `init` runs before the saved properties exist.
- Kit commits that a released version uses must never be deleted: the builds fetch them.
