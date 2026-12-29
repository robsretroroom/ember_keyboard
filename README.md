# Ember

A controller-first keyboard for Android, in [Hearth](https://github.com/robsretroroom/hearth_frontend)'s design.

Ember types anywhere on your handheld: browsers, app stores, sign-in screens, emulators. Every key is reachable with the D-pad or the left stick, and touch works too.

So far, Ember has been tested on a Retroid Pocket G2. Please report what works and what does not.

The letters are QWERTY (English), QWERTZ (German, with ü, ö and ä on their own keys) or AZERTY (French), chosen in the setup and under Settings › Typing. Hold a letter for its accents, such as ä, ö, ü, ß, é or ñ. Number and PIN fields get a large number pad. The ☺ key on the symbols opens the emoji. There are no word suggestions.

## Buttons

| Button | Letters and symbols | Edit tools |
|---|---|---|
| A | Type the key (hold a letter for its accents) | Press the key |
| X | Delete (hold to keep deleting) | Delete |
| Y | Space | Select on or off |
| B | Close the keyboard | Back to the letters |
| L1 | Shift (twice for caps lock) | |
| R1 | Symbols / letters | |
| L2 / R2 | Move the cursor | Move the cursor |
| L3 / R3 (press the sticks) | Previous / next field of a form | Previous / next field of a form |
| Select | Edit tools | Back to the letters |
| Start | Enter, Search, Go or Done (in a form Enter sends it) | Enter, Search, Go or Done |

Holding the D-pad or the stick moves faster the longer you hold it, and the stick moves faster the further you tilt it. Up from the top row goes to the bottom one. Both can be turned off under Controls.

If you confirm with B, the pairs A and B, and X and Y, swap places. The setup asks once, and the hints on the keyboard then show the letters of your device.

The edit tools move the cursor, select text, jump by word, copy, cut, paste, undo and redo, and move between the fields of a form ("‹ Field" and "Field ›").

The emoji come in Unicode's groups, with the ones you used last first. L2 and R2 switch groups, the D-pad moves through them. Ember shows only the emoji your device can draw; nothing is downloaded.

With Clipboard history on (Settings › Typing, off at first), the last three things you copy stand beside the edit tools: move right to reach them, A pastes one, X removes it, B goes back to the tools.

With a finger, the letter you touch stands larger above its key until you lift it, except in password fields. Key popups (Settings › Look and sound) turns that off.

## Sounds

Two switches under Settings › Look and sound:

- **Key click sound** (off at first) gives each key a soft typing sound.
- **Interface sounds** (on at first) play in Ember's settings, setup and tour when you move, choose, switch pages or go back.

Ember's sounds play at Android's media volume. With Hearth installed, "Follow Hearth's Sound volume" makes them as loud as Hearth's own sounds.

## Private by design

Ember asks for no internet access, so nothing you type can leave your device. It keeps nothing you type and learns nothing from it.

- Clipboard history, if you turn it on, stays in memory on this device for an hour and is gone when the keyboard restarts. It never takes anything copied in a password field, nor what an app marks as a password (Android 13 and newer).
- The emoji you used last are kept on this device, only the emoji, never text.

## Install

1. Open the [Releases page](../../releases) and download `Ember-<version>.apk`.
2. Check the download against the `.sha256` file next to it.
3. Install it and open Ember. The setup turns the keyboard on, shows you the buttons and lets you try them. With root, one button turns it on.

Ember needs Android 8.0 or newer.

## With Hearth

Ember can follow Hearth 0.2.0 or newer. There are two switches, both off on a new install:

- **Match Hearth** uses Hearth's theme and accent colour.
- **Use Hearth's button layout** confirms with the same button as Hearth.

Hearth tells Ember directly, so there is no folder to pick and no extra permission. Ember only reads, and sends nothing to Hearth. Your own theme, accent and confirm button stay saved and come back when you turn a switch off.

## Firelight

This app uses Firelight, the design shared by Hearth, Cauldron, Ember, Wildfire and Skewer. How every screen should look
and behave, and the shared building blocks (sizes, colours, focus, surfaces, hints, sounds and logos), are in their own
repo: [firelight_kit](https://github.com/robsretroroom/firelight_kit). Here it is the submodule `firelight_kit`, at the version
Ember uses. After cloning Ember, fetch it with `git submodule update --init firelight_kit`: the build needs it, and GitHub's
ZIP files do not contain it. Ember's own Firelight parts are in `app/src/main/kotlin/app/hearth/ember/firelight/ember`.

## Licence

GNU General Public License v3.0. See [LICENSE](LICENSE). Third-party notices are in [NOTICE.md](NOTICE.md).
