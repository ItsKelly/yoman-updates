# yoman-updates

קבצי העדכון של אפליקציית יומן האימונים. האפליקציה קוראת את `latest.json` ומתעדכנת. אין כאן נתוני אימונים.

- `index.html`: the journal page. The app downloads it when `web` in `latest.json` is higher than what it has, checks `sig`, and swaps it in.
- `yoman.apk`: the Android app, for changes in `src/java`, `src/res` or the manifest.
- `src/`: the source. To release: put `key.jks` and `key.pass` (private, never commit them; the owner keeps them in `yoman-key.zip`) in `src/`, copy `src/` outside the clone, bump `web/web.txt` (and `versionCode` for a native change), run `REPO=<clone> bash release.sh "message"`.
- Raise `needs-apk.txt` when the page calls a bridge method that older apps do not have.
- Page tests: `python3 tw.py`. Never rename ids in `LIB`, `DAYS` or slot keys: saved sessions point at them.
