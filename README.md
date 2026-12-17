# Med Reminder

A simple, accessible Android app for remembering to take your medication. Written in Java.

## Features

- **Medications with custom schedules.** Add a medication with its name, dose, unit and notes, and set one or more reminder times per day. Pause reminders without deleting anything.
- **Reliable notifications.** Each dose time fires an alarm-clock alarm, which Android delivers on time even in battery-saving Doze mode. Notifications have **Taken**, **Snooze 10 min** and **Skip** buttons.
- **Survives restarts.** Reminders are rebuilt after a phone reboot, an app update, or a time or time zone change, and keep the same wall-clock time across daylight-saving changes.
- **Dosage tracking.** The *Today* screen lists every dose in time order with Taken / Skip / Undo buttons. *History* shows the last 30 days and the share of doses taken.
- **Accessible by design.** Large text and 48dp+ touch targets, full TalkBack descriptions (each dose reads as one sentence), high-contrast status colors in light and dark mode, and status shown in words, not only color.
- **Private.** No account, no internet permission: all data stays on the phone.

## Install

Download `MedReminder.apk` from the latest [release](../../releases) (or from the artifacts of the latest [Actions run](../../actions)), open it on your phone and allow installing from this source.

On first launch, allow notifications. If a red banner appears, tap **Fix** to turn on notifications or the "Alarms & reminders" permission.

Requires Android 8.0 (API 26) or newer.

## Build from source

You need JDK 17 and the Android SDK (Android Studio installs both).

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press Run.

## Releases

GitHub Actions builds and tests every push. To publish a release with a downloadable APK, push a version tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

The release APK is signed with a debug key, which is fine for personal installs but not for the Play Store.

## How it works

| Part | File |
| --- | --- |
| Data (Room database) | `app/src/main/java/.../data/` |
| Alarm scheduling | `reminders/ReminderScheduler.java` |
| Alarm fires, shows notification, schedules next day | `reminders/ReminderReceiver.java` |
| Notification buttons | `reminders/DoseActionReceiver.java` |
| Reboot / time change handling | `reminders/BootReceiver.java` |
| Screens | `ui/` |

Each medication time gets its own one-shot alarm. When it fires, the app shows the reminder and schedules the next day's alarm, so reminders never drift. If a dose was already marked from the app, no notification is shown.

## Disclaimer

This app is a reminder aid, not medical advice. Always follow your doctor's or pharmacist's instructions.
