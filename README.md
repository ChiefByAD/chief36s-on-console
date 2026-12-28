# Chief36S On-Console

Chief36S Tools, but on the console itself. A dashboard APK for the R36S
running andr36oid (ChiefDroid), by ChiefByAD.

![UI](docs/ui.png)

## What it does

70 tools in a controller-friendly dashboard (D-pad / stick / A / B / X / L / R):

- **Games**: overview, largest, recently added, random game picker, find game,
  games chart per system, system folders, export CSV + HTML
- **Saves**: backup saves and save states to zip, verify backup, restore to a
  safe folder, save manager, recent/oldest saves, orphan saves, duplicate saves
- **Fix**: fix names, sort ROMs, wrong-folder check, clean junk, repair and
  verify gamelists, remove exact duplicates, cleanup empty folders,
  install new games from Downloads, make system/music folders
- **Covers**: boxart check, missing covers list, cover quality, duplicate
  covers, clear cover cache
- **System**: doctor report, card health score, storage + forecast, card speed
  test, BIOS check, boot logo check, theme folders, ChiefOS files, apps list,
  ADB info, button test, screen test, export report/settings

Safety first: dangerous tools show a preview first. Tap the same tool again
within 3 minutes to apply. Nothing is deleted automatically.

## Install

1. Copy `Chief36S-On-Console.apk` to your games SD card.
2. On the R36S open Files, tap the APK, install.
3. Open the app, run **Permission** first and allow All Files Access.
4. Try **Doctor Report** or **Card Health**.

Controls: D-pad/stick choose, A open, B back, X favorite, L/R page in results.

## Build

No Android Studio needed. You need a JDK 17 and Android build-tools 30.0.3 +
platform android-30:

```sh
./build.sh 7.0 32   # versionName versionCode
```

The APK is signed with a debug keystore generated locally if missing
(`build/debug.keystore`, never committed).

## Notes

- Package: `com.chiefbyad.onconsole`, min SDK 26, target SDK 30.
- Single Java Activity, no AndroidX, no internet, no tracking.
- Companion PC tool: [chief36s-tools](https://github.com/ChiefByAD/chief36s-tools)

## License

MIT, see [LICENSE](LICENSE).
