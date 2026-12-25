# Keeping the launcher up to date

What to do when something changes: the launcher itself, the projects it comes from, Fire OS, the libraries.

| Job | Where | When |
|---|---|---|
| Build, unit tests, a run on a virtual TV | `.github/workflows/launcher.yml` | every push and pull request that touches the launcher |
| News from cleanyourtv and tv-vibehack | `.github/workflows/upstream.yml` | Mondays, in one issue labelled `upstream` |
| Libraries and actions | `.github/dependabot.yml` | one pull request a month for each kind |

GitHub turns the Monday check off after 60 days without commits (Actions → *Upstream news* → *Enable workflow*).
`tools/upstream-news.sh` does the same check from a computer.

## Changing the launcher

Try it on the virtual TV first. It is Android TV 11, the Android under Fire OS 8, with an empty app in place of
Amazon's home, so the way back from the Home key is tried too.

```bash
tools/virtual_tv.py create     # once: downloads Android TV (about 4 GB on disk)
tools/virtual_tv.py start
tools/virtual_tv.py install    # after every change
tools/virtual_tv.py check      # half a minute: Home, Settings, screensaver, crashes, memory, 600 random keys
tools/virtual_tv.py shot home.png
tools/virtual_tv.py stop
```

The unit tests and lint: `cd launcher && ./gradlew :app:lintDebug :app:testDebugUnitTest` (JDK 17, Android SDK 34).

Things that are easy to break:

- **Two processes.** The screensaver and the NAS page run in `:page`, the launcher and its Home service in
  `com.gathin.tvhome`, so the page can neither take the launcher down nor leave its memory behind. A new activity,
  service or receiver in the manifest needs its `android:process` line.
- **`nas_page_url` and `network_security_config.xml`** name the same address. A unit test compares them.
- **`versionCode` stays 2.** An equal version installs over the one on the TV in both directions; a lower one would
  need a downgrade, which Fire OS refuses. That is what makes the rollback possible.
- **Fonts**: a weight is a file in `res/font` (`@font/outfit_500`), shared by every text. `fontVariationSettings` on a
  text builds a font of its own, and Android keeps it. A unit test looks for that.
- **Text** goes in `strings.xml` in English, Italian, Chinese and German.

If its memory grows, Google's [`heap_profile`](https://perfetto.dev/docs/data-sources/native-heap-profiler) says which
code holds it: on the virtual TV run `heap_profile android -n com.gathin.tvhome -d 40000`, meanwhile repeat the action
twenty times, and look at what was not freed. `dumpsys meminfo` only says how much. It took one run to find the fonts.

## Installing it on the Fire TV

1. On the TV: Settings → Device → ADB debugging, on.
2. `TV_HOST=<fire-tv-ip> tools/save-firetv.sh` keeps the launcher that is there now, and prints the command to go
   back to it.
3. `TV_HOST=<fire-tv-ip> launcher/build-and-install-firetv.sh`
4. Try what the virtual TV can't: the Home key from an app, Settings → Fire TV settings and Back, the remote's TV key,
   the screensaver after the idle time, the scheduled wake.
5. ADB off again, from the launcher's Settings.

**The signing key** is `~/.android/debug.keystore` on the computer that builds. Android accepts an update only from the
same key: without it the launcher has to be uninstalled first, and the order of the tiles, their names, the hidden ones
and the permissions are lost. Keep it in a backup. `launcher/app/src/release/` (personal tiles, wake time) is not in the
repo either.

## A new version of the original launchers

The `upstream` issue lists the commits that touched the launcher. Most are for other televisions.

1. Look at them: `git clone https://github.com/Gathin23/cleanyourtv`, then
   `git log -p v3.8.0..v3.9.0 -- launcher/app/src/main/java`.
2. Worth taking: crashes, memory, focus, the Home redirect, Fire OS, and what is nice on a stick. Not for this one:
   HDMI inputs, single TV models, themes and add-ons ([why](wishlist.md)).
3. The two codebases have drifted apart, so a commit rarely applies as it is: take the idea, add a test, and say in the
   class comment and in the README where it comes from (MIT).
4. Write the new version in [`upstream-reviewed.txt`](upstream-reviewed.txt) and close the issue.

## A big Fire OS update

An update can turn disabled Amazon packages back on. On one stick of this model with about 50 packages disabled,
Settings and most apps stopped opening after an update, so:

1. Before it, turn everything back on:

   ```bash
   grep -vE '^\s*(#|$)' examples/amazon-fire-tv-stick-4k-aftkm/debloat.txt | sed -E 's/\s+#.*$//' |
     while read -r p; do adb -s <fire-tv-ip>:5555 shell pm enable "$p" </dev/null; done
   ```

2. After it, run the list again ([fire-tv.md](fire-tv.md), step 2) and install the launcher again.
3. If the Home key stays on Amazon's home, Amazon has probably renamed its screen. Press Home and look at
   `adb logcat -d -s ActivityTaskManager:I | grep category.HOME`: the name after `cmp=` is what
   `TvAccessibilityService.isAmazonHome` and `HomeLog` look for.

## Libraries and build tools

- A Dependabot pull request can be merged when *Launcher* is green: it has been built, tested and used on the virtual TV.
- Big jumps are left out of it. The Android Gradle plugin and Gradle go up together
  ([which goes with which](https://developer.android.com/build/releases/gradle-plugin#updating-gradle)); the new
  Gradle's checksum goes in `launcher/gradle/wrapper/gradle-wrapper.properties` (`distributionSha256Sum`).
- `targetSdk` stays 29. A higher one brings rules made for phones (background starts, exact alarms, package
  visibility) and nothing the launcher needs.
