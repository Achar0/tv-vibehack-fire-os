# tv-vibehack for Fire OS

A clean, Apple TV–style home screen that actually takes over **Home on an Amazon Fire TV Stick**,
plus an ad-free debloat list for it.

This is an alternative version built on two projects:

- [**benfirad/tv-vibehack**](https://github.com/benfirad/tv-vibehack): the launcher this repo was forked from.
- [**Gathin23/cleanyourtv**](https://github.com/Gathin23/cleanyourtv): the original project tv-vibehack forked.

Both are MIT-licensed; so is this. The original README is kept in [`docs/upstream-README.md`](docs/upstream-README.md).

Tested on a Fire TV Stick 4K (`AFTKM`), Fire OS 8.1.8.2 (Android 11).

| Home | Dock |
|---|---|
| ![Home screen, dock lowered](docs/images/home.jpg) | ![Dock raised, glass highlight on a tile](docs/images/dock.jpg) |
| **Settings: Device** | **Settings: Appearance** |
| ![Two-pane settings, Device: Debug ADB switch](docs/images/settings-device.jpg) | ![Two-pane settings, Appearance: wallpaper, dock, top bar, language](docs/images/settings-appearance-en.jpg) |
| **中文** | **Clock screensaver** |
| ![Settings in Simplified Chinese](docs/images/settings-zh.jpg) | ![Clock screensaver](docs/images/screensaver.jpg) |

## What it does on Fire OS

- **Takes Home back from Amazon.** Fire OS won't let another app become the default home and protects
  its own launcher, so an accessibility service brings this launcher to the front whenever Amazon's home
  appears.
  - The switch happens at once, with no window animation. The launcher has focus about 0.28 s after
  Amazon's home starts (was 0.89 s).
  - Pressing Home makes Android hold every app's start for 5 s. During that wait the launcher shows its last frame over Amazon's home, and remote keys are ignored.
  - Fire OS keeps the Home key itself from apps (checked with a key-logging build: Down, Right and Back
  arrive, Home never does), so Amazon's window appearing is the earliest possible signal.
- **Fire OS settings still open.** Fire OS opens Settings through Amazon's home, so the launcher lets
  that one pass through.
  - Back from Fire TV settings or Wi-Fi returns to the launcher's Settings panel; Home goes to the home screen.
- **Two-pane Settings** with a hierarchy: Device / Appearance / About.
  - **Debug ADB is a real switch.** It flips `adb_enabled` directly (the install script grants
  `WRITE_SECURE_SETTINGS`).
  - Without that permission, it opens Amazon's Developer Options straight on the Debug ADB row. That
  screen was found by reverse-engineering Amazon's Settings app.
- **Clock screensaver** replaces Amazon's, using the same idle timer. It shows a page of your own when it can be reached (here the home NAS's; `nas_page_url` in `config.xml`), and the clock otherwise. Back on Home opens the same page until the next key.
- **Phone control**: Settings > Appearance > Phone control shows a QR. The page it opens reorders, renames and hides tiles and types into the field selected on the TV, with Amazon's keyboard hidden while the page is open. Local network only, plain HTTP, random code in the address; it stops after 30 idle minutes.

  <img src="docs/images/phone-control.png" width="260" alt="Phone page with a text box and a list of apps with move and hide buttons">

- **Scheduled wake** (off by default): at the time set in `config.xml` the stick wakes the television over HDMI-CEC and opens that page, unless another app is in use. After 90 minutes without a key press it goes back to standby (`WakeSchedule`, `TvPageActivity`).
- **Launcher language**: English, Italiano, 中文 (Simplified), independent of the TV's language. Clock and dates follow it.
- **Apple TV–style motion**: critically damped springs, a slight tilt toward the D-pad direction,
  press-in on OK. Only transform and opacity are animated, and the TV's animation scale is respected.
- **Holidays**: a few seconds of snow the first time Home opens each day from 8 December to 6 January, confetti on New Year's Day, and a greeting. Settings → Appearance → Holiday snow turns it off. The snow comes from cleanyourtv.
- **Small**: release build with R8 and resource shrinking, **≈ 0.95 MB** (the debug build is 5.5 MB).
  Network use: the IPTV picker's playlist download and the NAS page on the local network.
- **Debloat list** for the AFTKM: [`examples/amazon-fire-tv-stick-4k-aftkm/debloat.txt`](examples/amazon-fire-tv-stick-4k-aftkm/debloat.txt).
  - 58 packages, disabled and never uninstalled: the original 21 plus 37 from cleanyourtv's list for the same model.
  - Amazon's own home can't be removed on a locked stick: [why](docs/what-we-did.md#9-can-amazons-home-be-removed-nov-4).

## Since Dec 24

Tried on a virtual TV with Android 11, before and after ([how](docs/what-we-did.md#12-harder-to-break-dec-24)):

- **The page can no longer take the launcher down.** When Android ended the page's web engine to free memory, the whole
  launcher ended with it, Home service included. Now the clock is what's left on screen.
- **The Home service comes back by itself** after a force stop, once the launcher is opened. Before, Home stayed Amazon's until
  a computer turned the service on again. Other apps' accessibility services are left alone, also by the install scripts.
- **Memory goes back to the app in front.** The page runs in a process of its own, which ends with it: after one
  screensaver the launcher uses 42 MB instead of 105 or more (virtual TV; 66 MB on the real stick). When the TV runs short, it also gives up its wallpaper and tiles.
- **Every change is tried on a virtual TV** ([`tools/virtual_tv.py`](tools/virtual_tv.py)), here and on GitHub, with a stand-in
  for Amazon's home. How to keep the project up to date: [`docs/updating.md`](docs/updating.md).

## Since Nov 5

- **Shortcut tiles** (`shortcuts` in `config.xml`): a web page or stream as its own tile, e.g. a web page in TV Bro.
- **IPTV channel picker**: the IPTV tile (or the remote's TV / Guide button) lists a playlist's channels by group.
  OK plays in VLC, Right tries the next source, Back from VLC returns to the list.
- **Tile menu** (hold OK or ☰ on a tile): Move (also changes the dock), Hide, App info, Uninstall.
  Settings → Appearance → Hidden apps brings hidden tiles back.
- **Home without Amazon's flash**: the system log triggers the redirect under a black cover.
  Amazon home → launcher went from a median of 173 ms to 45 ms, at no measurable CPU cost.
- **Top shelf** (the focused dock app's name in large type), an optional **stats line** (free RAM and storage),
  and **phone-only apps** you installed.
- Fixes: stuck on Amazon's home after Wi-Fi + Home, tiles not updating after installs, dock depth, focus after Home.
- Details: [`docs/what-we-did.md`](docs/what-we-did.md#11-wishlist-and-fixes-nov-5), wishlist status in [`docs/wishlist.md`](docs/wishlist.md).

## Compared with cleanyourtv

cleanyourtv (v3.8, checked against its code on Dec 24) is the far bigger project: hundreds of TV models, 36 languages, themes and
add-ons. This version is for one Fire TV Stick, and goes further there.

| | cleanyourtv 3.8 | This version |
|---|---|---|
| **Scope** | Any Android / Google TV; Fire TV debloat lists for many models | Fire TV Stick 4K (AFTKM), one owner's setup |
| **Home on Fire TV** | On Fire OS 8 with `stock_home_redirect`, which reacts to Amazon's window (since [PR #3276](https://github.com/Gathin23/cleanyourtv/pull/3276), sent from here) | Also follows the system log, so it reacts before that window, behind the launcher's last frame |
| **Fire OS settings from the launcher** | Opens Amazon's screen directly | Pass-through; Back returns to the Settings panel |
| **Settings on the TV** | Hold OK on Settings → launcher settings page | Two-pane panel: Device / Appearance / About |
| **ADB on/off** | Through the TV's own menus | One switch in Settings (`WRITE_SECURE_SETTINGS`); falls back to Amazon's Debug ADB screen |
| **Languages** | 36, follows the TV, right-to-left for Hebrew | 3 chosen in the launcher (en / it / zh) + German strings from tv-vibehack |
| **Themes / module cards / add-ons** | Yes (35 themes, cards, add-ons) | No |
| **App library** | Yes | Hidden apps in Settings |
| **Tile menu (hold OK)** | Move, dock, App info, Remove | Move, Hide, App info, Uninstall; also from a phone |
| **Inputs (HDMI / AV / Live TV)** | Yes | Hidden: a stick has none |
| **Clock screensaver** | Drifting clock | Clock with a slow colour glow; replaces Amazon's |
| **Size** | ≈ 609 KB | ≈ 0.95 MB (includes 1376×768 wallpapers) |
| **Network permission** | None | Yes: the page, the IPTV playlist, phone control |
| **Rollback** | `tools/restore.*` | Same, plus [`tools/save-firetv.sh`](tools/save-firetv.sh): keeps the installed build, with a script that puts it back |

**In short:** on any Android or Google TV, use cleanyourtv. On a Fire TV Stick with Fire OS 8 both give you the home
screen back; this one is made for it.

## Compared with tv-vibehack

[benfirad/tv-vibehack](https://github.com/benfirad/tv-vibehack) is the base: this repo starts from its `main`
and holds everything in it (nothing new there since 2026-10-19).

| | tv-vibehack `main` | This version |
|---|---|---|
| **Builds as-is** | No: duplicate image resources break the build (fixed here, sent as [PR #1](https://github.com/benfirad/tv-vibehack/pull/1)) | Yes |
| **Fire TV** | Not supported: Home stays Amazon's | Home override through an accessibility service, Settings pass-through, Back handling, AFTKM debloat list (sent as [PR #5](https://github.com/benfirad/tv-vibehack/pull/5)) |
| **Settings** | One overlay of button groups: top bar style, dock level, wallpaper, Fire OS shortcuts | Two panes with a hierarchy: Device / Appearance / About |
| **ADB** | Only through the TV's own menus | On/off switch in Settings, falls back to Amazon's Debug ADB screen |
| **Top bar** | Calendar, Wi-Fi, Settings pills | Wi-Fi, Settings (calendar removed) |
| **Stremio** | Shelf with five sample banners | Removed |
| **Screensaver** | `ClockDream` class present but not registered, so it can't be chosen | Registered and set as the system screensaver by the install script |
| **Languages** | English, German | English, Italiano, 中文 chosen in Settings (German strings kept) |
| **Motion** | Duration-based focus animations | Critically damped springs, tilt toward the D-pad direction, press-in on OK; respects the TV's animation scale |
| **Focus highlight** | Could appear above the dock for a moment on Down from the top bar | Waits until the dock has settled |
| **Release build** | No shrinking (≈ 3.5 MB) | R8 + resource shrinking, wallpapers recompressed: ≈ 0.95 MB |
| **Permissions** | Includes INTERNET | INTERNET for the page, the IPTV playlist and phone control; WRITE_SECURE_SETTINGS (ADB switch, repairing the Home service) and READ_LOGS (Home without Amazon's flash), both granted by the install script |
| **Tests** | None | Unit tests for the logic (more than 120) and a run on a virtual TV, on every change |
| **Rollback** | `tools/restore*` | Plus [`tools/save-firetv.sh`](tools/save-firetv.sh) before an update and its `rollback-firetv.sh` to go back |

## Install (Fire TV)

1. On the TV: Settings → My Fire TV → About → press OK on the device name 7 times → Developer Options →
   **ADB debugging** on.
2. Debloat: see [`docs/fire-tv.md`](docs/fire-tv.md).
3. Build and install (JDK 17, Android SDK 34):

   ```bash
   TV_HOST=<fire-tv-ip> launcher/build-and-install-firetv.sh
   ```

   It builds the release APK, installs it, grants `WRITE_SECURE_SETTINGS`, sets the Clock screensaver
   and enables the Home override.
4. Turn ADB off afterwards: Settings → Device → Debug ADB.

Updating it later: [`docs/updating.md`](docs/updating.md).

Personal choices live in [`launcher/app/src/main/res/values/config.xml`](launcher/app/src/main/res/values/config.xml):
dock apps, hidden apps, columns.

## Wallpapers

The two built-in wallpapers (`launcher/app/src/main/res/drawable-nodpi/wallpaper_day.jpg` and
`wallpaper_night.jpg`) come from tv-vibehack, only recompressed here. They show characters from
*The Amazing World of Gumball*, which belongs to Cartoon Network / Warner Bros. Discovery. They are fan art:
not covered by this repo's MIT licence, and not ours to license. If you build on or redistribute this, replace
them with your own images (same file names, 16:9 JPEG).

## How it was made

The full account, including measurements, the upstream contributions and what is still open, is in
[`docs/what-we-did.md`](docs/what-we-did.md).
