# Rakshak crash investigation — evidence pending

**Status: BLOCKED — no code fix applied.** The emulator crash buffer contains a repeatable exception signature, but its reported source line does not contain a negative value in the matching source revision. Changing padding or adding a catch without resolving that mismatch would be a guess.

## Evidence collected

Device available: `emulator-5554`, Android 17 / API 37, package version 1.4.1 (`versionCode=6`). Only `Medium_Phone_API_37.0` is installed as an AVD; API 26, 30, 34, and 35 were unavailable.

| ID | Type and message | Time / frequency | Top app frame | Trigger |
|---|---|---|---|---|
| CR-001 | `java.lang.IllegalArgumentException: Padding must be non-negative` | 2026-12-19 16:51:06.091 and 16:51:11.903; 2 occurrences in the retained crash buffer, separate process PIDs | `HomeScreenKt$HomeScreen$1.invoke(HomeScreen.kt:117)` | Home screen composition; precise user action is not recorded |

Both traces continue through `RakshakScreenBackground(RakshakComponents.kt:53)`, `HomeScreen(HomeScreen.kt:104)`, and `RakshakNavigation.kt`. The stack signature is identical across both occurrences.

## Root cause status

The crash text suggests a negative padding value, but the trace points to `HomeScreen.kt:117`. In the repository source corresponding to the pre-redesign Home screen, that line is `Modifier.padding(top = 4.dp)`. In the current source, the corresponding content padding is the fixed positive `92.dp`. Neither explains a negative `Dp`. The crash log has no source mapping, APK hash, or user action, so the actual offending expression cannot be established from this evidence alone.

No fix has been applied and no regression test is claimed. Current Home and countdown screens launched during this investigation without a newly observed fatal exception, but this did not reproduce CR-001. Do not treat that smoke check as proof the crash is fixed.

## Other process / ANR evidence

- `dumpsys activity exit-info com.rakshak` showed package-update exits, force-stops, and one `OTHER KILLS BY SYSTEM / INVALID START`; it did not show a crash exit in the retained entries. These entries do not prove a service crash loop.
- `/data/anr` contained files timestamped around 17:49. Reading them was denied by the emulator production build; `adb root` is unavailable. The ANR subjects and stacks therefore remain unknown. No ANR is attributed to Rakshak from those filenames alone.
- The crash buffer contained other system/render-thread output; no additional distinct Rakshak Java fatal exception was identified.
- No API 26/30/34/35 runs, comprehensive flow exercise, monkey stress run, 50 countdown repetitions, 100 monitoring toggles, release smoke test, or ANR trace inspection was completed.

## Needed to continue

Please provide the crash from the exact device/build that still crashes, the action immediately before it, and the full `FATAL EXCEPTION` block. Capture it immediately after reproducing with:

```bash
adb logcat -b crash -b main -v threadtime -d
adb shell dumpsys activity exit-info com.rakshak
```

Include the phone/emulator model, Android version/API, Rakshak version, and whether the crash occurs when opening Home or after another action. If possible, provide the APK used at the time of the captured 16:51 traces; those traces predate the current installed build.

After the negative-padding caller is identified, the fix can be paired with a regression test. The crash recorder, service restart safeguards, permission-layer changes, StrictMode/lint gates, and stress suite are not implemented yet because the crash root cause remains unresolved.
