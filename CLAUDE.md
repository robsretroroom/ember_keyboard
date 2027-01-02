# Ember

**To take over: read this file, then `docs/STATUS.md`, then wait for Paul.**

Ember is a controller-first keyboard for Android gaming handhelds (`app.hearth.ember`, Android 8 or newer, GPL-3.0). It is one of seven apps with
one design, "Firelight". Paul (GitHub: robsretroroom, Vienna time) tests on a Retroid Pocket G2: landscape, 830 x 467 units.

**Before you change anything on screen, read `firelight_kit/FIRELIGHT.md`** (long: look up what you need; for a new kit read its part of
`firelight_kit/CHANGES.md` and what is new in the guide). Use the kit's parts and values. Never change the kit or the guide here. If a rule is
missing or unclear, stop and tell Paul, so he can ask the guide chat. Its `CLAUDE.md` and `docs/STATUS.md` aren't for you.

## Paul's rules

- Plain, short English. Answer first, a picture if it helps. Check each thing once and save tokens. Say what wasn't tested.
- **Build, push or release only when he says "start".** What he reports or wishes goes on the list in `docs/STATUS.md` until then. New ideas too: never build them unasked.
- **On "start" you build, test and release the test version as a pre-release yourself,** when every test ran and passed (read the log, not the green tick) and only the expected pictures changed. Compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters, and check all of them to the end first. If a picture is unexpected, or something is cut off, overlaps, or newly scrolls, stop once and show him all of it together, with a proposal for each.
- **Stop before the release and report first** when it changes backups, restoring, saves, or deleting and moving files, or when data could get lost.
- **A full release and any push to `main` only on his word.** Never overwrite a numbered release.
- **Going back by going forward:** never offer or publish an older version; Android refuses it. If a version is bad, release the last good one again under a higher number, after checking that it reads what the bad one wrote. On his word, like every release.
- New instructions come on top of his earlier decisions. If one clashes, stop at that point and ask, with a suggestion.
- Focus, keys and typing stay as they are unless he asks. Everything can be reached with the controller, with a visible focus; touch keeps working.
- Privacy: no internet permission, nothing typed is kept, clipboard history only in memory for an hour, recent emoji without text, no Android backup.
- **The report: ten lines at most.** Version, tests, which pictures changed and why, what only he can try. A message for another chat: the full text in a code block.
- This repo is public: no keys, no passwords, nothing private. The signing key is in the GitHub secrets and never changes.

## Where things are

- **Branches:** `firelight-kit` is the work branch (draft pull request #1 into `main`: never merge it unasked). `release-0.3.0` makes the test versions. `main` is the public version. `kit-…-test` belong to the guide chat: leave them, never copy their workflow.
- **Code,** in `app/src/main/kotlin/app/hearth/ember/`: `EmberIme` (the keyboard service), `KeyboardUi`, `Layouts` (keys, layers, focus), `Ui`; `SettingsActivity` (settings and setup, steps), `SettingsUi`, `Setup` (setup, tour, Try it), `Licences` (the page, and the window About), `Handheld` (the drawing); `Prefs`, `HearthTheme` (what Hearth sends), `HeldBefore`. Ember's own Firelight drawing is in `firelight/ember/`. The kit is the submodule `firelight_kit`: `git submodule update --init firelight_kit`.
- **Tests,** in `app/src/test/…/ember/`: `EmberTouchTest` and `EmberImeHeldTest` (behaviour), `FirelightShotsTest` (pictures; references in `docs/firelight-pictures`). A new screen, window or list needs its test or picture.

## Tests

- **The rules:** "Testing without waiting" in `FIRELIGHT.md` on the kit's `main`. After a run that failed, find everything that is wrong, put it right in one go, and push with `[only EmberTouchTest]` in the message (several classes with spaces between). The full run comes once, at the end. A green `[only …]` run is never enough for a release.
- **On GitHub:** a push to `firelight-kit` runs them, in the job "pictures" of pull request #1 (about 8 minutes), and releases nothing. `FIRETESTS` lines say how many ran. No run at all: the pull request conflicts with `main` (`gh api …/pulls/1`, `mergeable_state`); merge `main` into `firelight-kit`.
- **Here:** JDK 17 or newer, Gradle 8.10.2 (there is no wrapper), Android SDK 35 with `ANDROID_HOME`, all outside the repo: `gradle -Pfirelight=true testDebugUnitTest --tests "*.EmberTouchTest" --max-workers=1`. Pictures land in `app/build/screens`, pixel for pixel as GitHub's. If Maven answers 429, wait and try again, 15 minutes at most, then use GitHub.
- **Android's SDK:** Paul accepts Google's licence for it. Every chat for this app may download the SDK into its own workspace, outside the repo, without asking again. If Google's servers can't be reached, don't look for a way around it: GitHub builds.
- **Pictures:** `python3 -I tools/firelight-pictures.py decode <log of the job "pictures"> <folder> ember`; `FIRECHANGE` lines name every change. Only the changed and the new ones are in the log. The tool is the kit's: change nothing in it. After looking at them: `… update <folder> docs/firelight-pictures`.
- `gh api` with REST works; GraphQL (`gh pr`, `gh release download`) doesn't: download assets by their id. Never "Run workflow" on `firelight-kit`: it replaces "Latest debug build".

## A test version, step by step

1. On `firelight-kit`: check out the kit's commit in the submodule, change, test, commit, push once with everything in it. Update `docs/STATUS.md`.
2. Read GitHub's log: both test runs successful, only the expected pictures changed. Update the references, commit with `[skip ci]`, push.
3. On `release-0.3.0`: merge `firelight-kit`, **then `git submodule update firelight_kit` before you commit**, or the old kit goes in. Raise `versionCode` and `versionName` in `app/build.gradle.kts` by one, and write the top section of `CHANGELOG.md` like the last one: the sentence "Firelight: …", the line "This is a test version", three short main points, "More changes", the kit's number and link.
4. Its difference to `firelight-kit` is only `build.yml`, `CHANGELOG.md` and `build.gradle.kts`. Push: that publishes the pre-release.
5. Check it: pre-release, checksum, version, permissions (only VIBRATE and the app's own receiver), key SHA-256 `20cdcb72c772aa95aa5288d550dfdc864b3321fb63f9bd3f1ef6307435d557f0` (`apksigner`, `aapt2`), `main` unchanged, the latest full release still the old one.
6. Put version and commit into `docs/STATUS.md` on `firelight-kit` (`[skip ci]`) and report.

`docs/STATUS.md` changes with every version and every decision of Paul's, and stays one page: what is done goes out, git keeps it. Copy nothing from the guide.
