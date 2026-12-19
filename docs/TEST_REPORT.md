# Rakshak test and verification report

**Status: NO-GO for launch verification.** The synthetic matrix reproduced one false alarm at High sensitivity, and the work stopped at that behavior decision as requested. No production code, detection thresholds, alert behavior, or UI was changed for this test task. The existing user changes elsewhere in the workspace were left untouched.

## Architecture note

- `MonitoringService` registers accelerometer and gyroscope sensors at FASTEST, falling back to 100 Hz. It sends total acceleration in g, gyro magnitude, speed, vehicle state, and desk/dock state to the pure `DetectionEngine`. The engine caps sample delta at 80 ms and ignores its first 2 seconds.
- Sensitivity settings are Low / Medium / High. Free-fall limits are `<0.38g/280ms`, `<0.45g/180ms`, `<0.50g/140ms`. Impact limits are `5.0g`, `4.0g`, `3.2g`; impact confirmation checks 5–10 seconds after impact and stillness (`0.88–1.12g`, gyro `<0.12`) for 6/5/4 seconds or sufficient rotation. Crash limits are `5.2g`, `4.2g`, `3.4g`; a driving signal plus speed drop or stop and stillness/tumbling is required.
- Settings affecting detection are sensitivity, Free fall detection, Falls with impact, and Vehicle crash detection. Impact/crash countdown is configured as 15/30/45 seconds (default 30); free-fall countdown is 10 seconds. SOS requires a 2-second hold. Cancelled free-fall detection is suppressed for 20 seconds.
- Automatic sensor alerts flow `MonitoringService → AlertController → AlertService → CountdownActivity` and the send stage in `AlertService`. Manual SOS and Home's test alert also enter the alert pipeline. Alert expiry sends SMS; call action opens the dialer (the user places the call). AlertService has a dry-run path that records a preview instead of sending.
- Permissions include SMS, call, location, foreground-service notifications and (depending on Android version) background location, activity recognition, full-screen intent and exact-alarm access. The manifest does not request INTERNET.

## Accuracy matrix

The JVM scenario oracle was evaluated across all eight combinations of free-fall / impact / crash toggles, for each sensitivity. “Match” means expected and observed alert/no-alert agreed for all applicable toggle combinations. The bed scenario is expected to produce no alert for every sensitivity and toggle combination.

| Synthetic scenario | Low | Medium | High |
|---|---:|---:|---:|
| Resting on table | Match | Match | Match |
| Walking | Match | Match | Match |
| Running | Match | Match | Match |
| Climbing stairs | Match | Match | Match |
| Sitting down hard | Match | Match | Match |
| Phone tossed onto bed (160 ms low-g, 1.6g landing) | Match | Match | **False alarm** |
| 500 ms free-fall + 2g | Match | Match | Match |
| 500 ms free-fall + 4g | Match | Match | Match |
| 500 ms free-fall + 6g | Match | Match | Match |
| 500 ms free-fall + 10g | Match | Match | Match |
| 500 ms free-fall + 15g | Match | Match | Match |
| 500 ms free-fall + 32g | Match | Match | Match |
| 1,000 ms free-fall + 2g | Match | Match | Match |
| 1,000 ms free-fall + 4g | Match | Match | Match |
| 1,000 ms free-fall + 6g | Match | Match | Match |
| 1,000 ms free-fall + 10g | Match | Match | Match |
| 1,000 ms free-fall + 15g | Match | Match | Match |
| 1,000 ms free-fall + 32g | Match | Match | Match |
| 1,500 ms free-fall + 2g | Match | Match | Match |
| 1,500 ms free-fall + 4g | Match | Match | Match |
| 1,500 ms free-fall + 6g | Match | Match | Match |
| 1,500 ms free-fall + 10g | Match | Match | Match |
| 1,500 ms free-fall + 15g | Match | Match | Match |
| 1,500 ms free-fall + 32g | Match | Match | Match |
| Fall impact followed by no movement | Match | Match | Match |
| Fall impact followed by normal movement | Match | Match | Match |
| Vehicle crash, 5g | Match | Match | Match |
| Vehicle crash, 10g | Match | Match | Match |
| Vehicle crash, 15g | Match | Match | Match |
| Hard braking | Match | Match | Match |
| Speed bump / pothole | Match | Match | Match |
| Door slam | Match | Match | Match |
| Phone dropped in a car | Match | Match | Match |
| Sensor dropout / gap | Match | Match | Match |
| Duplicate timestamps | Match | Match | Match |
| Very noisy data | Match | Match | Match |
| Sensor delivering zeros | Match | Match | Match |
| Isolated spike above 30g | Match | Match | Match |
| Slow tumbling | Match | Match | Match |

| Sensitivity | True alerts caught | Missed detections | False alarms |
|---|---:|---:|---:|
| Low | 120 | 0 | 0 |
| Medium | 130 | 0 | 0 |
| High | 130 | 0 | 4 |

Counts aggregate the eight toggle combinations for each scenario and sensitivity. The four High false alarms are the same bed-drop stream under the four combinations where free-fall detection is on. These are synthetic rule checks, not estimates of real-world accuracy.

## Bug report

### RAK-TEST-001 — Bed drop starts an alert at High sensitivity

- **Severity:** Major (false alert may start a countdown and can proceed to alert sending if not cancelled).
- **Reproduction:** Run `:app:testDebugUnitTest`, specifically `SyntheticScenarioMatrixTest.scenarioOutcomesMatchCurrentDetectorRulesAcrossSensitivityAndToggles`. Feed the generated 160 ms stream below `0.50g`, followed by a `1.6g` landing, with sensitivity High and Free fall detection enabled. Observed event: `FREE_FALL`. Reproduces whether Falls with impact and Vehicle crash are on or off.
- **Root cause:** [`DetectionEngine.kt`](../app/src/main/java/com/rakshak/detection/DetectionEngine.kt#L64) emits `FREE_FALL` as soon as the configured low-g duration is reached. This path does not wait for a qualifying impact or impact confirmation. High sensitivity's 140 ms duration is crossed by the 160 ms bed-drop stream.
- **Proposed options:** (A) Keep immediate free-fall alerts, accepting this false-alarm risk; or (B) require a later qualifying impact / confirmation before starting an alert, which reduces bed-drop alarms but delays or suppresses alerts for genuine falls without a hard impact. Another product choice is to adjust sensitivity thresholds, which also changes genuine-fall detection. No option was applied.
- **Decision needed:** Choose which behavior to implement before changing production code.

## Verification status

| Area | Result | Evidence / limit |
|---|---|---|
| Existing JVM unit suite | **FAIL** | 31 tests executed; 30 passed and the scenario matrix failed on the four High bed-drop toggle cases. |
| Free-fall duration boundary tests | PASS | Included in the 30 passing JVM tests; below/above duration checked at each sensitivity. |
| Synthetic detector matrix | **FAIL** | 39 scenarios × 3 sensitivities × 8 toggle combinations; confusion counts above. |
| Injectable production seams / alert-pipeline fakes | NOT DONE | Stopped on the reproduced behavior decision; only test-source scenario helpers and fakes were added. No production seam changes. |
| Debug simulator panel and dry-run end-to-end | NOT DONE | Stopped before adding debug-source code. |
| Compose / instrumented / CountdownActivity UI tests | NOT RUN | No such setup was added or run. |
| Emulator background, Doze, reboot, permission, SMS/call tests | NOT RUN | No connected device matrix was run. |
| `lint` | NOT RUN | — |
| `assembleRelease` / minification | NOT RUN | Debug-only exclusion is therefore not verified. |
| Release privacy/logging / battery / leak checks | NOT RUN | Requires release and device verification. |
| Manifest INTERNET check | PASS | No INTERNET permission found in the app manifest. |

Run the JVM suite with:

```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

The project does not contain the requested `scripts/emulator_crash_test.sh`; that shell script is not useful on the current Windows setup without a POSIX shell. The emulator can be exercised later with equivalent PowerShell commands or under WSL. No debug simulator was added.

## Known virtual-test limits and manual device check

Synthetic sensor streams cannot reproduce real phone vibration, sensor placement and OEM filtering, battery-killer behavior, real SIM SMS delivery, real call placement, or GPS accuracy. After the behavior decision and remaining test setup are complete, on a real phone: enable Test mode, use “Test an alert”, lock the screen, leave Rakshak in the background for 30 minutes, trigger the test, then verify the full-screen countdown and receipt of SMS by saved contacts.

## Pre-launch checklist

- [ ] Resolve RAK-TEST-001 and rerun the matrix.
- [ ] Verify permission rationale and graceful denial flows on target Android versions.
- [ ] Confirm India emergency number 112 and the 30-second default impact/crash countdown.
- [ ] Confirm `versionCode` / `versionName` and release signing configuration.
- [ ] Build and exercise the minified release APK; confirm debug simulator is absent.
- [ ] Review privacy policy and on-device handling of contacts / Medical ID.
- [ ] Document sideload distribution and Play Protect warning options for users.

## Top risks found

1. High-sensitivity free-fall alerts can be triggered by a phone tossed onto a bed.
2. Synthetic detector accuracy does not establish real-world sensitivity or false-alarm rates.
3. SMS delivery while backgrounded, in Doze, or after OEM process restrictions was not verified.
4. Release minification, permissions, boot recovery, and full-screen countdown behavior were not verified.
5. Real SIM, GPS, call, and battery behavior require physical-device testing.
