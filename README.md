# עוד סט (yoman-updates)

קבצי העדכון של אפליקציית האימונים "עוד סט". האפליקציה קוראת את `latest.json` ומתעדכנת. אין כאן נתוני אימונים.

## How to change the app (for Claude or anyone else)

1. Edit under `src/`. Almost everything is in `src/web/index.html`: screens, exercises, plan, and `CONFIG` (sounds, vibration, notification and bubble wording, colors, buttons). Those reach the phone as a one-tap page update.
2. Raise the number in `src/web/web.txt` and write one Hebrew sentence about the change in `src/notes.txt`; the app shows it.
3. Only for changes in `src/java`, `src/res` or the manifest: also raise `versionCode`. The phone then asks to install. If the page needs a bridge method that older apps lack, set `src/needs-apk.txt` to that versionCode.
4. Push to `main`. The `release` workflow tests the page and the real app on an Android emulator, and only if all pass signs and publishes. Screenshots: branch `shots`.

Never rename or remove ids in `LIB`, `DAYS`, slot keys or collections: workouts saved on the phone point at them. `index.html`, `yoman.apk` and `latest.json` in the root are produced by the workflow; do not edit them.

Signing uses the repository secrets `YOMAN_KEY` (base64 of `key.jks`) and `YOMAN_PASS`. Without them the workflow only tests; to release by hand, put `key.jks` and `key.pass` in `src/` (ignored by git) and run `bash src/pack.sh .`. The phone accepts only this key. The owner keeps a copy in `yoman-key.zip`.
