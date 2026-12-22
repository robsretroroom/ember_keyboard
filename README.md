# Ember

A controller-first keyboard for Android, in [Hearth](https://github.com/robsretroroom/hearth_frontend)'s design.

Ember types anywhere on your handheld: browsers, app stores, sign-in screens, emulators. Every key is reachable with the D-pad or the left stick, and touch works too.

So far, Ember has been tested on a Retroid Pocket G2. Please report what works and what does not.

The layout is English QWERTY. Hold a letter for its accents, such as ä, ö, ü, ß, é or ñ. Number and PIN fields get a large number pad. There are no word suggestions.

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

Holding the D-pad or the stick moves faster the longer you hold it, and the stick moves faster the further you tilt it. Up from the top row goes to the bottom one. Both can be turned off under Controller.

If you confirm with B, the pairs A and B, and X and Y, swap places. The setup asks once, and the hints on the keyboard then show the letters of your device.

The edit tools move the cursor, select text, jump by word, copy, cut, paste, undo and redo, and move between the fields of a form ("‹ Field" and "Field ›").

## Private by design

Ember asks for no internet access, so nothing you type can leave your device. It keeps no history and learns nothing from what you type.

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

This app uses Firelight, the design shared by Hearth, Cauldron, Ember and Wildfire. How every screen should look and
behave is written down in [docs/FIRELIGHT.md](docs/FIRELIGHT.md); the shared building blocks (sizes, colours, focus,
surfaces, hints and logos) are the Firelight kit in `app/src/main/kotlin/app/hearth/ember/firelight`. Both are the same in all four apps. Change them in
Hearth first, then copy them unchanged to the others: the build checks this and fails when a copy differs.

## Licence

GNU General Public License v3.0. See [LICENSE](LICENSE). Third-party notices are in [NOTICE.md](NOTICE.md).
