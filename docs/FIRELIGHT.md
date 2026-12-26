# Firelight

Firelight is the design of Hearth, Cauldron, Ember, Wildfire and Skewer. This file is the same in all five repositories.
Change it in Hearth first, then copy it unchanged to the other four: `tools/check-firelight.sh` fails the build of
an app whose copy differs from Hearth's, the same as for the Firelight kit. Skewer's build has no such check yet: compare
its copies by hand.

The mockups and notes are on the design canvas "Kindling UI rework", page "Firelight — all four apps":
https://claude.ai/artifact/6NdwN6kpczfkJKexAX8eSW (opens for its owner). When this file and the canvas disagree,
this file wins. Skewer came later and has a canvas of its own, "Skewer in Firelight".

## The idea

Warmth, fire and home, **invoked, not shown**. Nothing on screen pretends to be a real fire: no flames drawn as
decoration, no sparks, no smoke, no flicker. The feeling comes from warm colours, a soft warm light from below,
smoked glass, a cream glow on the focused item, lit and unlit embers for on and off, and a serif for titles.

- Nothing moves on its own in the background. Animation only answers something the player does or marks a moment:
  focus, page changes, splash, setup, tours, the handover from Hearth to Cauldron or Skewer.
- Every element stays where it is in the apps today. Firelight changes the look, not the places.
- The five apps look like one family: same header, same hint bar, same focus, same settings layout, same setup.

## The Firelight kit

26 drawing files, `FireSounds.kt` and `HearthFolder.kt` in `ui/firelight` (Ember, Wildfire and Skewer: `firelight` beside their UI code), the same in all five apps apart
from the package line. Use them; do not rebuild their parts by hand. They only draw: none of them is focusable or
decides where focus goes. Each app passes `focused` and puts its own focus handling in the modifiers, as today.

| File | What it holds |
|---|---|
| `FireSpec.kt` | Every measurement: focus (GROW 4, RING 1, GLOW 8, INNER_RING 2, REACH 12), GAP 24, EDGE 12, header and hint bar 56, corner radii, focus time. |
| `FirePalette.kt` | `FirePal`, every colour of Dark, Light and AMOLED; `firePal(mode, accent)`; `fireModeOf(name, isDark)` for Hearth's theme names. |
| `FireFocus.kt` | `Modifier.fireFocus(...)`: the one focus look of all five apps, `Grow` or `Dense`; `fireFocusFill` and `fireInk` fade the fill and the text with it; `fireLongName` scrolls a cut-off name by. |
| `FireSurfaces.kt` | `fireGlass`, `fireSolid`, `FireBackdrop` (background, artwork, warm light), `FireEmberDot`. |
| `FireHints.kt` | `FireHintRow`: hints that are measured and dropped by priority, never guessed. |
| `FireMarks.kt` | `FireMark`: the five logos in one colour, with the flame size for setup. `markAsIcon(ink)` gives the palette for a logo in place of an icon (a "Hearth" card or row), `markOnFocus()` for any other logo on the cream of focus. |
| `FireType.kt` | Text sizes, `fireTitle`/`fireText`/`fireCaps`, `LocalFireSerif`, `FireFontScale` (caps Android's font size at 1.3; only Ember and Skewer follow it for now, see "Text size"). |
| `FireIcons.kt` | `FireIcons` (one shared set: Hearth's icons plus those of the quick menus, games and the browser) and `FireIcon`. |
| `FireButtons.kt` | `FireButton` (Glass, Solid, Quiet, Accent for a dialog's main action, Primary for a page's main action, both in the accent), `FireIconButton`, `FireRow`. |
| `FireKeys.kt` | Hearth's key rows and sizes, `FireKey`. |
| `FireDialog.kt` | `FireScrim`, `FireDialogCard`. |
| `FireStates.kt` | `FireLoadingLine`, `FireDownloading` with `FireDownload` and `fireDownloadPercent` (a download that runs), `FireMessage`, `FireKeyMessage`, `FireStateScreen` (empty and error), `FireDimMark`, `FireCoal`. |
| `FireMenus.kt` | `FireMenuPanel` (Start menu) with `FireMenuScrim` behind it, `FirePopupMenu` (the small menu next to an item). |
| `FireSetup.kt` | `FireSetupFrame`, `FireOptionCard`, `fireSetupFlame`. |
| `FireSplash.kt` | `FireSplashSpec` (Hearth's timing and sizes) and `FireSplashFrame`; each app's logo animation goes inside. |
| `FireTour.kt` | `FireTourVeil` (dimmed layer with a hole 12 larger than the item) and `FireTourCard`. |
| `FireBar.kt` | `FireBottomBar` (touch buttons at the left, hints at the right; on the warm band or, with `band = false`, straight on the background; `item` draws each hint the app's own way, for example with its tour target and a tappable word, while the bar still places and drops them), `LocalFireBand`, `fireBarFade`, `fireSideFade`, `FireHints`, `FireHintItem`, `FireHintKey`. |
| `FireHeader.kt` | `FireCameraStrip` and `FireCamera` (the strip beside the camera on a screen held upright), `fireCameraSides`, `Modifier.fireClearOfCamera` and `FIRE_CAMERA_GAP` (sideways), `FireHeader`, `FireBrand` (logo and serif title), `FireStatus` (clock and battery), `FireTabs`, `FireScrollTabs` and `FireScrollTabLabel` (the scrolling tab row of Hearth and Cauldron). |
| `FireTiles.kt` | `FireTile`, `FireContinueTile`, `FireIconTile` (an icon or picture over a bar with the name) with `fireLightOutline`, `FirePictureTile` (a picture to choose, with the check mark), `FireCover`, `FireMissingCover`. |
| `FireCards.kt` | `FireCard`, `FireSettingsHome` (the first page of Settings), `FireSettingsBottomRow`. A card about another app ("Hearth") shows that app's own logo: `FireCardSpec(mark = FireApp.Hearth)`, never a line icon made to look like it. |
| `FireQuick.kt` | `FireQuickPanel`, its movement (`FireQuickSlide`, `FireQuickMotion`, `fireQuickPlace`, `fireQuickPull`, `FireQuickGrip`), `FireQuickTabs`, `FireSliderCard`, `FireToggleTile`, `FireQuickRow`, `FireSwitch`, `FireStepper`, `FireBarTrack`. |
| `FireField.kt` | `FireField` (search, address, find), `FireKeyGrid`, `FireSearchScreen`. |
| `FireGamePage.kt` | `FireGamePage`, held upright `FireGameUpright`, `FireGameWords` under the covers of Showcase held upright, `FireBanner` for the picture held sideways with `onArt`, `FireArtLabel` and `fireHalos` for the words on it, `FireLogoBox` with `FireLogoSpec`, `FireBigCover`, `FireFact`. |
| `FireStarting.kt` | `FireStarting`: the Starting screen of the handover. |
| `FireSounds.kt` | Not a drawing part: the sounds of all five apps, `FireSound`, `FireSounds.play`, the splash sounds. See "Sounds". |
| `HearthFolder.kt` | Not a drawing part: the names of the one Hearth folder and the format of `suite.json`. See "The Hearth folder". |
| `FireSettings.kt` | `FireSettingsPage` (the pages behind the cards), `FireSettingRow`, `FireSettingGroup`, `FireSettingValue`, `FireSwatches`, `FireSettingBar`, `FireAboutPanel`, `fireSettingsTabs`; `FireLicences`. |
| `FireSkewer.kt` | Parts made of Skewer's logo, used by Skewer alone: `FireSkewerProgress` (the logo as the progress of a build, one piece for each step), `FireSkewerPiece` (one piece as the sign of a step in a list), `fireSkewerRail` with `FireSkewerRailSpec` (the skewer standing beside a list), `fireSkewerMark` (the logo drawn into a canvas of one's own). |

### Each app's own kit

Beside the shared kit each app has a folder of its own parts and whole screens, not shared and not checked against
Hearth: `firelight/hearth`, `firelight/cauldron`, `firelight/ember`, `firelight/wildfire` (Skewer's stand in its `ui` folder). Each holds the app's
Fraunces (`HearthFraunces`, `HearthFireType` and so on: wrap the app's root in it), its three settings cards, its
setup steps and its own screens.

## From the canvas to the code

Each app also has `docs/FIRELIGHT-MOVE.md` (its own screens, in the order to move them) and a bridge from its own
drawing parts to the kit (`…Bridge.kt` in its Firelight folder).

Every board of the canvas page "Firelight — all four apps" has a layout that draws it. To build a screen, call its
layout with the app's data, say which item is focused, and pass the app's existing focus handling (focusRequester,
onFocusChanged, focusable, key handling) through the layout's modifier parameters (`itemModifier`, `rowModifier`,
`tabModifier`, `cardModifier`, `keyModifier`, `modifierOf`). Keep where focus goes exactly as it is. Put the layout
on a `FireBackdrop` with the app's blurred artwork. Every app's build draws all its layouts with the canvas's sample
data (`FirelightShotsTest`): compare a changed layout with its board before it ships.

| Board | Layout |
|---|---|
| Hearth — Home (Dark, Light, AMOLED) | `FireHearthHome` (hearth) |
| Hearth — Games | `FireHearthGames` (hearth) |
| Hearth — Quick menu | `FireHearthQuick` (hearth) with `FireSliderCard`, `FireToggleTile`, `FireQuickRow` |
| Cauldron — Library | `FireCauldronLibrary` (cauldron) |
| Cauldron — Pause menu (wide and tall logo) | `FireCauldronPause` (cauldron) |
| Cauldron — Game page (wide, tall, without the cover) | `FireGamePage` with `FireLogoBox`, `FireBigCover` (or `cover = null`) |
| Ember — Letters, Edit tools | `FireEmberKeyboard` with `EmberLetters`, `EmberEditTools` (ember) |
| Wildfire — Browsing | `FireWildfireHeader`, `FireWildfireSheet`, `FireBottomBar` (wildfire) |
| Wildfire — Tabs | `FireWildfireTabs` (wildfire) |
| Wildfire — Quick menu | `FireWildfireQuick` (wildfire) with `FireQuickRow`, `FireStepper` |
| Setup | `FireSetupFrame` with `FireOptionCard` and the app's `…SetupSteps` |
| Splash | `FireSplashFrame` with the app's logo animation (`HearthSplashLogo`) |
| Tour | `FireTourVeil` and `FireTourCard` |
| Handover (Hearth, Cauldron, Skewer) | `FireStarting` (Cauldron passes `progress` and `mark`; Skewer opens on Hearth's picture and goes on from there) |
| Settings (every app) | `FireSettingsHome` with the app's `…SettingsCards` |
| App icons | not code: each app's launcher icon (to be drawn) |
| Dialog, Picker, Permission, Update | `FireScrim` and `FireDialogCard` (pickers: `FireRow` with `ember`) |
| Search | `FireSearchScreen` with `FireKeyGrid` |
| Start menu | `FireMenuPanel` with `FireRow`, over `FireMenuScrim` |
| Loading line and a message | `FireLoadingLine`, `FireMessage` |
| Empty and error screens | `FireStateScreen` with `FireDimMark` or `FireCoal` |
| Long-press menu | `FirePopupMenu` with `FireRow` |
| Find bar | `FireWildfireFindBar` (wildfire) |
| On-screen controls | `FireTouchControl` (cauldron) |
| Settings pages (Look and sound, Controls, System, and each app's own) | `FireSettingsPage` with `FireSettingGroup` and `FireSettingRow` (values: `FireSettingValue`, `FireSwitch`, `FireSwatches`, `FireSettingBar`), `FireAboutPanel` |
| Licences | `FireLicences` |
| Ember — numbers and symbols, more symbols, accents | `FireEmberKeyboard` with `EmberNumbers`, `EmberSymbols`; `FireEmberAccents` with `EmberAccentsOf` (ember) |
| Hearth — Showcase view | `FireHearthShowcase` (hearth) |
| Wildfire — Downloads | `FireWildfireDownloads` (wildfire) |
| Crash screen | `FireStateScreen` with `FireCoal`: a first button named by what it does, and Copy details; nothing is sent by itself |
| Splash — Cauldron, Wildfire | `FireSplashFrame` with the app's own logo animation |
| Hearth home — 4:3 handheld, phone upright | `FireHearthHome` with `columns` 4 (3 below 700 units wide) or 2, `side` 16, `tileHeight` 130 or 120; `FireHeader` and `FireBottomBar` take `side` too |
| Hearth — Apps | `FireHearthApps` (hearth): tiles seven to a row, an icon over the name |
| Hearth — Running apps | `FireHearthSwitcher` with `HearthRunning` (hearth) |
| Hearth — quick menu tabs (Quick, Game, Apps, Activity, Notifications, Shortcuts) | `FireHearthQuick` with `HearthQamGame`, `HearthQamApps`, `HearthQamActivity`, `HearthQamNotifications`, `HearthQamShortcuts` (hearth); parts `FireGameCard`, `FireInfoCard`, `FireMediaCard`, `FireNoticeRow`, `FireShortcutTile`, `FireQuickRow` (`sub`, `leading`, `trailing`) |
| Cauldron — in-game Controls, Core options | `FireCauldronMenuPage` (cauldron) with `FireSettingGroup`, `FireSettingRow`; solid over the still game, `FireAboutPanel(solid = true)` |
| Wildfire — New tab | `FireWildfireStart` with `WildfireSite` (wildfire) |
| Wildfire — Bookmarks, History | `FireWildfireList` with `WildfireGroup` (wildfire) |
| Wildfire — address suggestions | `FireWildfireSuggestions` with `WildfireSuggestion`, under `FireWildfireHeader(editing = true)` (wildfire) |
| Wildfire — Private tab | `FireWildfireHeader(isPrivate = true)` and the line "Private: nothing is kept when you close it" at the left of the bar |
| Setup, Tour, Splash of Cauldron, Ember, Wildfire | the same parts as Hearth's (`FireSetupFrame`, `FireTourVeil`/`FireTourCard`, `FireSplashFrame`) with each app's own steps, texts and logo |
| Light and AMOLED of every board | the same layout with `firePal(FireMode.Light)` or `firePal(FireMode.Amoled)`; nothing else changes |

**Active tab.** The active tab is cream only while focus is on the tabs (`FireTabs(focused = true)`). When focus is
on the content below, it is a quiet grey pill (`focused = false`). The same goes for Wildfire's Normal/Private, and for
a list whose chosen row shows its content beside it: with the focus elsewhere that row is the quiet pill
(`FireSettingRow(shown = true)`; `FireLicences` does it itself while its back button has the focus). Two things
never look focused at once.

**More tabs than fit.** A tab bar in the header has a widest size held sideways (Hearth: 384, five entries) and never
pushes the other buttons away. The rest scrolls inside it: by finger, with L1/R1 and with the D-pad. The names fade out
over 34 at each end that continues (`fireSideFade`), and not at an end that is the last one. The open tab and the one with the focus always
stand clear of the fade.

**The system tabs of Hearth and Cauldron** are one part of the kit, `FireScrollTabs`, taken from Hearth's platform
tabs: Favorites, Recent, a thin line, then each system, in a glass pill at most 384 wide held sideways
(`FireScrollTabsSpec`). There is no "All" tab: systems have covers of different shapes. A system tab shows its count
(SNES 14) in the quieter colour; Favorites and Recent show none. The quiet L1 and R1 badges at its ends can be tapped
and never take the controller's focus. The row only draws and scrolls; which tab has the focus, where the D-pad goes,
taps, sounds and holding a tab stay each app's own: the app draws each tab through `item`, its own focus box around
`FireScrollTabLabel`. Holding a system tab opens that system's own settings page in both apps, as "System settings"
(Cauldron) and "Platform settings" (Hearth) in the Start menu do. Keeping the tab with the focus clear of the fade is
the app's too (Hearth does it with `LocalBringIntoViewSpec`, which Cauldron's Compose version doesn't have yet).

## Picture comparison

Every build of `firelight-kit` compares each picture of `FirelightShotsTest` with its saved reference in
`docs/firelight-pictures/` (step "Compare the Firelight pictures"). It lists every picture that changed, is new or is
gone, in the log (`FIRECHANGE` lines) and in the run's summary. For each changed picture it prints a `FIREDIFF` line:
the new picture dimmed, with the pixels that moved in red.

- After changing a screen, only that screen's pictures should change. Any other changed picture means a shared part
  (a bridge, the app's own `FocusBox`, a kit file) moved something else along: find out why before going on.
- When a change is meant and its picture matches its board, make it the new reference in the same commit:
  `python3 tools/firelight-pictures.py decode <log> <folder> <app>` gets the pictures out of a build log (the app's
  name goes back where GitHub hides it as `***`), then `python3 tools/firelight-pictures.py update <folder>
  docs/firelight-pictures`. Copy only the pictures that were meant to change.
- New pictures (a screen drawn for the first time) are added the same way.

## Moving a real screen

- **A picture for every moved screen.** When a real screen moves to Firelight, add it to `FirelightShotsTest` in the
  same commit, drawn by the app's own code with sample data (as Ember's keyboard is: `realKeyboard`). Name it
  `real_<screen>`. Then the picture comparison guards the real screen too, not only the kit's layout. A screen that
  cannot be drawn without the device (the live game, a web page, a system service) gets its parts drawn instead.
- **Parts without their own board** (a dialog, a list or an editor the canvas does not show): build them only from
  the kit's parts and `FirePal`, following the closest board, as the app's `FIRELIGHT-MOVE.md` names it ("Dialog,
  Picker", "Settings pages", "Long-press menu"). No new colours, sizes, surfaces or kinds of focus.
- **When nothing fits:** if a part needs a new part of the kit, a layout the canvas does not show, or anything that
  is not on the canvas or in this file, stop and ask first. Do not invent it.
- **Pictures of every dialog and menu too,** not only of screens: open each one in `FirelightShotsTest` with the
  app's own code. Hearth's Start menu crash (see "Lessons from Hearth") was found only this way.
- **Steady pictures:** give the test a fixed time and battery, wait for pictures and focus before taking one, and
  check that no pixel is see-through. Otherwise pictures change by themselves, a menu opens in the wrong place, or a
  fault like a fade that erases the background is missed.

## Lessons from Hearth

Hearth moved first. What it found that holds for every app:

- **Replace the drawing, keep the focus code.** The app's own `FocusBox` keeps focus, clicks and long press; give it
  a "plain" form that draws nothing itself and tells the kit part inside whether it is focused (Hearth: `FocusBox(plain
  = true)` in UiKit.kt and `LocalItemFocused` in HearthBridge.kt). Otherwise two focus looks are drawn on top of each
  other, or focus behaviour changes.
- **Dark text on the focused item, automatically.** The focused item is cream, so everything in it switches to the
  dark text colours (`onItem`, `onItemSub`); the app's own parts hand this down (Hearth: `Pal.onFocus()` in UiKit.kt).
  A row that reads the app's normal palette is unreadable when focused.
- **Dialog width:** `widthIn(max = …)` before `fillMaxWidth(…)`, never after: after it the width is already fixed and
  the maximum does nothing, so dialogs become almost as wide as the screen.
- **Fades in their own layer:** a list fades out with `saveLayer` (as `fireBarFade` does), not with `graphicsLayer`
  Offscreen and a blend mode, which also erased the background and showed a thin dark line.
- **Every B hint works by touch,** also on a first screen with no back arrow: the hint's tap must not depend on the
  value behind the back arrow. A B that moves focus (to the tabs, in a menu) only does so when something has focus;
  by touch nothing has, so B closes instead.
- **Boards are not real size.** They are drawn at 1280 × 720; a handheld gives the apps about 830 × 467 units, so
  everything is larger there. Fit sizes to the app's own screen instead of copying the boards (Hearth's setup titles
  are 28, not 32).
- **Fewer columns when narrow:** three tiles in a row below 700 units, so names don't break in the middle of a word.
- **Nothing covers the content or the hints:** a status pill ("Finding artwork…") sits in the header; a menu next to
  an item stops above the hint bar.
- **Room to scroll:** a focused item is scrolled into view with about 12 units of air, so its glow isn't cut off.
- **Background work started while a class is being built waits until it is complete** (a rare crash at launch in
  Hearth's view model).
- **Say the state, not the action** ("Connected", "On", "Off"); **don't offer what is already done** (no "Create
  folder" once it exists); **no game logo right above its own cover** (show the name as text; the logo stays on the
  game page and the pause menu).
- **Taps on touch:** held sideways, one tap on a game selects and opens it. In Showcase held upright a tap on a cover at
  the side only brings it to the middle; a tap on the cover resting in the middle starts its game, as A does there, and
  holding it opens the game's menu. In Cauldron's Showcase the same. Cauldron's library stays as it is (Paul's decision): there the first tap selects a game and the second
  starts it, so a wrong tap never starts a game.
- **After a dialog** the focus goes straight back to the item that opened it, without stopping on the first item. The
  dialog has to let go of the focus before it is given back (Hearth: `dialogLetsGo`). The same goes for a screen that
  opens from a button and returns to it. Wildfire's dialogs are built like Hearth's were; Cauldron's do not give the
  focus back.
- **Every row of a list is a focus stop,** also one that can't be changed (greyed, "Set in Hearth"; A does nothing,
  and "A Select" leaves the hint bar: `FireSettingRow(locked = true)`). The first stop scrolls the list to its very top, the last one to its very bottom,
  so a heading, preview or note beyond them is seen too (`FireScrollEnds`).
- **Swapping a page** (Settings with L1/R1, a card that opens a page): when the row with the focus goes away with its page,
  Android puts the focus on the first thing of the screen, the back arrow, until the new page asks for it. Before the
  swap, move the focus to an unseen place of its own, and for a moment let nothing in the header take it (Hearth:
  `parkFocus`, `LocalHeaderShut`); then it goes straight to the new page's first row.
- **A card that changes** (tours, dialogs with steps): its buttons stay and only change their words and what they do. With
  another button for every step, the one with the focus goes away, and for a moment the item the tour marks takes the
  focus: it flashes.
- **Lists of finished or past things** (notifications, downloads, launches): every entry has an X beside it, X on the
  controller removes the selected entry, and one "Clear all" sits at the bottom. What is still running is not removed; it
  has "Stop".
- **Backgrounds that follow the selection** wait 0.3 seconds, so moving on quickly does not flicker, then fade. The same
  picture again does not fade, and without animations it changes at once.
- **A row that slides to a game passes the ones between:** they must not count as selected. In Showcase held upright this
  stopped the row halfway, on the wrong game (Hearth's `ShowcasePortrait`, `jumping`; Cauldron has the same code).

## Screen layout

Every screen, in every app:

1. **Header**, 56 high: the logo (or tabs, or a back button) on the left; search, clock and battery on the right.
   An app with a quick menu has its round button there too (`FireIcons.quickMenu`): held sideways between search and the
   clock, held upright at the right end of the header, with the turned symbol (`quickMenuUpright`), because the menu comes
   from below there. No swipe from the screen's edge opens it: that swipe is Android's back. The button is on every
   screen where Select opens the menu.
2. **Content** in the middle, 28 from the sides (16 on compact screens, as Hearth's `sidePad()`), at least `FireSpec.EDGE` (12) below the header and above the bar.
3. **Hint bar**, 56 high: touch buttons on the left (Apps, view, Search settings), the controller hints on the right
   in a `FireHintRow`. Every hint is also a touch target, the key and the word beside it, but **the controller never
   stops on a hint**: it has the button itself. The same goes for the L1/R1 keys beside tabs.
   **A hint is only there while its button does something.** While a button is greyed or a row is locked, its hint leaves
   the bar: no "A Select" on a locked row, no "Undo" while there is nothing to undo. It is back as soon as the button
   works again. The same goes for an empty list, an empty search field (no Delete, Space or Clear), and a line or card that
   is only read. The word says what the button does there ("Pick up", then "Drop"). When two buttons do the same, one hint
   is enough; the other button keeps working.
   Hint keys are 40 (`FireSpec.HINT_KEY`, letter 14), a comfortable finger target; 28 (`HINT_KEY_COMPACT`, letter 12)
   only inside Ember's keyboard and for the L1/R1 keys beside tabs.
   **With or without the band.** Hearth's bar has no band, line or glow on any screen, and neither has Cauldron's in
   the library, the game page, the settings and the setup. Cauldron keeps the band over a running game (pause menu,
   its pages), Wildfire keeps it over web pages, and Ember stays as it is. An app without the band provides
   `LocalFireBand` = false once at its root (`ProvideFire`); a screen that needs the band there passes `band = true`.
   A list that scrolls down to a bar without a band ends in `Modifier.fireBarFade()`, not in a hard cut. The boards
   show it the same way: without the band on these screens, with it over a game and on Wildfire and Ember.

## Colours, type and logos

- Colours come only from `FirePal`. No colour is written into a screen, so Light can turn focus around.
- **The accent colours the whole look.** `firePal(mode, accent)` turns every warm colour to the accent's hue: the
  background, glass, solid panels, edges, the cream of text and focus, the small capitals, the warm light from below,
  the bar's edge, the glow, the embers and the main action. The default orange gives Firelight exactly as the canvas
  draws it; the canvas's "Accent" boards show blue, green and violet. A grey accent makes the look grey.
- The apps' default accent stays Amber, as it is: a little more golden than the canvas, which is drawn in Firelight's
  own orange. That is meant; don't change the apps' default or their list of accents to match the canvas.
- The hint keys follow it too: the same light keys with dark letters, in the accent's tint, so they read as well as
  before (Cauldron's on-screen controls with them).
- **Red** (`FirePal.danger`) is only for switching the device off: the whole row or button red with white text, in every
  theme and accent; focused it stays red, with the ring in the colour of focus. Everything else, also deleting, keeps the
  normal colours.
- What keeps its own colour: the logos (except one in place of an icon, see below), cover art and pictures, and colours with a meaning of their own (Wildfire's
  Private, a favourite's gold star).
- A part never writes a warm colour of its own: it takes it from `FirePal`, or, where it needs one the palette does
  not have, passes it through `pal.tint(…)` so it follows the accent.
- Titles use Fraunces (bundle it in every app and list it under Licences, OFL); all other text the sans.
  Serif titles get a minimum height, never a fixed one.
- Logos are `FireMark`, white on Dark and AMOLED, dark brown on Light. Where an app names another app (a "Hearth" card, a "Connect Hearth" row, a "Use Hearth's folders" button), it shows that app's real logo with `FireMark`, in the colour the icons beside it have there, at rest and with the focus (`pal.markAsIcon(ink)`; Paul's decision); never a home-made icon that imitates it. A logo that doesn't stand in for an icon (headers, setup, splash, Starting) keeps its own colours, on focus with `pal.markOnFocus()`. All five share the family's
  flame, in `mark`, its heart a real hole (`fireFlame`). Ember's is the bed of coals: three coals and the flame on them in `mark`, two sparks in
  `markDim`. Wildfire's is the treeline: two pines and the flame between them in `mark`, three sparks in `markDim`. Cauldron's pot (rim, body and legs) and the small fire under it (60 % of Hearth's flame) are `mark`, with a
  thin gap between them; the bubbles above it are `markDim`. Skewer's is three pieces (a square, a ball, a
  square) in `mark` on a skewer in `markDim`, tilted over the family's flame. Each app's own animated logo (splash, setup,
  handover) keeps its code and timing but takes `FirePal.mark` and `markDim`, and `fireFlame` for the flame.
- **Every gap in a logo is a real hole, never painted:** the heart of the flame, the gap between the flame and the coals,
  the pines or the pot. So glass, artwork and cards show through, whatever their colour. This holds for the apps' own
  animated logos and for the app icons too.

## Surfaces

- **Glass** (`fireGlass`): tiles, panels and bars over content the app draws itself.
- **Solid** (`fireSolid`): over the game, over a web page, inside the keyboard, and for tour cards. Never glass there.
- **Background** (`FireBackdrop`): always the whole screen. Artwork is blurred the way Hearth does it, with Coil's
  `BlurTransformation` and the Background blur setting (0 to 30, the same slider in every app), never with
  `Modifier.blur`. A game's own page shows its picture sharp. Cauldron's pause menu blurs a still of the game taken
  when it pauses, never the live game.
- **A background that follows the focus** (Showcase): it changes 0.3 s after the focus rests and fades in 0.3 s from the old picture
  straight to the new one, never through the plain room. Without animations it changes at once.
- **Dimmed layers** behind dialogs, menus and tours use `FirePal.scrim`: dark on Dark and AMOLED, light on Light.

## Focus

The same everywhere, through `Modifier.fireFocus`:

- **Grow** for tiles, cards and covers: grows up to 4 per side (one even scale, only with animations on), a 1 ring and
  an 8 glow outside. These items need 24 between each other and 12 to the header, the hint bar and screen edges.
- **Dense** for keys, list rows, tabs, menu rows, text fields and buttons in a row: a 2 ring inside, nothing outside,
  no growing.
- The focused item is filled with `focusFill` (cream; dark brown on Light) and drawn above its neighbours.
- **Only the item with the focus is cream** (dark brown on Light), so it is seen at once (Paul's decision). A main button (Play,
  Resume, Next, Update, Continue; Play and Pause on a music card) is in the accent without the focus, with `onAccent` for its
  text, and turns cream with the dark text and the accent ring when it gets it, on pages and in dialogs alike. The one
  exception is the red button that switches the device off: it stays red and gets a cream ring. The light
  keys of the hint bar (A, B) are signs, not items that take the focus, and stay as they are.
- **Losing focus is soft:** fill, text and outline of the item that lost focus fade together (`FOCUS_OUT_MS`, 180); its
  outline is at a third of its strength at once (`FOCUS_OUT_RING`), so no bare outline is left behind. The new item is
  focused as fast as before. Fill with `fireFocusFill`, colour text and icons with `fireInk`, never with a plain
  `if (focused)`. Without animations everything changes at once.
- Grids and lists have at least 12 padding at top and bottom, so their first and last rows keep their glow.

## Embers

One sign for on and off in all five apps: a **lit ember** (`FireEmberDot`, lit) means on, ready, done or the current
step; an **unlit coal** means off, missing or still to come. Platforms with no emulator, switches that are off and
setup steps still to come are coals.

**Something the player entered** (an API key, an account): once it is set and in use, a lit ember stands right before the
word "Set" at the right end of its row (`FireSettingValue` with `ember = true`), the same for a key typed in and one from a
backup. Without one the row says "Not set", with no ember, not even a coal: a key is optional, nothing is missing. A key the
source rejects loses its ember and says "Not accepted", with what to do in the line below. The same in the setup and in the
settings.

## Screens

- **Home and lists:** as today, in Firelight's surfaces and focus. Hearth's Continue tile is the focused one at start.
- **Game page:** artwork sharp, the game's logo (or the serif title), details, Play, Options, Favorite. No cover when
  there is artwork; the cover only stands in when there is none. The picture keeps its own colours and is a
  banner (`FireBanner`): over the whole width from the very top, 78 % of the screen's height, so SteamGridDB's very wide
  backgrounds show about three quarters of themselves instead of half. Behind it is the plain warm room (`FireBackdrop`
  without artwork; black on AMOLED). The banner gets more and more transparent on its way down, without a visible start
  or end. Its own colours shine on behind the words (`glow`, a tiny blurred bitmap from `fireGlow`, 42 % strong) and pass
  into the room towards the bottom. `fireGlow` keeps very light pictures from getting too light in the dark looks and
  very dark ones from getting too dark on Light, so the words stay readable. No veil lies on the picture, and nothing is
  toned down at the top. A picture that is not that wide (16:9) loses more at the bottom than at the top
  (`FireBannerSpec.ALIGN`).
  Everything on the picture uses the palette `pal.onArt()` (denser glass, a darker
  second text colour on Light). The platform's name and the clock with the battery each sit on a `FireArtLabel` beside
  the round buttons. The name has a soft halo in the background's colour (`fireHalos`, drawn twice), a logo the same in
  its own shape (Hearth: `HaloTransformation`). The words stand low: the line when it was last played is beside the hints
  and ends before them. Both fades follow the name (`nameTop`): a name of two lines, a high
  logo or a narrow screen (4:3) takes it up, a low name never pulls it down.
- **Game page held upright** (`FireGameUpright`): the wide artwork would only show a narrow strip there, blown up until it
  is all pixels, so it is the soft background of Showcase and the start page (`FireBackdrop`, with the
  Background blur setting). In front the cover, 62.5 % of the screen's width and the same size for every game, with or
  without details. Below it the name (30, up to two lines), the line when it was last played, the facts two by two and up
  to three lines of the summary. All of it is one group in the middle between the header and the buttons. Covers carry
  their logo already, so the logo only appears when there is no cover, and without a logo the name. Only on a screen too
  short for the cover and all of the text the cover gets smaller, for every game alike. The cover's size follows its shape
  (`FireGameUpright`'s `aspect`): a square or wide cover is as wide as a tall one, not narrower. Near the thumb Play as wide as it
  gets, the star and the menu, at the same height as in Showcase, so they stay in place when the page opens.
- **Showcase held upright is the game's page too** (Hearth: `ShowcasePortrait`): below the covers stands all there is about
  the one in the middle (`FireGameWords`): the dots with its number, the name, the line when it was last played, release
  date, genre and developer in one line, and up to three lines of the summary. The cover in the middle is 70 % of the
  screen's width, with the corners of the tiles. Swiping from game to game moves neither the cover nor the name, whatever
  a game has: the words always have the same room. So there is no page to open: A, or a tap on the cover in the middle,
  starts the game. Play, the star and the menu are at the bottom, near the thumb. The game page held upright stays for
  the ways in from another screen (the search, Continue). Held sideways Showcase and the game page stay two screens.
- **Card view held upright:** the cover takes the room there is and keeps its size from game to game; Play, the star and
  the menu are at the bottom, near the thumb (Hearth: `GameCards`).
- **Game logos** sit in a fixed box, bottom-left (held upright, without a cover, in the middle, at most 420 × 130), trimmed of their margins: 520 × 120 on the game page (as wide as the
  Play row), 420 × 56 in the pause menu. A logo narrower than about 2.5 times its height shows the serif title in the
  pause menu instead. The box keeps its height with or without a logo, so nothing below it moves.
- **Settings:** the first page is cards, one card per page, as many as the app needs (Hearth has eight). The canvas
  shows six as a start: what the app does (Hearth: Library, Artwork, Emulators; Cauldron: Library, Playing, Hearth;
  Ember: Typing, Try it, Hearth; Wildfire: Privacy, Sites, Hearth), then the same three in every app: Look
  and sound, Controls, System. Every app gets one card per page (Paul's decision); which pages, and so which cards, ask him before settling them. A card opens
  its page; L1 and R1 switch pages; B goes from a page back to the cards. The header is Hearth's: a round back button
  (a focus stop, as Hearth's header buttons: the app makes it one through `backModifier`), "Settings" on the cards and the page's name with "Settings" beside it on a page (`FireScreenTitle`), and
  the clock and battery at the right, except in Ember, which keeps Android's status bar. A page's hints say A Select; the cards say A Open. The
  tabs are all of the app's own pages, a line, then the shared three (`fireSettingsTabs`). The cards stand in Hearth's
  grid that scrolls, every card in it, the app's own first: three in a row from 800 wide, else two, each 138 high
  (`FireSettingsHome`), 28 from the sides, 16 on compact screens. A card narrower than 220 (two side by side on a phone held
  upright) has 16 inside instead of 22 and its title at 18 instead of 24, so the whole name fits; one that still doesn't
  takes a second line. `FireCard` does this itself: no shorter names or smaller letters in the apps. The shared three keep their titles everywhere; an app whose pages hold other things gives them
  its own lines (`FireSettingsHome(shared = …)`, the same list to `fireSettingsTabs`). The licences page has the same
  header as the settings pages (`FireLicences`, with the same `backFocused` and `backModifier`). A card's line
  should fit on one line held sideways; the shared three have short ones that fit every app. The app keeps its own focus and scrolling in the kit's settings parts: the back button's
  focus (`backFocused`, `backModifier`), the list's scroll position (`listState`, for `FireScrollEnds`), taps on the L1
  and R1 badges (`onL1`, `onR1`); a list in a panel fades at an end where more of it lies (`fireListFade`). Tabs that don't
  fit scroll, keep the shown one in view and fade at an end where more lie, as Hearth's platform tabs (`FireTabs(scrolls = true)`,
  which `FireSettingsPage` does itself). Where the "About this setting" panel is
  shown, a row's second text is one line, and values stay short ("A confirms"), so rows aren't squeezed. A row is 52 high, 54 with a line under its title, in every app (Hearth's rows; `FireSettingRow` does it). Sounds,
  vibration and animations are always under Look and sound.
- **An app the kit doesn't know yet** passes its own logo where the kit would draw one (Skewer did until kit 28, which has
  its logo as `FireApp.Skewer`; the slots stay until it has moved, and for its moving logo on the Starting screen): `FireStarting(mark)`, `FireSetupFrame(mark)`, which gets the flame size of the step, and
  `FireCardSpec(logo)`.
- **Setup:** one frame in every app: a glass panel on the left with the logo, whose flame grows with each step (Ember's
  two sparks fly off one after the other, Wildfire's three at the end; the coals and pines stand from the first step), and
  the steps as embers, at Hearth's sizes (panel 236, logo 124, title 28, text 16, the words in the middle); on the right
  "STEP n OF m", the title, a sentence, the step (choices as option cards, two per
  row), then Back and Next under it. B goes back, every step says "Next", only the last button has its own words. On a
  narrow screen (a phone held upright, 4:3: `compact`) there is no panel, as in Hearth: the logo stands small (64) above
  the title of the first step only. A step
  that can be skipped says "Skip" until all its tasks are done, then "Next" (`fireSetupNext`).
- **Tasks inside a setup step** (keys, firmware, a folder: `FireOptionCard` with `task`) are coals until they are done,
  then lit embers. The next one to do has brighter text than the others, never a ring: only the focus has a ring.
  An alternative beside the tasks ("Use root instead") is as dim, with no ember (`FireOptionCard(quiet = true)`). The
  hints are Hearth's: A Select, and B Back from the second step on. Only Ember's first step differs: it asks which button
  confirms, unless Hearth's button layout already says so. Its hint is "A/B Press the one you use to confirm", the press
  goes on to the next step, and Next is there for a finger only. A step whose content may not fit scrolls that
  content, not the words above it, as in Hearth (a `Column(Modifier.weight(1f, fill = false).verticalScroll(…))` in it).
- **What the setup does with a choice** (every app that has the step):
  - *A question that is answered shows its answer.* After choosing between two Hearth folders the card says "Hearth folder
    chosen", "On internal storage. Press to change", and the focus goes on to Next. After "Not now" it keeps asking. The
    other folder is still there, so finding two is no reason to ask again.
  - *Restoring a backup never ends the setup.* The setup goes on with its next step. The folder of the games chosen in the
    setup stays, and what the backup knows about the games moves over to it; the backup's folder counts only when none was
    chosen.
  - *Artwork is fetched at the end,* with the last button, not on the way and not when a key is entered: then the keys are
    in and the backup is restored. The Artwork step says so under the key: "Missing artwork is fetched after the setup",
    with "From your backup" before it when the key came with one. "Pick covers automatically" off means nothing is fetched.
  - *A picture whose file is gone is missing.* A backup knows where the pictures were, not the pictures. That goes for
    covers, backgrounds, logos and wide capsules. Pictures that are there stay. Restoring later, in the settings, starts
    the same search.
- **Tours:** a solid card beside the item, with a hole 12 larger than the item. The real focus sits on the card's
  button, so the veil draws the focus glow and a thin ring (1.5) round the item, only outside its edge, as Hearth's tour
  does (`FireTourVeil`; several items at once with its list form). The hole always takes the **whole** element the step names (the outermost focusable item, with its
  grow): never a part inside it, such as one key of the edit tools or the left half of the Continue card. With a strip of
  buttons it goes around the buttons, not the empty strip, with the same air on every side and clear of the screen edge.
  Next to a web page (Wildfire) the hole ends at the page's edge, and a lit page gets no 12 at all: a white page would shine
  through as a bright sliver or light up the hints. The matching button in the hint bar glows too. Start skips the tour at any time, and every card
  shows "Skip tour" in the hints. The card is 400 wide. A tour page that explains with a large picture instead of a
  hole (Ember's handheld) has, on a short screen like the G2's, a card in one row across the top instead: the title,
  Skip tour and Next, so the picture and its labels keep their full size.
- **Splash:** the same frame in Hearth, Cauldron and Wildfire: 5.2 seconds, the theme's background with the warm light,
  the logo 210 wide, the name 32 in the serif, "by Rob's Retro Room" 12 under it, the same fade in and out. Each app
  keeps its own logo animation inside that frame. A tap skips it; without animations it is not shown.
- **Android's start screen** (the window Android shows while an app loads): Firelight's background, never grey. It shows the app's logo,
  or no logo where the app's own splash follows on every start (Cauldron, Skewer). It follows the theme chosen in the app
  (`setSplashScreenTheme`): dark brown, black on AMOLED, light with a dark logo on Light.
- **Handover:** Hearth's and Cauldron's Starting screens are laid out the same on the same background; only the logo
  changes, and Cauldron's loading line appears under it: `loading = true`, a line with a light moving along it and no
  fill level, because cores and games don't report how far they are (never a made-up fill); a plain line without animations. Cauldron passes its moving logo to `FireStarting` as `mark`, in
  both places it shows the screen (while it finds the game, and while the game loads). Hearth sends along what it needs, so
  Cauldron doesn't have to ask or guess: `title` (the game's name as Hearth shows it), `hearthMode` (`light`, `dark` or
  `amoled`) and `hearthAccentBase` (`#AARRGGBB`), from which `firePal(mode, accent)` gives the very same colours, and
  `hearthVolume`. An older Hearth sends only the five colours `hearthBg` … `hearthDark`. Hearth's Starting screen stays until the other app covers
  it, however long that takes, or until Hearth is in front again, so the screen behind it does not flash in between. Only
  when nothing opens within 2.5 seconds does it go by itself.
- **Handover to Skewer:** Skewer also opens on Hearth's exact Starting picture (`FireStarting`, `FireApp.Hearth`), at
  Hearth's text size (font scale 1.0) and in Hearth's colours until the game shows, also with Match Hearth off. Hearth sends
  the same `title`, `hearthMode`, `hearthAccentBase` and `hearthVolume`. Unlike with Cauldron, the words move: the arch
  fades, the flame grows into Skewer's fire, and "Starting" and the title slide down with it. The game's cover drops in, the
  skewer comes through from both sides and tilts. It ends on Skewer's own start screen after about 1.9 s. The game never
  waits for the animation; without animations the end picture shows at once. No launch window or slide shows between the
  apps. Skewer's answer is one short sound as the skewer lands (1.45 s): a small wooden knock, then a soft sizzle, at
  `hearthVolume`. It is one of Skewer's own sounds, not in `FireSounds.kt`, because no other app plays it.
- **Tiles with an icon or a picture** (`FireIconTile`: apps, running apps, sites): the picture on top on its own
  background, a quiet bar with the name below. Focused, only the bar flips. A one-colour icon beside the name flips with
  the text (`fireLightOutline` tells it); coloured icons stay as they are.
- **The quick menu's symbol** (`FireIcons.quickMenu`, a screen with the panel open) always means the quick menu, and
  nothing else uses it. The sliders are for settings.
- **The quick menu moves** (`FireQuickSlide`, `FireQuickMotion`, `fireQuickPlace`): it slides in from the right, or from below
  held upright, in about a quarter of a second, and out the same way; the dark behind it fades along. A finger can pull it
  shut by its outer edge (`FireQuickGrip`: a faint handle 3 by 36, the text colour at 20 %, 45 % while held) and, held
  upright, by the row of tabs (`fireQuickPull`). Let go past a third of the way, or with a quick flick, it closes, else it
  slides back. Never by the inside: sliders go sideways and lists up and down there. **The focus goes in only when the
  menu is fully open and back only when it is fully closed.** On the way buttons do nothing, but Select or B turns it
  around. An entry that leads to another screen closes it at once. Hearth and Wildfire work the same.
  The handle stands 11 from the edge (12 held upright), and the content has the same room on both sides held sideways: 18 from the handle to
  the cards and 18 from the cards to a bar of round tabs beside them (`FireQuickSpec.ROOM`, `CONTENT_START`). Held
  upright the round tabs start 31 below the panel's top edge (`TABS_TOP`).
- **Skewer's own parts.** A build is shown with Skewer's logo: `FireSkewerProgress` large, and `FireSkewerPiece` as the sign
  of each step in the list beside it. A step still to come is an outline in the coal's colour, the running one fills from
  below in the ember, a finished one has the logo's colour. The flame moves only while a build runs, with animations on. In
  "Go back to a save" the skewer stands beside the list (`fireSkewerRail`), one piece for each save, the chosen one in the
  ember; the button to go back stands inside the chosen row. The Building card shows Skewer's logo in place of a line icon.
  These are Skewer's alone (Paul's decision): no other app uses them.
- **App icons:** each white logo on a dark warm tile with the warm light from below, plus a one-colour version for
  Android's themed icons.

## The Firelight alpha

While the screens move to Firelight, the work is built as separate apps that install beside the normal ones:
"Hearth Firelight alpha", "Cauldron Firelight alpha", "Ember Firelight alpha" and "Wildfire Firelight alpha", version
0.2.9.9, packages ending in `.firelight`. They are built with `-Pfirelight=true` (`BuildConfig.FIRELIGHT`), only from the
`firelight-kit` branch, and never released: the APKs are on the run's page of each build.

- The alphas talk to each other: Hearth's alpha starts Cauldron's alpha (else the normal Cauldron), and the other
  alphas match the Hearth alpha's theme.
- They never offer the normal releases as updates.
- They keep their own settings and data; they share only what lives in folders on the device, such as the games.

## Android versions

Hearth, Cauldron, Wildfire and Skewer need Android 12 (minSdk 31); Ember stays on Android 8 (minSdk 26) and never uses glass.
`NewApi` is fatal in lint in Hearth, Cauldron and Wildfire: a call to anything newer stops the build.

## The same everywhere

Eight rules for every screen. Each app checks its own screens against them.

1. **Overlays stop above the hint bar.** Menus, sheets, side panels and dialogs never run under it; when they are
   higher than the room, they scroll inside.
2. **One look per element.** The favourite star, a text field, a progress line, a dialog's buttons: each looks the
   same on every screen of an app and in every app (Hearth's look). No second version for one screen.
3. **Icons in every row or in none.** Within one list or menu, either every row has an icon or no row has one.
4. **Titles in the serif.** Screen titles, panel and dialog titles, and a game's name where it is the title (the game
   page, Showcase, the game menu, the Continue card, the focused row of a list) are in the serif; never the plain font.
   The other rows of a list and the names in search results stay in the plain font, as in Hearth's list view.
5. **Scrolling lists are clipped and faded.** A list that scrolls is cut off at its panel's edge with a soft fade
   (`fireSideFade` for a row that scrolls sideways), never hard and never over other parts of the screen.
6. **Hint keys can be tapped, never focused.** Every button badge, in the hint bar and beside tab rows (L1, R1), does
   the same as its button when tapped, and the controller's focus never lands on it.
7. **Cover corners** (Hearth and Cauldron): 14 in the grid, held sideways in Showcase and on the Continue card
   (`FireCover`'s own); 22 for the one big cover held upright (Showcase, the game page); 18 for the big cover beside the
   list; 6 for the small covers of the list on a phone; 8 for search results and other small covers beside text.
8. **The favourite star and "Last played"**, on every cover of both apps: the star always at the top right, 18 big
   and 8 from the edges (`FavStar`'s look: `#F2D14B` on dark, `#D99A00` on Light); the "Last played" chip always at the
   bottom left, 8 from the edges. Never both in one corner, never the star inside the chip. The last-played game held
   sideways in Showcase is Hearth's wide card with both on it.

## Shared parts

Decided for every app. Mockups: the canvas section "The parts every app shares".

- **Dialogs:** one solid card in the middle, as Hearth's: at most 520 wide (640 for long texts such as licences and for
  choices with long rows, 720 for the cover picker; `FireDialogSpec`), never taller than the screen (the content scrolls
  inside), 22 of padding, `scrim` behind it; a small menu that opens beside its item (a game's menu) dims about half as
  much (`FireScrim(light = true)`). Serif title 24, one or two lines of
  text, buttons at the bottom right: Cancel first, then the main action in the accent. B always cancels. Focus starts
  on the main action, and on Cancel when the action deletes something, or when the text has to be read first (something
  from the internet). Dialogs are solid everywhere. No signs in a button's text (no check mark). A dialog without a main
  action has no button in the accent, and a button that deletes something on the side stays quiet.
- **Choosing pictures** (Hearth's and Cauldron's "Pictures for …"): the window stays open after a choice, so cover, wide
  capsule, background and logo are set in one go; only Done or B closes it. The picture in use has a check mark
  (`FirePictureTile`), the focus is only the frame; "Saving…" lies over a new one until it is there. An ember behind each
  kind is lit when it has a picture. A picture that is not in the list (uploaded, from another source, from before)
  stands first. What was replaced is deleted only when the window closes, so a choice can be taken back. Upload and Remove
  keep it open too. The buttons are below the pictures, Done on the accent.
- **Pictures are never lost** (Hearth and Cauldron: covers, backgrounds, logos, wide capsules). How it is built is each app's
  own; these rules are the same:
  - *Replacing:* download to a temporary file, check that it is a picture, rename it, note its new place, save that, and
    only then delete the old file. A search changes only the kinds it found something for, on what is noted now and not on
    what was noted when it began, and there is one search per game at a time.
  - *Checking:* at every start what is noted is compared with the files. When an entry is lost and its file is still there,
    it is linked again without the internet. The file's name says game, kind and time; that needs a name for the game that
    never changes (a code of its path), not a number a database gives out again. A picture the player removed stays removed.
  - *Fetching again:* what is really gone is fetched by itself, each kind on its own, unless "Pick covers automatically" is
    off. The search waits for the internet and is finished only when a source has answered; "no answer" is not "nothing
    found" and is tried again.
  - *Saving:* one writer at a time, to a temporary file that is flushed to the disk and then renamed. The last good copy
    stays beside it and is read when the file is broken. A broken file is never taken for an empty library.
  - *A short log* says when a picture was saved, replaced, linked again, lost or removed, and why, without web addresses (they
    can hold a login). It is part of the log the player can copy.
  - *Learned while building it in Hearth* (`Pictures.kt`, `Store.kt`, `AppViewModel.kt`, tests in `PicturesTest.kt`; not
    kit files, every app builds its own):
    1. Flush the picture file itself to the disk before renaming it, not only the library file. Otherwise it can be there
       but empty after the device suddenly goes off (the likely cause of Hearth's lost pictures, not proven).
    2. "The file exists" is not enough: an empty file, or one with only zeros, counts as gone.
    3. Check by its first bytes that a download is a picture. An error page is not one.
    4. "This source has nothing for this platform" is an answer; "no connection" is not. If a source could only be asked
       for some of the kinds, the missing ones stay open.
    5. Remember for each game which kinds the player removed. They don't come back by themselves; choosing a picture or
       fetching the artwork again by hand does.
    6. If the player chooses or removes a picture while a search is running, the player's choice counts.
    7. If every source answered and none has the picture, drop the entry, so it isn't searched for at every start.
- **Pickers:** a dialog with list rows (`Dense` focus) and a lit ember on the current choice.
- **Sliders:** Hearth's slider dialog (left and right change the value, tap or drag on touch).
- **Text:** the shared keys (below). A field shows a 2 accent caret.
- **Messages at the bottom:** one line on a solid pill, centred, 12 above the hint bar, 3 seconds, never takes focus,
  only one at a time (a new one replaces the old). A lit ember for done, a coal for failed. One that says what to do may
  stay for 5 seconds. Never show one right before another app takes over the screen: nobody can read it.
- **A message to finish a step** (`FireKeyMessage`): the same pill with the accent ring and the focus glow round it, and
  the button drawn inside the text as the hint bar's light key, compact. One line, centred, 12 above the hint bar, never
  takes focus. Cauldron uses it for closing: B always goes back one step; only on the library (or the setup's first step
  at the very first start) the first B shows "Press [B] again to close Cauldron", and a second B within 3 seconds closes
  it; on touch the words alone, "Swipe back again to close Cauldron". Home and Return to Hearth leave without it.
- **Loading:** a 3 high accent line under the header. A whole-screen load shows the app's logo in `markDim` with
  "Loading…". No spinners.
- **Empty screens:** centred: the logo in `markDim`, a serif title, one sentence, one button that fixes it (it takes
  focus, `Grow`), optionally a second one.
- **Errors:** the same layout with a coal in place of the logo. The title says what happened, the sentence what to do;
  buttons Try again and Back. The raw error only behind a Details button. Never a stack trace on screen.
- **Search (Hearth, Cauldron, Skewer):** the field takes the header's place. Hearth's own keys, shared by all three:
  keys on the left, results beside them (below them on a screen held upright). Wildfire uses Android's keyboard everywhere.
  Ember is for typing into web pages and other apps.
  - *Which keyboard.* Held upright, a finger gets Android's keyboard: when the search (or any other text field) was opened by
    touch, or when its field is touched, even if a controller is connected or built in. Opened with a controller's button, the
    app's own keys stand there, because Android's keyboard can't be used with a controller. Held sideways: the app's own keys,
    except on a narrow screen without a controller.
- **Start menus** open where they are opened from, at the bottom right: held sideways right above "Start Menu" in the hint
  bar, held upright right above the Menu button, 12 from it and in line with the right edge of the content. 360 wide, as
  high as the entries; a longer menu grows upwards, at most to the header (`FireMenuPanel` at the bottom end of that
  space). `FireMenuScrim` dims the rest and leaves "Start Menu" or the button lit, with a ring around the key or button.
  Glass over the app's own screens, solid over a game or a web page. List rows with an icon. Start or B closes it.
- **Closing by touch, without a crash:** never put the click that closes a dialog or menu on `FireScrim` with the
  dialog or menu inside it, nor on any box around `FireDialogCard` or `FireMenuPanel`. Both set a `paneTitle`, and
  Compose crashes with "merge function called on unmergeable property PaneTitle" (Hearth did, opening its Start menu).
  The clickable dimmed layer is a box of its own, behind the panel: `FireScrim(pal, Modifier.clickable(onClick =
  close))`, with the card or panel beside it in the same parent, not inside it.
- **Long-press:** each app keeps its own long-press and decides what is in its menu; where long-press already means
  something (Ember's accents, selecting text on a web page) it keeps that meaning. Where an app shows a menu, it uses
  the shared look: a small solid card next to the item, list rows, focus on the first row.
- **Find bar (Wildfire):** a solid bar under the header, the same field as search, "3 of 12", up and down, Close.
- **A download looks the same in every app** (`FireDownloading`; on a settings row `FireSettingRow(download = …)`): the name
  and the line under it at the left, the percentage at the right ("52%", without a space), and under both a bar 4 high that
  fills in the accent. An icon or ember stands in front of all of it. While the size is not known there is no number and the
  bar's light moves across; without animations it stands still. "Downloading" alone, without a bar, is never enough.
  - *The app's own update:* "Version 0.3.0 is available", under it "Downloading from GitHub". The number never stands in the name.
  - *Emulators and cores:* the name, under it "Downloading".
  - *Files a person downloads:* under the name the size too, "6.2 MB of 12 MB", or "6.2 MB so far" while the whole size is not known.
  - *Not downloads,* and so not drawn like this: jobs that are counted ("12 of 340", with the loading line under the header),
    the start of a game, the loading of a web page, and Skewer's builds.
- **Downloads (Wildfire):** list rows, each running one drawn as above; a lit ember when done; a message when one
  finishes.
- **Permissions:** first our own dialog says why (Not now, Continue), then Android asks. When the answer is no, the
  setting shows a coal and "Allow in Android settings".
- **On-screen controls (Cauldron):** shown only on touch, in one of three styles, one setting for all games (Settings ›
  Controls › On-screen › "Button style", three `FireIconTile`s with previews, the name and a line under it at the left and a lit ember on the chosen one (`picked`), as in pickers; in the pause menu's Controls page a row with the
  usual choice dialog). The style changes only the look, never the positions or sizes set in the layout editor.
  - **Glass** (the default): dark warm glass, a soft edge, cream letters.
  - **Hint keys:** the hint bar's light keys with dark letters; a stick's base lighter than its knob.
  - **Outlined:** an even 2.5 line, see-through.

  The shapes are the same in all three: round face buttons (letters, numbers, roman numerals or the PlayStation
  shapes; layouts of 1, 2, 3, 4 and 6), pills for shoulders and triggers (L, R, L1, L2, R1, R2, Z, X1, X2, OPT 1, OPT 2,
  DIFF.A, DIFF.B), labelled pills for Select, Start and Reset, Coin with its icon, a round pause-menu button, a rounded
  D-pad with arrows whose pressed arm lights up, sticks as base and knob, N64's C-buttons as four small arrow buttons
  round a C, and round icon buttons (`FireIcons`) for the extras (microphone, close screen, keyboard). Pressed: cream
  (`focusFill`) with the focus glow in Glass and Outlined; dark brown with cream letters and the same glow in Hint keys,
  as the focus on the Light theme.
- **Ember's layers:** the same key grid on every layer; the layer tabs in the top row, a lit ember on the active one.
- **Update:** a dialog with the new and the current version, three short lines of what changed, Later and Update.
- **Licences:** two forms. An app with only its own licences shows them as Hearth does: one dialog 640 wide with the
  whole text (NOTICE.md, then LICENSE) and Close; the D-pad scrolls it. An app with many licences (Cauldron and its
  cores) uses the kit's `FireLicences`, a page under System with one row per licence and its text beside it. L1 and R1 scroll the text (the app moves `textScroll`), `sub` is the line beside the title, and
  `onBack` adds the back button: for a finger only, unless the app makes it a focus stop as on its settings pages
  (`backModifier`, `backFocused`). Each licence is listed with its real
  name and text; nothing is guessed. An app that downloads cores lists each core with its own licence.
- **Crash:** the error layout. The first button is named by what it does in that app ("Back to library" in Cauldron, "Continue" in
  Wildfire, which shows the report at its next start) and has the focus; then "Copy details". An app may add "Report on
  GitHub", which copies the details and opens a new issue. Nothing is ever sent by itself.

## The Hearth folder

One folder for the whole suite, on internal storage or on an SD card:

```
<internal storage or SD card>/Hearth/
  Roms/<platform>/   the games
  Roms/bios/         BIOS files
  Saves/             Cauldron's save backups (Cauldron creates and writes it)
  Backups/           each app's own backups: hearth-backup-*.json, cauldron-backup-*.json
  Shared/            each app's own shared file: hearth-shared.json, cauldron-shared.json
  suite.json         the marker
```

The names and the format are in `HearthFolder.kt`, the same in all five apps and checked by the build like the kit. Never
spell them by hand.

**suite.json**, format 1. `games` is only there when the games are not in `Roms`: a volume as in Android's document links
(`primary` for internal storage, else the SD card's id) and the path on it.

```json
{ "format": 1, "games": { "volume": "primary", "path": "MyGames" } }
```

- **Recognising it:** a folder called `Hearth` with `suite.json`, or, from before there was one, with `Roms`. The first
  app that finds one without `suite.json` adds it.
- **Before creating anything,** look on internal storage and every SD card. One found: offer it, and create only what is
  missing. Two found: ask which one to keep and what happens to the games in the other one (copy what is missing, move
  them, leave them); nothing is marked at first, an app never chooses. None: ask internal storage or SD card.
- **A game folder of one's own** (`/sdcard/MyGames`) stays where it is. The Hearth folder is made on the same storage and
  its marker names the games' folder.
- **Changing suite.json:** keep the fields you do not know, write a new file first and rename it. Never rewrite one with a
  higher format, but do use the folder.
- **Each app writes only its own files.** No app moves, renames or deletes another app's files, and no app deletes a
  folder, not even an empty one.
- **Copying and moving games** (only when the player asked for it): nothing is overwritten, there is a check for room
  first, a copy is compared with the original before it counts, and only then may a moved file go. It can be stopped.
- **The SD card is out:** "Hearth folder not found". Nothing is deleted, nothing is made elsewhere instead, and games on
  that card stay in the library.
- **Where it is:** Hearth answers on `content://<Hearth's package>.theme/current`, the same row that gives the theme:
  `folder` is the Hearth folder and `romRoot` the folder of the games, full paths, empty when there is none. A change is
  announced on that address. An app without Hearth finds or makes the folder by the rules above.
- **The old place,** `Documents/Hearth`: Hearth copied its files from there and left them. For a few versions it still
  writes its backups and `hearth-shared.json` there too, and reads both places. When a file is in both, the newer
  setting of each game counts.

## Sounds

Nine menu sounds for all five apps, in the spirit of a console's menu (the Switch was the model): small, dark snaps, pops
and ticks instead of notes, in a small, close room. The ones you hear all the time are the shortest; starting something and power off add one short note. Up for forward (A), down for back (B). Like Firelight's look: warm, low, rounded, felt
more than heard. The listening page is the artifact "Firelight sounds: the smaller set", voice F:
https://claude.ai/artifact/3JKvognY7ACNNQuhrCXgTo (opens for its owner).

Each app's splash, Cauldron's handover and Ember's key sounds keep their own voice: a soft, dark marimba in D major
("Firelight sounds": https://claude.ai/artifact/TrjTxRMD94F94g3YR1mUu2).

`FireSounds.kt` makes them in code when the app starts (no audio files) and plays them on the media volume, so the
volume keys change them as on a console (many handhelds have no separate volume for system sounds). Silent mode doesn't
mute them; the app's own sounds setting does.

- **Sound volume.** Every app that plays sounds has a "Sound volume" slider under its sounds setting, from 0 to 100 %,
  60 % at first (`FireSounds.DEFAULT_VOLUME`), set with `FireSounds.volume`. The volume keys set how loud everything is;
  the slider sets how loud the menu sounds are next to the games and videos, as on a console. At 0 % no sound plays.
  Cauldron, Wildfire and Skewer follow Hearth's value only while Match Hearth is on and Hearth is installed, as they
  follow its look; their own slider then says "Set in Hearth". With Match Hearth off they use their own value.
  Ember is different: every Ember sound, its key sounds and the menu
  sounds of its settings, setup and tour (Move, Edge, Tab, Select, Back), plays at Android's media volume, without
  `FireSounds.DEFAULT_VOLUME`. While Hearth is installed, Ember shows "Follow Hearth's Sound volume" (off at first); on,
  its sounds are as loud as Hearth's `soundVolume`. "Key click sound" (off at first) and "Interface sounds" (on at first) turn
  them on and off. Ember has no slider of its own.
  - *Handed over:* Hearth's theme provider (`content://<Hearth package>.theme/current`) has the column `soundVolume`, a
    whole number from 0 to 100, 60 at first. `FireSounds.volume = soundVolume / 100f`. `format` stays 1. Without the
    column (an older Hearth), use `FireSounds.DEFAULT_VOLUME`. Changes are announced like the look.
  - *The slider* (Hearth's slider dialog): steps of 5; the new volume is heard while it moves; Cancel brings the old one
    back.

Call `FireSounds.init(context)` once, then `FireSounds.play(FireSound.X)`. Each app decides when to play which sound and
whether sounds are on, as today; the kit never plays anything by itself.

| Sound | Plays for |
|---|---|
| `Move` | focus moves, in lists, grids, menus and sliders: the smallest tick |
| `Edge` | focus can't go further: a soft double bump |
| `Tab` | L1/R1, switching tabs, pages or systems: two quick ticks |
| `Select` | A: open, confirm, also when it closes a window; a switch on or off; open a menu, the quick menu or a dialog: a pop upwards |
| `Back` | B; buttons that cancel or lead back; removing or hiding something, also a favourite: the same pop, downwards |
| `Favorite` | a game becomes a favourite: a pop and two small glints |
| `Notify` | the app's own messages, something finished, something that didn't work: a soft two-tone chime |
| `Launch` | a game or app starts; Hearth's part of the handover: A's pop with one short note behind it |
| `Power` | power off, reboot: B's pop with one short, low note behind it |
| `Key`, `KeyDelete`, `KeySpace`, `KeyEnter` | typing in Ember and on Hearth's search keyboard |
| `SplashHearth`, `SplashWildfire`, `SplashCauldron` | each app's splash after the setup |
| `OpenCauldron` | Cauldron's short splash each time it opens |
| `AnswerCauldron` | Cauldron's part of the handover from Hearth |

`ToggleOn`, `Open` (play as `Select`), `ToggleOff`, `Close` (as `Back`) and `Error` (as `Notify`) still exist so older
calls keep working; new code uses the nine above, by the rule for A and B below. A switch, a menu or a dialog has no sound of its own: A and B already
make one.

- **The only sounds.** Firelight's sounds replace every older sound and sound style: Hearth's and Wildfire's "Sound style"
  (Ember wood, Hearth glow, Chime) and Cauldron's "Sound pack" go, with their settings. The setting that turns sounds on
  and off stays. Ember's key sounds replace Android's keyboard clicks; its "Key click sound" setting stays, off at first.
- **Launch plays once.** The app that starts the game plays it: Hearth when it hands a game to Cauldron, Cauldron only
  when the game is started from its own library. Cauldron answers Hearth's with its bubbles, never with a second launch.
- **One press, one sound.** When a press does several things, only what says most is heard: a menu entry that starts a
  game sounds like a start (`Launch`), not like the menu closing. The focus that jumps along when a dialog, a menu or a
  page appears is silent; only focus the player moves makes `Move`. (Hearth: `Sounds.tap`, `Sounds.focus`.)
- **A goes up, B goes down.** A sounds like `Select` even when it closes a window (Save, Confirm, a menu entry that opens
  a page). `Back` is for B, for buttons that cancel or lead back (Cancel, Close, Back, Not now, Later), for skipping the
  tour, for closing the quick menu, and for removing or hiding something. "Skip" in the setup goes forward, so it is
  `Select`. A switch plays `Select` for on and for off.
- **A keyboard drawn by an app** (Hearth's search) uses the key sounds: `Key`, `KeyDelete`, `KeySpace`, `KeyEnter`.
- **Notifications of other apps** keep Android's own sound. `Notify` is only for the app's own messages.
- **Rebooting** sounds like power off: `Power`.
- **Few sounds, used everywhere.** Never add a sound for one action; pick the one above that means the same. The splash sounds are the only exception. A new sound
  needs a decision first.
- **Splashes have their own character.** Each app's splash keeps its own animation and timing and gets one sound of its
  own, in the marimba voice and in D major, played when the animation starts; its notes are timed to the picture. Hearth is calm and
  grounded: five low, even taps as the stones are set, a deep chord that glows up as the flame lights. Wildfire is wide
  and open: an open fifth for each peak of the W, a wide sweep up as the fire opens, three high notes drifting away with the
  embers. Cauldron is playful: bubbles pop with a little lift in their note, and the flare is a bubbling run into a
  bright chord. The previews are the artifacts "The Firelight splashes" and "The Firelight handover".
- **The handover:** Hearth plays `Launch` as it hands the game over. Cauldron plays `AnswerCauldron` when its handover
  animation starts: three soft bubbles, the first as its pot lands (0.95 s), Cauldron answering Hearth. Both are equally
  loud: Cauldron uses `hearthVolume` (0 to 100, `FireSounds.volume = hearthVolume / 100f`; 0 when Hearth's sounds are off, and
  then Cauldron is silent too) and falls back to `soundVolume`. Cauldron has often only just started then, so it calls
  `FireSounds.init(context, first = FireSound.AnswerCauldron)`; a sound that goes with a picture waits up to 0.4 s until it is loaded.
- **Skipping a splash** stops its sound (`FireSounds.stop(FireSound.SplashX)`), so it doesn't play on over the next screen.
- **Holding a direction** doesn't pile taps up: the same sound within 40 ms (taps) or 70 ms (the rest) is skipped.
- **All equally loud.** No sound sticks out: every one is equally loud to the ear on a handheld's small speakers, the splashes
  and longer sounds a touch softer. That is not the same as equally high peaks, so a new or changed sound is measured before it
  goes in ("How loud" in `FireSounds.kt`). No peak goes above 0.85 and nothing is pushed beyond it: that only makes a sound rough,
  so a few low ones (space, Hearth's splash) stay a little softer. The apps never make a single sound louder or softer; there is only "Sound volume".
- **No long chords in the menu.** `Launch` and `Power` are made from the same parts as `Select` and `Back` and last half a
  second. Only the splashes ring out.
- **A change to a sound** goes in `FireSounds.kt` in Hearth first, with `FireSounds.VERSION` raised, so the apps make the
  files again.

## Behaviour stays each app's own

Firelight changes how things **look**, not how they **behave**. Each app's focus handling (which item has focus when
a screen opens, where focus goes when you come back, how it moves between rows, what B does) was fixed app by app
and works. Do not make it "the same" across apps: where the apps behave differently, they stay different. The same
holds for navigation timing, controller handling and button mapping. `fireFocus` only draws the focus; it never
decides where focus is. When a change to the look seems to need a change in behaviour, stop and ask first.

## Further decisions

- **Cover shapes** (Hearth and Cauldron): each system has its own cover shape, and Favorites and Recent have one
  shape for their mixed covers. The same five shapes in both apps, in this order: 2:3, 3:4, 1:1, 4:3 (landscape, for
  the US and European SNES and N64 boxes), 16:9. 2:3 is the default for every system, since it is SteamGridDB's main
  shape; the catalog's box shapes are not used as defaults. There is no "All" tab, because covers of different shapes
  side by side would look wrong. SteamGridDB has no 4:3 size: for 4:3 it is asked for its wide grids (460x215,
  920x430), which are shown cropped from the centre; other sources' box art is used as it is. 4:3 gets its own column
  width in the grid, between the tall shapes and 16:9.
  - *Handed over:* while Cauldron follows Hearth ("Match Hearth"), the shapes come from Hearth: Hearth's theme provider
    (`content://<Hearth package>.theme/current`) has the column `coverShapes`, one text such as
    `snes=4:3,n64=4:3,nes=2:3,favorites=2:3`: Hearth's system ids with their shape, joined by commas, and `favorites`
    for Favorites and Recent. `format` stays 1, and changes are announced like the look. Cauldron matches Hearth's
    system ids to its own as it does for the system folders from Hearth's backup. While it follows Hearth, Cauldron's
    shape settings show Hearth's value and can't be changed there ("Set in Hearth"). Systems Hearth doesn't have, an
    older Hearth without the column, and Cauldron without the link use Cauldron's own shapes, which stay saved.
- **Languages:** stay as they are: Cauldron keeps its translations, the others stay English.
- **Text size:** for now, each app keeps what it does today. Hearth, Cauldron and Wildfire size their text by the
  screen and don't follow Android's font size setting (their font scale is fixed at 1.0). Ember and Skewer follow it up
  to 1.3 times; above that, text stays at 1.3 (`FireFontScale`). Don't change this in one app alone: whether all apps
  follow Android is decided later, for all of them together. Titles and labels have a minimum height, never a fixed
  one, and cut long text with "…".
- **Same setting, same name:** a setting that several apps have is called the same in all of them.
  - The themes are "Light", "Dark", "AMOLED" and "Follow system", in the settings, the setup and the quick menu; never
    "Off white", "Dark grey", "Black", "System" or "As in Android". (Cauldron's game border "Black" is not a theme and
    keeps its name.) An app without one of them doesn't have to add it: Ember has no "Follow system".
  - The switch for the menu sounds is "Interface sounds", never "UI sounds" or "Menu sounds". Ember's "Key click sound"
    keeps its name.
- **Match Hearth:** off at first in every app on a new install. An update never changes it for people who already have
  the app: in Skewer, which used to start with it on, an existing install without a saved choice keeps it on.
- **Android's "Remove animations":** treated like the app's own Animations off: focus and grow snap, splash screens
  are skipped, setup and tours show their end state. Only the look changes; the steps and the order stay.
- **Phones keep clear of the camera.** Apps don't need to know whether they run on a phone or a handheld: Android
  reports a camera in the display (its side and its space), and the kit asks only for that. A device without a cutout
  (a handheld, a phone with the camera above the screen) reports none, and nothing moves.
  - *Held upright:* everything starts below the camera. The free strip beside it is `FireCameraStrip`: the time at the
    left, the battery at the right, as high as the cutout (at least the status bar, so the header never sticks to the
    edge). A camera in a corner pushes the time or the battery past it. Put it first in the screen, in place of the
    system's status bar, and show the time and battery there only, not again in the header.
  - *Held sideways:* everything on the camera's side starts next to it with a small gap (`FIRE_CAMERA_GAP`, 8):
    header, content and bottom bar move in together, so their edges still line up. Put `Modifier.fireClearOfCamera()`
    once on the column that holds them. Turned the other way, the space moves to the other side by itself.
  - *Panels at the screen's edge* (the quick menu, `FireQuickPanel`) still reach it: their glass continues to the edge,
    only what is on them keeps clear, and the panel is wider by the camera's space, so its content keeps its size.
    `FireQuickPanel` does this itself; don't put it inside `fireClearOfCamera`.
  - *Floating cards* (the Start menu, dialogs) move in as a whole: they sit inside the column that keeps clear.
  - *The background* always fills the whole screen: never put the padding on it.

- **Clock:** follows the phone's 12 or 24 hour setting in every app that shows one.
- **Button layout (Nintendo or Xbox):** each app keeps its own setting and its own mapping. The hint keys and the
  on-screen controls show the letters that setting gives.
- **Screen shapes:** layouts adapt the way they do today (Hearth's compact and upright rules stay). Firelight adds
  one rule: the header, the hint bar and the 12 edge stay inside the safe area, away from cutouts and rounded corners.
- **Focus memory:** each app keeps what it does today (see above).
- **Long names:** in lists, rows and tiles one line, cut with "…"; the focused item shows the full name, by scrolling it by
  after a short wait and again after 2.5 seconds (`fireLongName`), only with animations on. A large title that stands alone uses the whole
  width and gets a second line.
- **Sounds:** Firelight's sounds replace the apps' old ones; see "Sounds".
- **Page changes:** each app keeps its own transitions and timing; only their colours follow Firelight.
- **Missing artwork:** a game without a cover shows a warm tile (`solid` with the warm light from below) with its
  name in the serif; without a picture, the game page shows the room background.
- **TalkBack:** every icon-only button, tile and hint gets a spoken label; the hint bar reads "A, Open" and so on.
  Labels are added, nothing about focus changes.
- **Kit:** shared icons, buttons, keys, dialogs, messages, setup frame and splash values move into the Firelight kit.
  They draw; each app keeps wiring its own focus, keys and actions into them.
