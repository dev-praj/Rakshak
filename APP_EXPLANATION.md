# Rakshak App: Detailed Explanation

## 1. Overview

Rakshak is a native Android safety application for detecting possible falls and vehicle crashes, starting a cancellable emergency countdown, and notifying trusted people by SMS. It is written in Kotlin and built with Jetpack Compose.

The app is device-first:

- Emergency contacts, medical details, and delivery records are stored locally.
- Settings are stored locally in Jetpack DataStore.
- No application backend, analytics SDK, account system, or cloud database is visible in the project.
- Emergency SMS messages use the phone's cellular SMS service.
- Emergency calls use the Android telephony dialer.
- Optional location, activity recognition, sensor, notification, alarm, and battery permissions extend the app's capabilities.

The application ID is `com.rakshak`, the minimum SDK is Android 8.0 (API 26), and the target/compile SDK is API 35.

## 2. Application Purpose

Rakshak provides four main experiences:

1. **Continuous monitoring** for free-fall, impact-related falls, and possible vehicle crashes.
2. **Manual SOS** activation through a two-second press-and-hold control.
3. **Alert countdown** and cancellation, with a preview mode that does not send a real alert.
4. **Emergency delivery and follow-up**, including location links, medical information, SMS delivery status, and movement updates.

An accident detector is advisory, not a guarantee. Android sensors, vehicle activity APIs, GPS quality, device position, and phone-model behavior can all produce missed detections or false detections.

## 3. Technology and Libraries

### UI

- Kotlin
- Jetpack Compose
- Material 3
- Compose Navigation
- Compose Activity integration

### Android and Device APIs

- Accelerometer and gyroscope sensors
- Google Fused Location Provider
- Activity Recognition
- SMS and telephony services
- Exact alarms
- Foreground services
- Notifications and full-screen alert intents
- Text-to-speech, vibration, and alarm audio
- Boot and process-recovery broadcasts
- WorkManager watchdog

### Local Storage

- Room database for contacts, medical profile, alert events, and SMS delivery records
- DataStore Preferences for runtime settings and monitoring heartbeat

### Dependencies

The most important dependencies declared in `app/build.gradle.kts` are:

- Compose BOM `2024.12.01`
- Activity Compose `1.10.0`
- Material 3
- Navigation Compose `2.8.5`
- Lifecycle Compose `2.8.7`
- WorkManager `2.10.5`
- Coroutines `1.9.0`
- Google Play Location `21.3.0`
- DataStore Preferences `1.1.2`
- Room `2.6.1`

Room classes are generated with KSP. Java and Kotlin targets are set to Java 17.

## 4. Project Structure

```text
app/src/main/java/com/rakshak/
├── MainActivity.kt
├── RakshakApplication.kt
├── alerts/
│   ├── AlertController.kt
│   ├── AlertService.kt
│   ├── AlertState.kt
│   └── CountdownActivity.kt
├── data/
│   ├── Models.kt
│   ├── Preferences.kt
│   └── RakshakDatabase.kt
├── detection/
│   └── DetectionEngine.kt
├── monitoring/
│   ├── MonitoringRecovery.kt
│   ├── MonitoringService.kt
│   ├── MonitoringStateMachine.kt
│   ├── RakshakLog.kt
│   └── SensorStream.kt
├── navigation/
│   └── RakshakNavigation.kt
└── ui/
    ├── screens/
    │   ├── ContactsScreen.kt
    │   ├── HomeScreen.kt
    │   ├── OnboardingScreen.kt
    │   └── ProfileSettingsScreens.kt
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```

Generated and build output directories under `app/build/` are not source code. They are produced by Gradle and Android Studio.

## 5. Application Startup

`RakshakApplication` owns two application-level resources:

- A singleton Room database.
- A singleton preferences repository.

During application startup, it initializes `MonitoringRecovery`, which:

- Creates the recovery notification channel.
- Installs an uncaught-exception handler.
- Enqueues a 15-minute WorkManager watchdog.
- Restarts foreground monitoring if monitoring was enabled before the application process stopped.

`MainActivity` is the launcher activity. It:

- Applies the app's Compose theme.
- Opens navigation.
- Handles recovery intents that restart monitoring or open Android's full-screen-intent settings.

## 6. Navigation and Screens

`RakshakNavigation` uses Compose Navigation and a bottom navigation bar.

### Onboarding

The onboarding flow explains:

- The monitoring concept.
- Emergency contacts.
- Optional medical information.
- Alert cancellation control.

After the information pages, it requests:

- SMS
- Phone calls
- Fine location
- Background location
- Activity recognition
- Notifications

Users may skip permissions. The app continues, but related features are limited. Android 12 and older permission behavior differs from Android 13 and newer behavior.

The onboarding completion flag is stored in the app settings and determines whether onboarding or Home is the start route.

### Home

Home provides:

- A monitoring switch.
- A live 64-sample accelerometer waveform.
- Current g-force readout.
- Alert test controls.
- A press-and-hold manual SOS control.
- A link to delivery status.

The live ring graph comes from `SensorStream`, which is updated by `MonitoringService`.

The manual SOS requires a press lasting two seconds. Test mode makes the countdown use the test/dry-run path instead of real SMS or call actions.

### Emergency Contacts

The contacts screen allows up to five contacts.

Supported actions:

- Add a contact manually.
- Pick a contact from the Android contacts provider.
- Edit or delete a contact.
- Change priority with arrow controls or vertical drag.
- Send an explicit test SMS.

Numbers must use international format, for example `+919876543210`. Phone contacts are transformed into a `+91` Indian number by the current implementation.

Contact priority is persisted in the `priority` field and sorted in ascending order.

> The per-contact “Send test message” action sends a real SMS. It is deliberately not the same as an in-app countdown test.

### Medical ID

The Medical ID screen stores:

- Name
- Blood group
- Allergies
- Medical conditions
- Medications
- Home address

The Room profile has a fixed primary key of `1`, so it is a single local profile rather than one profile per account.

This profile is included in emergency SMS text when available.

### Settings

Settings can configure:

- Low, medium, or high sensitivity.
- 15-, 30-, or 45-second impact/crash countdown.
- Free-fall detection.
- Impact/fall detection.
- Vehicle-crash detection.
- Location follow-up interval.
- SMS subscription/SIM.
- Emergency number: `112` or `108`.
- Test mode.
- Exact alarms.
- Background/battery optimization behavior.
- Delivery-status access.

Not every setting is active unless the corresponding feature, permission, or hardware exists.

### Delivery Status

The delivery screen shows the latest Room `DeliveryRecord` rows:

- Recipient name and number
- Sending status
- Timestamp
- Attached latitude and longitude
- Location accuracy

Possible states include sending, sent, delivered, queued, and permission/SIM failures.

## 7. Data Model

### EmergencyContact

Room table: `emergency_contacts`

- Auto-generated ID
- Name
- International phone number
- Priority

### MedicalProfile

Room table: `medical_profile`

- Fixed ID `1`
- Name
- Blood group
- Allergies
- Conditions
- Medications
- Home address

### AlertEvent

Room table: `alert_events`

- Trigger type
- Outcome
- Creation time

The latest 50 alert events are exposed in the DAO.

### DeliveryRecord

Room table: `delivery_records`

- Recipient name
- Recipient number
- Status
- Send time
- Optional location latitude
- Optional longitude
- Optional accuracy

The database is named `rakshak.db`, version 2. The migration from version 1 to 2 creates `delivery_records`.

`allowBackup=false` means Android backup should not copy the app's data.

## 8. Preferences

The DataStore file is `rakshak_settings`. It stores:

| Setting | Default | Allowed or typical values |
|---|---:|---|
| Monitoring | Off | Boolean |
| Sensitivity | Medium | Low, Medium, High |
| Impact countdown | 30 seconds | 15, 30, 45 |
| Free-fall detection | On | Boolean |
| Impact/fall detection | Off | Boolean |
| Vehicle-crash detection | Off | Boolean |
| Location update interval | 60 seconds | 60, 120, 300 |
| Test mode | Off | Boolean |
| Emergency number | 112 | 112, 108 |
| SMS subscription | Default SMS SIM | -1 or Android subscription ID |
| Monitoring heartbeat | 0 | Milliseconds since epoch |

The monitoring heartbeat is written every 30 seconds while `MonitoringService` is active.

## 9. Monitoring Architecture

The monitoring flow is:

```text
Foreground monitoring enabled
        |
        v
MonitoringService
        |
        +-- Accelerometer samples
        +-- Gyroscope samples
        +-- Fused GPS speed
        +-- Activity Recognition
        |
        v
DetectionEngine
        |
        +-- No event -> continue monitoring
        |
        +-- Event -> MonitoringStateMachine
                          |
                          v
                   AlertController
                          |
                          v
                     AlertService
                          |
                          v
                    CountdownActivity
```

### MonitoringService

`MonitoringService` is a foreground service with health and location service types.

It:

- Registers accelerometer and gyroscope listeners.
- Uses a dedicated sensor handler thread.
- Requests balanced GPS updates for speed.
- Requests Android activity updates every five seconds.
- Updates a 30-second heartbeat.
- Reads monitoring and detection settings continuously.
- Rebuilds the detector when settings change.
- Schedules recovery if it is unexpectedly destroyed.

The Android sensor timestamp is converted into elapsed-realtime milliseconds and passed to the detector. This avoids using UI callback delay as the detector's timing source.

The service uses high-rate sensor sampling when permitted, with a 100 Hz fallback.

### Live Sensor Stream

`SensorStream` stores the latest 64 acceleration values and publishes trace updates at no more than roughly 30 FPS. It also provides the guard-ring waveform on Home.

If the alert state resets, the monitoring detector and sensor trace are reset to prevent stale samples from affecting the next alert.

## 10. Detection Engine

`DetectionEngine` is a pure, replayable in-memory detector. It receives total acceleration in g-force and gyroscope magnitude in radians per second.

The engine is intentionally conservative in several places:

- A two-second startup grace period ignores initial samples.
- Desk/docked vibration is ignored.
- Alert cancellation suppresses free-fall detection for 20 seconds.
- Only one shared alert state is accepted at a time.

### Free Fall

The app considers acceleration below `0.5 g` to be low-g motion.

It starts a free-fall timer while low-g motion continues. Detection windows are:

- High sensitivity: 120 ms
- Medium: 150 ms
- Low: 250 ms

The implementation also requires a 150 ms observed low-g duration. The theoretical 30 cm fall comment explains that the shorter observed window is used to tolerate sensor filtering and missed samples.

### Impact Fall

Impact fall detection can be enabled separately.

The detector:

- Records an active free-fall period.
- Waits for impact between 3.0 g and 4.5 g, depending on sensitivity.
- Watches for stillness afterward.
- Cancels impact candidates if pickup-like movement occurs soon afterward.
- Emits `IMPACT_FALL` after stillness for approximately five seconds within a five-to-ten-second window after impact.

This feature upgrades an existing free-fall countdown when free-fall detection is also enabled.

### Vehicle Crash

Vehicle crash detection is enabled separately.

It considers the user to be driving if:

- Android Activity Recognition says `IN_VEHICLE`, or
- GPS speed is above 30 km/h.

A high-g sample becomes a crash candidate. The engine then waits for:

- Speed below 5 km/h, and
- A still phone, and
- Three seconds of stillness.

The candidate expires after five seconds.

### Manual SOS

Manual SOS bypasses sensor thresholds. It requires a separate hold gesture on the Home button and is converted into the `MANUAL_SOS` trigger type.

## 11. Detection Sensitivity

| Sensitivity | Impact threshold | Free-fall window |
|---|---:|---:|
| Low | 4.5 g | 250 ms |
| Medium | 3.5 g | 150 ms |
| High | 3.0 g | 120 ms |

Higher sensitivity means lower g-force thresholds and a shorter low-g duration. It may increase both detection speed and false positives.

## 12. Alert State Machine

`MonitoringStateMachine` is the shared gate that prevents overlapping alerts.

States:

1. `MONITORING`
2. `COUNTDOWN`
3. `SENDING`
4. `FOLLOW_UP`

Rules:

- A trigger is accepted only from `MONITORING`.
- The alert changes to `COUNTDOWN`.
- The countdown changes to `SENDING` before SMS delivery.
- Delivery may change to `FOLLOW_UP` if location updates remain enabled.
- Cancellation or completion returns to `MONITORING`.
- Returning to monitoring increments a reset generation so detectors and buffers can be rebuilt.

Unit tests cover cancellation, successful send, failed send, denied SMS permission, and trigger reset behavior.

## 13. Alert Countdown

`AlertController.begin` is the normal entry point for alerts.

It:

- Checks the shared state machine.
- Creates the emergency notification channel.
- Starts `AlertService`.
- Optionally opens `CountdownActivity` for manual SOS and test UI.

Countdown durations are:

- 10 seconds for free fall.
- Configurable 15, 30, or 45 seconds for impact and vehicle crash alerts.

The countdown service:

- Shows its remaining seconds.
- Vibrates and produces alarm tones.
- Requests transient alarm audio focus.
- Holds a partial wake lock.
- Registers an exact alarm as a backup.
- Requests a precise location.
- Updates both notification and full-screen UI.

### Countdown UI

`CountdownActivity` shows a full-screen lock-screen-capable countdown.

It offers:

- A cancel slide control.
- A “Send help now” button.
- Type-specific messages.
- A test-mode banner.
- An SMS preview dialog in test/dry-run mode.

In test mode, the countdown runs normally but the final stage only creates a preview and an alert event. It does not send SMS or place a call.

### Free-Fall Cancellation

Cancelling a free-fall alert:

- Records a cancelled alert event.
- Returns monitoring to the normal state.
- Temporarily suppresses free-fall detection for 20 seconds.
- Prevents an immediate repeated trigger from the same event.

## 14. Emergency Send Pipeline

When the countdown reaches zero or “Send help now” is pressed, `AlertService.sendPipeline()` performs the following operations.

1. Enters the `SENDING` state.
2. Stops countdown ticker and alarm signals.
3. Releases the countdown wake lock.
4. Loads the local medical profile.
5. Loads the current settings.
6. Loads emergency contacts.
7. Requests a precise location with a three-second timeout.
8. Creates a human-readable emergency SMS.
9. Sends to each contact or records permission failure records.
10. Attempts to call the selected emergency number.
11. Attempts to derive a reverse address and send it as an update.
12. Logs the overall alert outcome.
13. Starts location follow-up updates when appropriate.

### Emergency SMS Contents

The primary message includes:

- A person name or “Rakshak user”.
- Trigger description.
- Google Maps location link.
- Latitude and longitude.
- Location accuracy.
- Local time.
- Blood group.
- Allergies.
- A request for the recipient to call or send help.

If location is unavailable, the message states “Location unavailable” and still includes time.

### SMS Delivery

SMS parts are split by the Android `SmsManager`. The app:

- Sends one multipart message for each contact.
- Uses a selected SMS subscription when available.
- Falls back to the default SMS subscription for a compatible default fallback case.
- Uses broadcast pending intents to track sent/delivered states.
- Logs location coordinates on the delivery record.
- Retries some failures for up to ten minutes every 15 seconds.

If SMS permission is denied, the app creates failed delivery records rather than silently omitting contact attempts.

If no contacts exist, the app logs that no SMS was sent.

### Emergency Call

After the SMS stage, it attempts `ACTION_CALL` to:

- `112` by default
- `108` if selected in Settings

The Android call screen and call permission control the actual behavior. No call is placed if `CALL_PHONE` is denied.

### Follow-Up Locations

For up to ten minutes after sending:

- The app requests location updates at the configured interval.
- It sends a follow-up SMS only if the location changed by more than 25 meters.
- Follow-up updates can be stopped with the notification action or Delivery Status control.

## 15. Test Behavior

There are two test concepts:

### Countdown Test

`Test an alert` starts the normal countdown UI but sets the action to dry-run.

At completion:

- A preview SMS is shown.
- An alert event is logged as a dry run.
- No SMS is sent.
- No call is placed.

The test mode setting applies the dry-run behavior to accidental, manual, and test countdowns.

### Per-Contact Test SMS

The “Send test message” action in Contacts sends the real text:

```text
Rakshak test message. No emergency was detected.
```

It uses SMS permission and the selected/default SIM. This is a real, potentially billable SMS.

## 16. Recovery and Reliability

Rakshak includes several recovery mechanisms.

### Boot Recovery

`BootReceiver` reads monitoring settings after `BOOT_COMPLETED`. If enabled, it starts monitoring.

### Task Removal

If the app task is removed while monitoring is enabled, a 10-second alarm schedules monitoring restart.

### Service Destruction

Unexpected service destruction schedules monitoring restart after five seconds.

### Crash Recovery

The application installs a default uncaught-exception handler that:

- Writes a rotating crash log of up to approximately 50 KB to app private storage.
- Schedules monitoring restart if monitoring was enabled.
- Limits repeated crash restarts to three in two minutes.
- Posts a recovery notification after repeated failures.

The crash log is named `rakshak-crash.log`.

### WorkManager Watchdog

The watchdog runs every 15 minutes and compares the monitoring heartbeat:

- If monitoring is enabled and no heartbeat has been written for more than two minutes, it starts the monitoring service.

### Exact Alarm

`AlertAlarmReceiver` asks `AlertService` to execute `ACTION_SEND` if a countdown reaches its deadline and Android needs an exact-alarm backup.

## 17. Permissions

The manifest declares these permissions:

| Permission | Purpose |
|---|---|
| `SEND_SMS` | Send emergency and test SMS |
| `CALL_PHONE` | Initiate an emergency call |
| `ACCESS_FINE_LOCATION` | Precise location for alerts |
| `ACCESS_COARSE_LOCATION` | Approximate location fallback |
| `ACCESS_BACKGROUND_LOCATION` | Location when app is in background |
| `ACTIVITY_RECOGNITION` | Detect vehicle travel |
| `POST_NOTIFICATIONS` | Show monitoring and alert notifications |
| `USE_FULL_SCREEN_INTENT` | Open countdown on lock screen |
| `SCHEDULE_EXACT_ALARM` | Reliably finish countdown |
| `HIGH_SAMPLING_RATE_SENSORS` | Faster sensor monitoring |
| `FOREGROUND_SERVICE` | Run monitoring and alert services |
| `FOREGROUND_SERVICE_HEALTH` | Declare health-style monitoring |
| `FOREGROUND_SERVICE_LOCATION` | Declare location behavior |
| `RECEIVE_BOOT_COMPLETED` | Restart monitoring after boot |
| `WAKE_LOCK` | Keep countdown processing awake |
| `READ_PHONE_STATE` | List/select SMS subscription |
| Battery optimization exemption | Reduce OS stopping |

Permissions are asked gradually in onboarding or from Settings. Some Android settings require opening system pages rather than requesting a permission directly.

## 18. Privacy and Security Characteristics

- There is no app server or account database visible in the project.
- Medical and contact data stay in the app's local Room database.
- Runtime settings stay in local DataStore.
- Location is attached to SMS text and local delivery records.
- Android SMS, call, location, and sensor APIs operate locally or through system carriers.
- Android backup is disabled.
- SMS test actions can expose a real phone number through carrier infrastructure.
- The app may create a crash log containing stack traces in private app storage.
- SMS delivery status depends on carrier and Android broadcasts.

The app should not be described as a guaranteed monitoring or emergency service. It is an on-device alert assistant that depends on hardware, OS policies, permission state, cellular coverage, and SIM/balance availability.

## 19. Testing

Unit tests are present under `app/src/test/java/com/rakshak/`.

### DetectionEngineTest

Tests:

- Startup grace period.
- Free-fall trigger.
- Medium-sensitivity 30 cm-style drop behavior.
- High-sensitivity timing.

### MonitoringStateMachineTest

Tests:

- Cancellation reset.
- Successful send reset.
- Failed send reset.
- Exception pipeline reset.
- Denied permission reset.
- Rejection of triggers during an active countdown.
- Incremental reset generation.

Run the JVM unit tests with:

```powershell
gradlew test
```

On a Windows system using the Gradle wrapper, this is normally:

```powershell
.\gradlew.bat test
```

## 20. Build and Run

Requirements:

- Android Studio
- Android SDK API 35
- JDK/Android Gradle plugin compatible with Java 17
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21

Build a debug APK:

```powershell
.\gradlew.bat assembleDebug
```

Typical debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The release build type disables debug mode and, when signing properties exist, uses the configured release signing config. Minification is currently disabled.

## 21. Important Behavioral Limitations

Potential limitations include:

- Sensor-based crash and fall detection can miss events or produce false positives.
- Free-fall events are not proof of injury.
- GPS speed and location availability vary.
- Android battery management may stop services outside app exemptions.
- SMS and calls require cellular or carrier support.
- SMS may be queued or not delivered despite showing “Sent”.
- Test mode preview behavior depends on `testMode` or the explicit dry-run flag.
- `READ_PHONE_STATE` is only needed for listing and choosing a SIM.
- Reverse address lookup is best-effort and can fail.
- Crash recovery limits repeated restarts and may require manual notification action.
- The app has no server-side incident queue or human monitoring center.

## 22. Complete User Flow

```text
Install and launch Rakshak
        |
        v
Complete onboarding
        |
        v
Grant optional permissions
        |
        v
Add emergency contacts and medical details
        |
        v
Enable monitoring
        |
        v
MonitoringService reads sensors and location/activity state
        |
        +-- No trigger -> keep monitoring
        |
        +-- Trigger -> start countdown
                         |
                         +-- Cancel -> detector reset; no SMS/call
                         |
                         +-- Countdown expires or Send Now
                                     |
                                     v
                              Send SMS to contacts
                              Log delivery status
                              Call emergency number
                              Send movement updates
```
