# What we did

How a Fire TV Stick 4K went from Amazon's home screen to this launcher, in order. Dates are 2026.
Everything was done from a Linux PC over ADB, with Claude Code doing the work and the owner making the calls.

## 1. Starting point

- **Device:** Fire TV Stick 4K, `AFTKM` (codename `karat`), Fire OS 8.1.8.2 = Android 11 (API 30), 1920×1080.
- **Goal:** no ads, no sponsored rows, a calm home screen, without breaking anything Amazon needs.
- **Base:** [benfirad/tv-vibehack](https://github.com/benfirad/tv-vibehack), a fork of
  [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv): a debloat list per TV plus a small
  tvOS-style launcher.
- **Problem:** both target Android TV, where the launcher is set as default home. Fire OS refuses that.

## 2. Debloat (Nov 3)

- A backup of the device state (package list, settings, `getprop`) was taken before any change and kept
  off the repo (it contains device IDs).
- **21 Amazon packages disabled** with `pm disable-user`, never uninstalled, so every one can come back
  with `pm enable`: [`examples/amazon-fire-tv-stick-4k-aftkm/debloat.txt`](../examples/amazon-fire-tv-stick-4k-aftkm/debloat.txt).
- Findings worth knowing:
  - `com.amazon.logan` can be disabled. cleanyourtv's list keeps it as "accessibility", yet the launcher's
    accessibility service keeps working without it.
  - `com.amazon.vizzini` (Alexa voice UI) is re-enabled by Fire OS at every boot; disabling it does not stick.
  - Appstore auto-updates re-enable apps they update (seen with Amazon Music): re-run the list after updates.

## 3. Making tv-vibehack work on Fire OS (Nov 3)

| Android TV way | Blocked on Fire OS | What we did instead |
|---|---|---|
| `set-home-activity` + disable the stock launcher | `com.amazon.tv.launcher` is protected | An accessibility service brings the launcher back whenever Amazon's home window appears |
| Catch the Home key | Fire OS handles Home before any app | React to the window instead |
| Open Fire OS settings | Fire OS opens them *through* Amazon's home, which the redirect would bounce | The launcher tells the service to let that one pass through |

- Plus four fixes needed along the way: duplicate image resources (the build was broken), settings strings
  moved to `strings.xml`, a D-pad focus trap for overlays, and the Stremio shelf only when Stremio is installed.

## 4. Upstream contributions

- **tv-vibehack:** five pull requests, still open on Dec 24:
  - [#1](https://github.com/benfirad/tv-vibehack/pull/1) fix: duplicate image resources (build was broken).
  - [#2](https://github.com/benfirad/tv-vibehack/pull/2) i18n: settings overlay strings.
  - [#3](https://github.com/benfirad/tv-vibehack/pull/3) fix: D-pad focus trap; Home closes overlays.
  - [#4](https://github.com/benfirad/tv-vibehack/pull/4) feat: Stremio shelf only if installed.
  - [#5](https://github.com/benfirad/tv-vibehack/pull/5) feat: Amazon Fire TV support.
- **cleanyourtv:** a SHOWCASE row for the Fire OS 8 Home redirect with Settings pass-through,
  [#3204](https://github.com/Gathin23/cleanyourtv/pull/3204), **merged Nov 4**. It links to the `fire-tv` branch of
  [Achar0/tv-vibehack](https://github.com/Achar0/tv-vibehack/tree/fire-tv).
- **cleanyourtv, the launcher on Fire OS:**
  [#3276](https://github.com/Gathin23/cleanyourtv/pull/3276), **merged Dec 4**.
  - Testing cleanyourtv's own launcher on this stick (installed next to this one under a test package name) showed
    that its `stock_home_redirect` already works on Fire OS: Home redirected 0.14–0.36 s after Amazon's home, and its
    Settings and Wi-Fi buttons open and return with Back, because it starts Amazon's `MainSettingsActivity` directly.
  - What stopped it was the install script. With `STOCK_LAUNCHER=none` it requires Home to resolve to the new
    launcher, and on Fire OS Amazon's launcher always wins (priority 950; `set-home-activity` answers "Success" and
    changes nothing). So the script stopped before enabling the redirect service.
  - The PR lets the script accept that state when `HOME_KEY_SERVICE=1` is set (bash and PowerShell). It adds two
    simulated-TV tests (2864/2864 pass) and updates the AFTKM list's docs. It ran end to end on this stick.
  - It touches the same test helper as #3005 (upgrades on Google TV redirect setups); the two are complementary.
- **Planned:** after a few days of use, add the AFTKM as a second unit to cleanyourtv's
  `amazon-fire-tv-stick-4k-2023` example, with the findings in section 2.

## 5. The redesign (Nov 3–4)

**Why:** after a first day of use, the Settings overlay felt chaotic, with no hierarchy. Turning ADB off
meant digging through Amazon's menus. The calendar was useless next to a phone. And the stick is small
(about 1 GB of RAM), so every addition had to pay for itself.

**How:** brainstorm → written design ([`specs/2026-11-03-settings-redesign-design.md`](superpowers/specs/2026-11-03-settings-redesign-design.md))
→ implementation plan ([`plans/2026-11-03-settings-redesign.md`](superpowers/plans/2026-11-03-settings-redesign.md))
→ build task by task, with unit tests for the logic → three rounds of code review (2 + 10 + 10 findings, all
fixed) → an HTML preview of the new look → the on-device session.

What changed:

- **Settings has a hierarchy:** a two-pane panel with Device / Appearance / About on the left and their rows
  on the right.
  - It is inflated from a `ViewStub` on first open, so it costs nothing until it is used.
- **ADB switch:** a real on/off row.
  - The install script grants `WRITE_SECURE_SETTINGS`, so the launcher writes `adb_enabled` itself.
  - Without the grant it opens Amazon's Developer Options. The exact screen,
  `com.amazon.tv.settings.v2/.tv.device.DeviceActivity` with `APPLICATION_DEVELOPMENT_SETTINGS`, was found by
  pulling Amazon's Settings APK with REA and reading its manifest; it lands right on Debug ADB.
- **Calendar removed**, with the Stremio code and the INTERNET permission.
- **Clock screensaver** (`ClockDream`) set as the system screensaver.
  - If Fire OS had refused it, the plan was to keep Amazon's (owner's call); it didn't refuse.
- **Language:** English / Italiano / 中文, chosen in the launcher.
  - It is applied per activity, and `Locale.setDefault` makes the clock's day and month names follow it.
  - Traditional-Chinese TVs are not forced into Simplified.
- **Apple TV–style motion:**
  - Critically damped springs for focus, a 4° lean toward the D-pad direction that settles flat, press-in on OK.
  - The dock moves on a spring; the panel scales 0.98 → 1 and fades in.
  - Only transform and opacity are animated, and the TV's animation scale is respected.
- **Optimisation:** release build with R8 + resource shrinking, wallpapers recompressed to JPEG q85 (no
  visible difference, SSIM ≈ 0.98). The APK went from 3.6 MB (debug) to 0.75 MB.
- **Safety net:** before installing, the running build and the old screensaver settings were saved, with a
  one-command rollback ([`tools/rollback-firetv.sh`](../tools/rollback-firetv.sh)). It was never needed.

## 6. On-device results (Nov 4)

| Metric | Before | After |
|---|---|---|
| APK size | 3.56 MB | 0.75 MB |
| RAM, fresh start, 40 s on Home (PSS) | 84.5 MB | 78.3 MB |
| Home from Prime Video (`am start -W`, median of 5) | 151 ms | 120 ms |
| Frame time p99 during a D-pad sweep | 40 ms | 29 ms |
| Amazon's home on screen after pressing Home | ≈ 0.89 s | ≈ 0.28 s |

- ADB switch: pressing it cut the PC's ADB connection, and reconnecting was refused.
- Screensaver: `dumpsys dreams` shows the launcher's clock, and it started by itself on idle.
- Chinese renders with the system CJK font, so no font had to be bundled.

## 7. Fixes after living with it (Nov 4)

- **Amazon's home showed for almost a second on Home.**
  - A key-logging test build showed that Down, Right and Back reach the accessibility service, but Home never does.
  - The redirect now fires as soon as Amazon's window appears (the 150 ms wait is gone), with no window animation.
- **Back from Fire TV settings closed the launcher's Settings.**
  - Since Back *is* visible, a Back just before Amazon's home appears marks the return as "back", and Settings
  stays open if it opened that screen. Home still closes it.
- **A blank frame flashed under the clock on Down from the top bar.**
  - The focus highlight subtracted the dock's slide offset from a position that never included it.
  - It now appears only once the dock has settled, directly on the tile.

## 8. More debloat (Nov 4)

- Compared with cleanyourtv's community list for the same model: 37 more Amazon packages (Alexa extras, telemetry,
  Live tab, launcher ad bidding, upgrade promos, `wifilocker`) were still active. All 37 disabled; 58 in total.
- About 120 MB of them was resident before (PSS); used RAM after a reboot is about 165 MB lower than before.
- Survived a reboot with nothing re-enabled; Home, Fire TV settings, YouTube and Prime Video work; no crashes.
- Before applying it, the current state was saved and an undo script written (`pm enable` for each of the 37).
  The first run had a bug: `adb shell` inside a `while read` loop swallowed the list, so only one package was
  disabled. It was caught by checking the TV (`pm list packages -d`), not the script's own output, and re-run with
  `</dev/null`. The undo script had the same bug and was fixed too.
- A warning carried over from cleanyourtv (#2950): one AFTKM with about 50 packages disabled stopped opening Settings
  and most apps after a Fire OS update. Re-enable everything before an update, or keep the restore ready.

## 9. Can Amazon's home be removed? (Nov 4)

Amazon's launcher (`com.amazon.tv.launcher`) is the biggest process left: about 114 MB, always resident. It also
contains Amazon's Settings screens (`MainSettingsActivity`). Every route was checked:

| Route | Result |
|---|---|
| Disable the package | Refused: "Cannot disable a protected package" |
| Disable only its home screen (`.ui.HomeActivity_vNext`) | Refused with the same error: the protection covers components too |
| Make another app the default Home (`set-home-activity`) | Answers "Success", but Home still resolves to Amazon's (priority 950) |
| Hide or suspend the package | Not tried: it would take Amazon's Settings screens down with it |
| Install a modified Amazon launcher as an update | Impossible: it's a system app signed with Amazon's key, and Android only accepts updates signed with the same key |
| A modified Fire OS update | Impossible: the stick checks Amazon's signature on every system update |
| Root / unlocked bootloader | No public unlock for the AFTKM; it would also risk bricking it and break protected streaming |
| Restrict it from running in the background | Accepted, but no gain (below), so it was undone |

The background-restriction test ran twice for 10 minutes each: three Home presses, then idle on this launcher.

| Amazon's launcher | Before | With `RUN_ANY_IN_BACKGROUND ignore` |
|---|---|---|
| CPU used | 0.89 s | 0.97 s |
| Memory (PSS) | 106 MB | 103 MB |
| Log lines written | 273 | 308 |

- The differences are within normal variation. Idle, Amazon's launcher already does almost nothing (under 0.2% of
  one core). Its memory is code and data it keeps loaded, which a background restriction doesn't free.
- Fire OS also ignored `am set-standby-bucket … restricted`: as the home app it stays in the active bucket.
- **Conclusion:** the redirect plus the debloat is as far as a locked stick goes.

## 10. Known limits

- Graphics memory is about 9 MB above the old build at a fresh start; total RAM is still lower.
- Reinstalling an older build that lacks `WRITE_SECURE_SETTINGS` drops the grant;
  `build-and-install-firetv.sh` re-grants it.
- Amazon's home can still flash briefly on Home: Fire OS gives apps no earlier signal than its window.

## 11. Wishlist and fixes (Nov 5)

- **Bug hunt** (source review + REA on the APK): 4 bugs fixed and tested on the TV.
  - Stuck on Amazon's home after Wi-Fi + Home: the settings pass now works once and is rechecked after 0.6 s.
  - Tiles not updating after an install or removal: the launcher now listens for app changes.
  - Settings → Dock didn't move a lowered dock.
  - Focus went nowhere after Home with Settings open.
  - The manifest audit removed a leftover `usesCleartextTraffic`.
- **Shortcut tiles and banners**: a web page in TV Bro or a playlist in VLC; banners drawn with ImageMagick, looked up by name.
- **IPTV**: VLC alone can't pick a channel from a playlist on the TV.
  - The launcher now has a channel picker. It downloads the playlist (the only network use), merges spelling
    variants (CCTV1 / CCTV-1), and lists each channel's sources.
  - VLC needed media access granted once (`pm grant`).
- **TV / Guide button → channel picker.** On Fire OS 8 the TV key goes to Amazon's Live TV *service* by name, so no app
  can answer the `livetv://` link (unlike Fire OS 6). The accessibility service catches the key instead. Untested:
  injected keys don't reach accessibility services.
- **Tile menu**: hold OK or ☰. ADB can't simulate a long press, or write to the remote's input device (SELinux), so
  the ☰ route was used to test it.
- **Home without Amazon's flash.**
  - Fire OS logs `START … category.HOME … com.amazon.tv.launcher` within ~5 ms of the key.
  - Following the system log (READ_LOGS) cut Amazon home → launcher from a median of 173 ms to 45 ms, under a black
    accessibility overlay.
  - The log reader used 0 ms CPU in 5 minutes idle and 0.6 MB.
- **Ruled out with REA**: Fire OS 8's `CustomHomeButtonHandler` (`fosservices.jar`) does hand Home to an app that
  declares `com.amazon.metadata.CUSTOM_HOME` and holds `com.amazon.permission.RECEIVE_CUSTOM_HOME`. But
  `handleHomeKeyInteractive` only checks the app that is in front, so it can't make a launcher the Home target.

## 12. Harder to break (Dec 24)

Seven weeks later: a review of the launcher, and of what cleanyourtv did in the meantime (3.3 → 3.8; tv-vibehack has
nothing new). The real TV was off, so everything ran on a virtual Android TV 11, first with the old build to see the
defects, then with the new one.

**Defects found and fixed**

| What happened | Why | Now |
|---|---|---|
| With the NAS page open, Android ended its web engine to free memory: the launcher died with it, and so did the Home service | Nothing answered `onRenderProcessGone`, and then Android ends the whole app | The clock stays on screen and the page is tried again later. Launcher and service don't notice |
| After a **force stop** the Home service stayed off for good, marked as crashed | Android turns off a force-stopped app's accessibility services and only a computer could turn them on again | The launcher notices when it opens and takes its service out of Android's list and puts it back (it has the permission for the ADB switch already) |
| After one screensaver with the NAS page, the launcher kept 105–118 MB until the next reboot | A web view leaves its engine loaded in the process that opened it | Screensaver and page have a process of their own, which ends 2 s after them. The launcher stays at 42 MB on the virtual TV, 66 MB on the real one |
| Memory was never given back while an app was in front | Nothing reacted to Android's memory warnings | Low: the wallpaper goes. Critical: the tiles too (41 → 36 MB). Both are back when Home opens, with the focus where it was |
| The install and restore scripts erased other apps' accessibility services | They deleted the whole list | They only touch this launcher's entry |
| Going back to an earlier build restored only the first of the saved settings | `adb shell` inside `while read` swallowed the rest of the file: the same trap as in section 8 | Fixed, and tried from start to end |
| Every language change kept 1 MB for good, and every time the tiles were made again 20 KB each | `android:fontVariationSettings` on a text builds a font of its own (about 25 KB), and Android's caches keep it. Found with Google's `heap_profile` | Each weight is one font in `res/font`, shared by all texts. Same screens, pixel by pixel; 16 releases now cost 0.1 MB instead of 0.9, a language change 0.2 instead of 1 |
| After a force stop the install script said "Installed" and the Home service stayed off | Android had marked it as crashed, and the script only read the list of enabled services | It turns the service on, off and on, and waits until it really runs |
| Right at the end of a row jumped to the top bar | Android looks for the nearest view in that direction | Left and Right stay in the row |
| Clock screensaver in English, 12-hour, with the launcher in Italian | A screensaver doesn't inherit the launcher's language | It follows it |

**New**

- **Back on Home** opens the NAS page, any key closes it.
- **Snow** the first time Home opens each day from 8 December to 6 January, **confetti** on New Year's Day, and the
  greeting. The snow is cleanyourtv's (`SnowfallView`, MIT).
- **YouTube's tile glows red**: its colour was measured on a scaled-down picture that averaged to grey.
- Settings values and other small texts use a heavier weight: they were in the font's thinnest one.

**How it is checked from now on**

- `tools/virtual_tv.py` creates the virtual TV, installs the launcher and uses it: Home, Settings, screensaver, the
  page's crash, a force stop, memory, 600 random keys. Half a minute; GitHub runs it on every change.
- The Home key needed a trick. On Android TV it opens the stock launcher, which our service ignores. An empty app named
  like Amazon's home (`launcher/fakeamazon`) takes its place, so the redirect is tried as it works on the stick, log
  and cover included: from the key to the launcher in under a second.
- [`updating.md`](updating.md) says what to do when the launcher, the original projects, Fire OS or the libraries change.

**Left out of cleanyourtv 3.4–3.8**: themes and winter skins, app library, HDMI and single-model fixes, the Appstore
tile, and the "no internet" mark on the Wi-Fi button (at home the DNS blocker could trip Android's check, and the mark
would be wrong).

**On the real Fire TV** (25 December 2026, over ADB)

- Tiles, wallpaper, permissions, screensaver and the scheduled wake survived the update. No crash.
- Home from an app brings the launcher back in about 1.3 s. Fire OS settings open from the launcher's menu and stay open.
- Fire OS starts the screensaver in the new process. A key closes it, and 5 s later the process is gone with its 90 MB.
- The launcher uses **66 MB** after use, not the 42 of the virtual TV: 19 of them are graphics memory.
  One reading of the old build, just before the update, said 84.

- Back from Fire OS settings returns to the launcher's Settings. Tried by the owner with the real remote, because
  injected keys don't reach accessibility services.

Still to try with the remote: the TV key.
