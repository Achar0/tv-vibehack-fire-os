# Working on this launcher

- Read `docs/updating.md` first: how to change, test and install the launcher, and how to follow the original projects.
- Test on the virtual TV (`tools/virtual_tv.py install`, then `check`). Never install on the real Fire TV without asking
  the owner: its ADB is normally off.
- Two processes: the screensaver and the NAS page run in `:page`, everything else in `com.gathin.tvhome`. A new activity,
  service or receiver in the manifest needs its `android:process`.
- Keep `versionCode` at 2 and `targetSdk` at 29 (reasons in `docs/updating.md`).
- Every text on screen is in `strings.xml` in four languages: `values`, `values-it`, `values-zh`, `values-de`.
- Small device, about 1.7 GB of RAM: measure memory before and after (`dumpsys meminfo com.gathin.tvhome`).
- **This repo is public.** `launcher/app/src/release/` (personal tiles, wake time), `backup/` and `local.properties` stay
  out of it. No device serials, names or addresses in docs and screenshots.
- After a change, update `README.md` and `docs/what-we-did.md`: what was wrong, why, and how it was measured.
