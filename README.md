# Epeps Live

A personal Android app for building habits and keeping a day in order. It runs fully on the phone:
**no internet permission, no accounts, no analytics.** Everything is stored in a local database that can be
saved to, and restored from, a file.

Made for one person's Pixel (Android 13+), shared here as open source in case it is useful or inspiring.

## What it does

- **Day**: today as a planned layout of blocks (up, workout, study, meals ...). Tap a block once for done, twice for no.
  Layouts can be combined by weekday and grouped into phases (for example "learning period" and "lectures"). Swipe between days.
- **Habits**: yes / no or counted habits, "do" and "avoid" types, streaks, reminders with Yes / No buttons on the
  notification, reminders that fade out as a streak grows, a weekly review, colours and day-part grouping.
- **Sport**: interval timer (keeps running with the screen off), exercise library with short descriptions, routines that can
  run by themselves with rests, a workout gambler, a jump rope gambler, and a log.
- **Tasks**: recurring chores and bills (weekly, monthly, or counted from the last time, even in hours), reminders, weekly
  goals ("3 times a week") and a home-screen widget.
- **More**: score tables for everything, settings (message frequency and editable cheeky messages), backup and restore.

Built-in exercises and routines arrive in versioned content packs, added once and never forced back after deleting.

## Tech

Kotlin, Jetpack Compose (Material 3), Room with auto-migrations, Navigation Compose, Jetpack Glance for the widget,
AlarmManager for reminders and a foreground service for the timer. Single module, one ViewModel per screen, repositories in front of Room.
Notes on every design decision are in [CLAUDE.md](CLAUDE.md).

## Build

Requires Android Studio (or JDK 17+ and the Android SDK).

```
./gradlew testDebugUnitTest assembleDebug
```

The debug APK ends up in `app/build/outputs/apk/debug/`. Install it with `adb install -r`.

## Licence

[MIT](LICENSE)
