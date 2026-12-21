# Firelight

Firelight is the design of Hearth, Cauldron, Ember and Wildfire. This file is the same in all four repositories.
Change it in Hearth first, then copy it unchanged to the other three: `tools/check-firelight.sh` fails the build of
an app whose copy differs from Hearth's, the same as for the Firelight kit.

The mockups and notes are on the design canvas "Kindling UI rework", page "Firelight — all four apps":
https://claude.ai/artifact/6NdwN6kpczfkJKexAX8eSW (opens for its owner). When this file and the canvas disagree,
this file wins.

## The idea

Warmth, fire and home, **invoked, not shown**. Nothing on screen pretends to be a real fire: no flames drawn as
decoration, no sparks, no smoke, no flicker. The feeling comes from warm colours, a soft warm light from below,
smoked glass, a cream glow on the focused item, lit and unlit embers for on and off, and a serif for titles.

- Nothing moves on its own in the background. Animation only answers something the player does or marks a moment:
  focus, page changes, splash, setup, tours, the handover from Hearth to Cauldron.
- Every element stays where it is in the apps today. Firelight changes the look, not the places.
- The four apps look like one family: same header, same hint bar, same focus, same settings layout, same setup.

## The Firelight kit

Six files in `ui/firelight` (Ember and Wildfire: `firelight` beside their UI code), the same in all four apps apart
from the package line. Use them; do not rebuild their parts by hand.

| File | What it holds |
|---|---|
| `FireSpec.kt` | Every measurement: focus (GROW 4, RING 1, GLOW 8, INNER_RING 2, REACH 12), GAP 24, EDGE 12, header and hint bar 56, corner radii, focus time. |
| `FirePalette.kt` | `FirePal`, every colour of Dark, Light and AMOLED; `firePal(mode, accent)`; `fireModeOf(name, isDark)` for Hearth's theme names. |
| `FireFocus.kt` | `Modifier.fireFocus(...)`: the one focus of all four apps, `Grow` or `Dense`. |
| `FireSurfaces.kt` | `fireGlass`, `fireSolid`, `FireBackdrop` (background, artwork, warm light), `FireEmberDot`. |
| `FireHints.kt` | `FireHintRow`: hints that are measured and dropped by priority, never guessed. |
| `FireMarks.kt` | `FireMark`: the four logos in one colour, with the flame size for setup. |

## Screen layout

Every screen, in every app:

1. **Header**, 56 high: the logo (or tabs, or a back button) on the left; search, clock and battery on the right.
2. **Content** in the middle, 28 from the sides (16 on compact screens, as Hearth's `sidePad()`), at least `FireSpec.EDGE` (12) below the header and above the bar.
3. **Hint bar**, 56 high: touch buttons on the left (Apps, view, Search settings), the controller hints on the right
   in a `FireHintRow`. Every hint is also a touch target.

## Colours, type and logos

- Colours come only from `FirePal`. No colour is written into a screen, so Light can turn focus around.
- The accent tints the glow, the embers and the main action (Enter, Search, Go, Play). The warm base never changes.
- Titles use Fraunces (bundle it in every app and list it under Licences, OFL); all other text the sans.
  Serif titles get a minimum height, never a fixed one.
- Logos are `FireMark`, white on Dark and AMOLED, dark brown on Light. Each app's own animated logo (splash, setup,
  handover) keeps its code and timing but takes `FirePal.mark`, `markCut` and `markDim`.

## Surfaces

- **Glass** (`fireGlass`): tiles, panels and bars over content the app draws itself.
- **Solid** (`fireSolid`): over the game, over a web page, inside the keyboard, and for tour cards. Never glass there.
- **Background** (`FireBackdrop`): always the whole screen. Artwork is blurred the way Hearth does it, with Coil's
  `BlurTransformation` and the Background blur setting (0 to 30, the same slider in every app), never with
  `Modifier.blur`. A game's own page shows its picture sharp. Cauldron's pause menu blurs a still of the game taken
  when it pauses, never the live game.
- **Dimmed layers** behind dialogs, menus and tours use `FirePal.scrim`: dark on Dark and AMOLED, light on Light.

## Focus

The same everywhere, through `Modifier.fireFocus`:

- **Grow** for tiles, cards and covers: grows up to 4 per side (one even scale, only with animations on), a 1 ring and
  an 8 glow outside. These items need 24 between each other and 12 to the header, the hint bar and screen edges.
- **Dense** for keys, list rows, tabs, menu rows, text fields and buttons in a row: a 2 ring inside, nothing outside,
  no growing.
- The focused item is filled with `focusFill` (cream; dark brown on Light) and drawn above its neighbours.
- Grids and lists have at least 12 padding at top and bottom, so their first and last rows keep their glow.

## Embers

One sign for on and off in all four apps: a **lit ember** (`FireEmberDot`, lit) means on, ready, done or the current
step; an **unlit coal** means off, missing or still to come. Platforms with no emulator, switches that are off and
setup steps still to come are coals.

## Screens

- **Home and lists:** as today, in Firelight's surfaces and focus. Hearth's Continue tile is the focused one at start.
- **Game page:** artwork sharp, the game's logo (or the serif title), details, Play, Options, Favorite. No cover when
  there is artwork; the cover only stands in when there is none.
- **Game logos** sit in a fixed box, bottom-left, trimmed of their margins: 520 × 120 on the game page (as wide as the
  Play row), 420 × 56 in the pause menu. A logo narrower than about 2.5 times its height shows the serif title in the
  pause menu instead. The box keeps its height with or without a logo, so nothing below it moves.
- **Settings:** the first page is six cards in two rows. Top row: what the app does (Hearth: Library, Artwork,
  Emulators; Cauldron: Library, Playing, Hearth; Ember: Typing, Try it, Hearth; Wildfire: Search and privacy, Sites,
  Hearth). Bottom row, the same in every app: Look and sound, Controls, System. A card opens its pages; L1 and R1
  switch pages. Sounds, vibration and animations are always under Look and sound.
- **Setup:** one frame in every app: a glass panel on the left with the logo, whose flame grows with each step, and
  the steps as embers; on the right "STEP n OF m", the title, the step, then Back and Next. B goes back, focus starts
  on Next, every step says "Next", only the last button has its own words.
- **Tours:** a solid card beside the item; the item shows its normal focus glow inside a hole 12 larger than the item,
  with no extra ring. The matching button in the hint bar glows too. Start skips the tour at any time, and every card
  shows "Skip tour" in the hints.
- **Splash:** the same frame in Hearth, Cauldron and Wildfire: 5.2 seconds, the theme's background with the warm light,
  the logo 210 wide, the name 32 in the serif, "by Rob's Retro Room" 12 under it, the same fade in and out. Each app
  keeps its own logo animation inside that frame. A tap skips it; without animations it is not shown.
- **Handover:** Hearth's and Cauldron's Starting screens are laid out the same on the same background; only the logo
  changes, and Cauldron's loading line appears under it.
- **App icons:** each white logo on a dark warm tile with the warm light from below, plus a one-colour version for
  Android's themed icons.

## Android versions

Hearth, Cauldron and Wildfire need Android 12 (minSdk 31); Ember stays on Android 8 (minSdk 26) and never uses glass.
`NewApi` is fatal in lint in Hearth, Cauldron and Wildfire: a call to anything newer stops the build.

## Shared parts

Decided for all four apps. Mockups: the canvas section "The parts every app shares".

- **Dialogs:** one solid card in the middle, at most 560 wide, `scrim` behind it. Serif title, one or two lines of
  text, buttons at the bottom right: Cancel first, then the main action in the accent. B always cancels. Focus starts
  on the main action, and on Cancel when the action deletes something. Dialogs are solid everywhere.
- **Pickers:** a dialog with list rows (`Dense` focus) and a lit ember on the current choice.
- **Sliders:** Hearth's slider dialog (left and right change the value, tap or drag on touch).
- **Text:** the shared keys (below). A field shows a 2 accent caret.
- **Messages at the bottom:** one line on a solid pill, centred, 12 above the hint bar, 3 seconds, never takes focus,
  only one at a time (a new one replaces the old). A lit ember for done, a coal for failed.
- **Loading:** a 3 high accent line under the header. A whole-screen load shows the app's logo in `markDim` with
  "Loading…". No spinners.
- **Empty screens:** centred: the logo in `markDim`, a serif title, one sentence, one button that fixes it (it takes
  focus, `Grow`), optionally a second one.
- **Errors:** the same layout with a coal in place of the logo. The title says what happened, the sentence what to do;
  buttons Try again and Back. The raw error only behind a Details button. Never a stack trace on screen.
- **Search (Hearth, Cauldron, Wildfire):** the field takes the header's place. Hearth's own keys, shared by all three:
  keys on the left, results beside them (below them on a screen held upright). Without a controller on a narrow
  screen the phone's keyboard opens instead, as Hearth does today. Ember is for typing into web pages and other apps.
- **Start menus:** a panel on the right, 360 wide, between the header and the hint bar, 12 from the edges. Glass over
  the app's own screens, solid over a game or a web page. List rows with an icon. Start or B closes it.
- **Long-press:** each app keeps its own long-press and decides what is in its menu; where long-press already means
  something (Ember's accents, selecting text on a web page) it keeps that meaning. Where an app shows a menu, it uses
  the shared look: a small solid card next to the item, list rows, focus on the first row.
- **Find bar (Wildfire):** a solid bar under the header, the same field as search, "3 of 12", up and down, Close.
- **Downloads (Wildfire):** list rows with the loading line in each row; a lit ember when done; a message when one
  finishes.
- **Permissions:** first our own dialog says why (Not now, Continue), then Android asks. When the answer is no, the
  setting shows a coal and "Allow in Android settings".
- **On-screen controls (Cauldron):** the hint keys' letters and shapes (round face buttons, pill shoulders, Start and
  Select pills), outlined and see-through; a pressed button fills `focusFill`. Shown only on touch.
- **Ember's layers:** the same key grid on every layer; the layer tabs in the top row, a lit ember on the active one.
- **Update:** a dialog with the new and the current version, three short lines of what changed, Later and Update.
- **Licences:** a settings page under System, list rows, one per licence.
- **Crash:** the error layout with Restart and Copy details. Nothing is sent anywhere.

## Still to decide

Decide these in Hearth, write them here, then build them.

- **Text size:** none of the apps follows Android's font size setting on purpose yet.
- **Android's "Remove animations":** none of the apps follows it yet.
- **Clock:** Hearth and Wildfire always show 24 hours; the phone's 12/24 hour setting is ignored.
- **Button layout:** each app has its own Nintendo/Xbox setting; it should be one, set in Hearth.
- **Languages:** only Cauldron is translated (from Lemuroid); the others are English.
- **Screen shapes:** 4:3 and square handhelds, phones held upright, cutouts and rounded corners.
- **TalkBack:** labels for icons, tiles and the hint bar.
- **Focus memory:** which item has focus when a screen opens, and when you come back to it.
- **Long names:** cut with "…" or scrolled when focused.
- **Sounds:** one set of navigation sounds for all four apps.
- **Page changes:** one transition and one duration for moving between screens.
- **Missing artwork:** what a game with no cover or picture shows.
- **Kit:** shared icons, buttons, keys, dialogs, setup frame and splash values move into the Firelight kit.
