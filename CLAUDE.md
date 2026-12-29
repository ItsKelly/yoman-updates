# עוד סט: Android workout journal

Private-use Android app: a WebView page (`src/web/index.html`, Hebrew, RTL) on a small Java shell (`src/java`) that runs the timer, notification, floating bubble, sounds, storage and updates. Read `README.md` for how a release reaches the phone.

Answer the owner in Hebrew, masculine form, in plain words: he describes what he wants, and does not need code details.

## Workflow
- Work in `src/` only. `index.html`, `yoman.apk` and `latest.json` in the root are written by the release workflow.
- Release = raise `src/web/web.txt`, one Hebrew sentence in `src/notes.txt`, push to `main`. Then wait for the `release` workflow and report what it says. Do not say a version is out before it passed.
- Java, `res` or manifest changes also need a higher `versionCode`, and the owner must approve an install. Prefer page changes: sounds, vibration, notification and bubble wording and buttons all live in `CONFIG` in the page.
- Tests: `cd src && mkdir -p out && python3 tw.py` (page, needs playwright + chromium; last line must be `errors [] external [] 384`). `ci/device.py` runs on the emulator in the workflow. Add a check for what you change. Look at `out/*.png`, and at the `shots` branch after a run.
- The signing key is only in the repository secrets. Never print, commit or ask for it. The repository is public: no workout data or personal details.

## Rules that protect saved workouts
- Never rename or remove ids in `LIB`, slot keys in `DAYS`, or collections (`sessions`, `runs`, `body`, `settings`, `coach`). To replace an exercise slot, add a new key.
- New bridge methods (`YNative.*`) must be checked for before use, or `needs-apk.txt` raised.

## Page map (`src/web/index.html`)
- `LIB` exercises, `VID` YouTube ids, `ART` drawings (inlined by `build.sh` from `art/art.json`; sources in `art/art-map.txt`), `ARTN` notes under drawings, `MW`/`MUSC` weekly volume per muscle.
- `DAYS` the four workouts (UA, LA, UB, LB), `GOALS`, `recommend()` the progression rule.
- `Health.java` + `hImport()`: runs from Health Connect. Imported runs keep `hc` (id), `app`, `start`, `end`; `settings/health` keeps the chosen source and deleted imports.
- `renderWorkout()` list, `focusHTML()` one exercise at a time, `iconRow()` the buttons under the sets, `nPoll()` the timer bar, `menu()` the bottom menu (hidden on the exercise screen and with the keyboard), `foldPlan()`/`.acc` cards that open, `thumb()` the small drawings, `ftDraw()` the home card that turns on the notification and floating timer (both off until allowed), `nQueue()` the order of sets sent to the native timer (`Engine.java`).
- `cur.apart` superset slots done separately in this workout (`ssRow()`), `missed()` sets whose time ran out unlogged, `setSec()` set time by reps, `warm()` warm-up of the first exercise, `timeOff()` lighter after two weeks off, `fixHTML()` correcting a finished workout. `YNative.lastOut()` says why the floating timer was missing at the last exit.
- `SWIM` the weekly swim by block week, `swimRec()` picks it (first swim is always number 1), `swimWhen()` keeps it away from upper days, `renderSwim()` the swim side of the card on the aerobic screen (`renderAero()`: a run or a swim fills the same weekly target, the other is an extra). A swim is saved in `runs` with `type:'swim'`, `pool`, `wk`, `short`, `t`/`td`; the pool length is `settings/main.pool`.
- `renderNut()` the nutrition card under the weigh-in: `nutTarget()` uses the same formula as the owner's meal photo page (`MEALS`, a link; its data cannot be read here), `nutStep()` offers 200 calories up or down by `BODYRATE`. Details are in `settings/main` under `nut`.

## What the owner cares about
As little phone handling as possible while training; music and videos must not stop; short text and little scrolling; the sounds at the end of a rest and the end of a set must be clearly different and pleasant.

When adding an exercise: `LIB`, `VID` (check the video exists and matches), a drawing in `art/`, `MW`, and keep upper-body work out of the lower days.
