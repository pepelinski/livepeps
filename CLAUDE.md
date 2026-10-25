# Epeps Live

Personal Android app. Runs fully locally on the owner's own devices (Pixel 8a, Android 17). Never published
to a store. **No internet permission, no network code, no analytics.** Backup/export is a later concern.

The app will grow into several functions over time. Function 1 is the habit tracker below. Keep each
function in its own package so new ones can be added without touching existing ones.

## Stack
- Kotlin, Jetpack Compose, Material 3 (already in the template)
- Room (SQLite) for storage, added with KSP
- AlarmManager + BroadcastReceiver for reminders, plain `NotificationCompat` actions for Yes/No
- Single Activity, ViewModel per screen, repository in front of Room
- minSdk 33, targetSdk 37 (only the owner's Pixel matters; 33 gives java.time and POST_NOTIFICATIONS)
- Navigation Compose (string routes, NavHost in MainActivity)
- Windows dev machine; build with `.\gradlew.bat assembleDebug`

## Working rules
- Small steps, each one builds and runs on the phone before the next starts.
- **Commit after every development step**, once it builds and the tests pass, with a message saying what changed
  and why. Never leave a working feature uncommitted at the end of a session, so going back is always easy.
  Milestones are tagged (`m1-habits-core`, `m2-habit-tracker-complete`, `m3-interval-timer`, `m4-sport`,
  `m5-sport-menu-and-content`; next `m6-...`).
  The repository is local only for now (branch `main`, no remote). Do not rewrite history.
- Do not add dependencies or permissions without saying why.
- Bare bones first. Anything marked "Later" below is not to be built yet.

## Architecture decisions
- **One app-wide Room database** (`AppDatabase`) for all functions. A new function adds tables plus a
  migration. Functions read each other's data through repositories, never by sharing DAOs ad hoc.
- **Navigation:** bottom bar with one entry per function (Habits now, Sport later). If it gets crowded,
  switch to a home screen with one tile per function.
- Each function lives in its own package and must not depend on another function's UI.

## Sport side: exercise library, routines, workout gambler (done 2026-10-25)
Decisions made with the owner:
- **Exercise** = name, **category** (free text the owner can invent: Functional, Stretch, Balance, ...), **kind**
  (reps or timed), a **min-max range** (reps, or seconds; the gambler draws its random amount from it) and
  **equipment** (free text, "None" = no equipment). No muscle group.
- **Gambler**: spins from the whole library; category and equipment filters exist but are collapsed by default.
- **Routines**: an ordered list that is stepped through on its own screen (current exercise, reps or a countdown for
  timed ones, then next). Stretch routines work the same way. They do **not** run through the interval timer.
- **Starter content** ships in versioned packs (see "Built-in content packs" below): editable exercises and ready-made
  routines that arrive with the app and can be deleted again.
- Each function gets its own bottom-bar tab: Habits, Timer, Routines, Gambler, Exercises (five is the maximum).
Build steps (each committed): 1 library (done), 2 routines (done), 3 gambler (done). Milestone tag `m4-sport`.

### Workout gambler (implemented, package `gambler`)
- **Gambler tab**: a large result card and a big **Spin** button. One tap draws a random exercise from the library and
  an amount from that exercise's min-max range (`ExerciseAmounts.random`: any whole number of reps, or a multiple of
  5 seconds). A short roll through names plays before it lands. Timed results come with the shared countdown
  (`ui/ExerciseCountdown`, same beeps and global sound / vibration as the interval timer); the screen stays on while
  one is showing. Reps results just show the amount.
- **Filters** are folded away: a card "Filters / All exercises" (or "8 of 31 exercises") that opens to category and
  equipment chips (multi-select, built from what the library actually contains) and "Clear filters". An empty
  selection means no restriction; the two filters combine; matching ignores case.
- Spinning never repeats the exercise drawn last time when there is any other choice (`Gambler.spin`).
- Filters and the last result live in `GamblerViewModel`, so switching tabs keeps them; nothing is stored in the
  database. No workout log yet (idea, not committed).
- Pure logic in `gambler/domain/Gambler` is unit tested; the gambler reads the library only through `ExerciseRepository`.

### Built-in content packs (implemented, package `sport/data`)
- `StarterContent` holds versioned **packs** of exercises and routines. Pack 1 is the original 31 exercises. **Pack 2**
  (added 2026-10-25) adds 82 exercises and 14 routines: push-up variations and bodyweight strength, core and stability
  work, HIIT moves, and the new categories **Yoga** and **Desk**; routines: HIIT quick / classic / low impact, Morning
  yoga 5 and 10 min, Evening wind-down short and long, Desk reset 2 min / Desk activator 5 min / Desk stretch 8 min,
  Push-up builder, Core basics, Stability and balance, Bodyweight full body. Asymmetric poses say "(both sides)" in
  their name and the amount covers both sides. HIIT routines are timed moves you start yourself, so you set the rest.
- `StarterContentLoader.applyPending()` runs at every app start (`MainActivity`). It applies every pack newer than
  `sport_settings.starterVersion` in one transaction and records the new version. A phone from before versions existed
  (`starterLoaded` true, version 0) counts as version 1. So **new content arrives automatically with an app update
  (nothing is downloaded) and anything the owner deletes stays deleted**: an applied pack is never applied again.
- It only adds: an exercise or routine whose name already exists is skipped, and a routine step whose exercise was
  deleted is left out rather than bringing the exercise back (a routine with no resolvable steps is not created).
- **Pack 3** adds nothing new: its `recategorize` map files the pack-2 routines already on existing phones under their
  categories (`StarterRoutine.category`, applied by `RoutineDao.recategorizeIfDefault`). A pack can use `recategorize`
  to fix up earlier content without duplicating it.
- **To ship new content later**: add a `StarterPack` with the next version to `StarterContent.packs`. The unit test
  `StarterContentTest` checks that names are unique, ranges valid, every routine step names a real exercise within
  its range, and which packs a phone still needs.
- The built-in content is only a starting point; every item can be edited or deleted in the app. There is no
  "restore built-in content" button yet.

### Routines (implemented, package `routines`)
- **Categories** (added 2026-10-25): every routine has a free-text `category` (default "General"), edited in the routine
  editor with chips for the usual ones (Cardio, Strength, Stretching, Balance, Yoga, Desk) plus whatever is in use
  (`RoutineCategories`). The Routines screen groups routines into collapsed sections with a count ("Cardio (3)",
  Show / Hide), like the exercise library; each row has Start, tap the row to edit.
- Built-in routines are filed as: HIIT x3 = Cardio; Push-up builder, Core basics, Bodyweight full body = Strength;
  Stability and balance = Balance; Morning yoga x2 and Evening wind-down x2 = Yoga; Desk x3 = Desk. Content pack 3
  files the routines already on existing phones, and only if they are still on "General" (a category the owner chose
  is never overwritten).
- Data (database v8, plus `category` in v10): `routines` (name, category) and `routine_steps` (routine, position 0..n-1, exercise, amount in reps or
  seconds, following the exercise's kind). Deleting a routine removes its steps; deleting an exercise from the
  library removes it from every routine (the exercise delete dialog says so).
- The same exercise may appear several times in a routine. A new step starts at the middle of the exercise's range
  (`ExerciseAmounts.middle`).
- Pure list edits live in `routines/domain/StepOps` (add, remove, move, set amount) and are unit tested; the
  repository applies them under a lock so quick taps cannot overwrite each other.
- **Routines tab**: cards with name and exercise count and a Start button; + creates one and opens its editor.
- **Editor**: name (autosaves), the numbered steps, Add exercise, Start, Delete routine. Tapping a step opens a short
  list: Change amount, Move up, Move down, Remove. Add exercise opens a picker of the library by category that stays
  open so several can be added in a row.
- **Run screen**: one exercise at a time with "Exercise 2 of 8", a progress bar, the name, the amount, and what comes
  next. Reps exercises wait for Next. Timed ones show a countdown you start yourself (Start / Reset); it reuses the
  interval timer's `TimerEngine` and the timer's global sound and vibration choice (`ui/ExerciseCountdown`), so the last
  three seconds beep and the end is signalled. The screen stays on. Back / Next / Finish, and a completion screen.
- The countdown runs only while the screen is on (not as a foreground service): routines are done looking at the phone.

### Exercise library (implemented, package `exercises`)
- The **shared resource**: `exercises/data` (`Exercise`, `ExerciseDao`, `ExerciseRepository`).
  Routines and the gambler read exercises only through `ExerciseRepository`, never through the DAO.
- Data: `exercises` and the single-row `sport_settings` (`starterLoaded`, `starterVersion`: which content packs the
  phone has received).
- Screen: categories as collapsed sections with a count ("Core (7)", Show / Hide); tap an exercise to edit it, + adds
  one. The dialog takes name, category (existing ones offered as chips), reps / timed, min and max, and equipment (chips).
  A blank category becomes "General". Deleting asks for confirmation.
- `exercises/domain/ExerciseFormat` writes amounts everywhere ("12 reps", "0:45", "8-15 reps").
- Shared helpers outside any function: `util/formatTime`, `ui/NumberDialog`, `ui/MainBottomBar`.

## Planned functions (order of work)
1. Habit tracker with smart reminders (below) - **done**.
2. Interval timer - **done** (see "Function 2" below).
3. Sport (**done**, see "Sport side"): **exercise library**, simple **routines** (ordered exercises, incl. stretch
   routines, stepped through on their own screen) and the **workout gambler** (random exercise + amount from the
   library, optional filters, spin again).
4. **To do: non-daily goals and recurring tasks ("routine tool")**: e.g. run 3 times a week, or a chore that needs
   doing every week or month. See below.
5. **To do: training window timer** (a long countdown with a home-screen widget), e.g. "next training within 72 h".
   See below.
6. Ideas, not committed: workout log feeding habits, strength progress, backup/export.

### To do: non-daily goals and recurring tasks (not started; first noted 2026-10-20, extended 2026-10-25)
Some things the owner wants to track are not daily. They do **not** fit the habit tracker as built: there a day
with no "yes" is a day that counts, and every day has a question. For these, a day without the thing is normal, and
what matters is the longer period. So this needs its own tool and its own tab, not an extra option on habits.
There are two flavours; decide whether they are one tool with two kinds (like habits have Do and Avoid) or two tools:
1. **Frequency goal**: do something N times per period, e.g. "run 3x per week". Progress is a count within the period
   (2 of 3 this week) and a streak of periods in which the target was met.
2. **Recurring task**: something that must be done once every week or every month, e.g. a chore or a bill. It becomes
   due on a cadence, stays visible until done, and can be overdue. Done means the next due date moves forward.

Not designed yet; things to settle when it is picked up:
- The cadence: weekly or monthly (maybe custom), on a fixed day (e.g. every Saturday, the 1st of the month) or counted
  from the last time it was done (e.g. 30 days after the last completion).
- How a completion is logged (tap "done"), whether it can be done late or ahead, and what happens when it is skipped.
- What it shows: for goals the progress of the current period; for tasks what is due, due soon and overdue.
- Reminders suited to it: not a fixed daily question but e.g. a nudge when a task falls due, or when a weekly target
  is at risk late in the week.
- Whether it also appears as a table on the Score screen, and whether it can link to Sport logging later (a logged run
  counting as a completion).
- Reuse what exists: the reminder scheduler, the review idea, the Score tables, and the same calm, collapsed UI style.

### To do: training window timer with a widget (not started, noted 2026-10-25)
A second kind of timer, very different from the interval timer: a **long countdown in hours** that is started right
after a training, for example after an endurance session a 72 h timer, as a reminder that the next training has to
happen within at most that time. Not designed yet; things to settle when it is picked up:
- **Widget**: it must be usable from the home screen without opening the app: show the time left (and whether it has
  run out), and let one tap start the timer or restart it after a new training. This needs the first home-screen widget
  in the app, which means choosing between the Jetpack Glance library (a new dependency, to be justified when added)
  and a plain `AppWidgetProvider` with `RemoteViews`.
- **Length**: chosen per start or saved per kind of training (e.g. endurance 72 h, strength 48 h); how many presets.
- **Reminders**: notifications as it runs down (e.g. when 24 h and 6 h are left, and when it expires); each with its own
  on/off, quiet by default style. Needs exact alarms like the habit reminders, re-created after reboot.
- **Maybe also a minimum**: "not before X h" (recovery) as well as "within Y h"; ask the owner before adding it.
- **Where it lives**: its own tab, or inside the Timer tab next to the interval timer.
- **Overlap to decide**: it is a deadline counted from the last time something was done, which is the same idea as the
  "recurring task counted from the last completion" under non-daily goals. Decide whether both share one engine
  (a task whose due date is "last done + 72 h") with the widget as an extra, or stay two tools.
- Starting it could later be tied to the sport log, so a logged training starts the countdown automatically.

## Navigation (implemented)
- A bottom bar (`ui/MainBottomBar.kt`) with three tabs: **Habits**, **Timer**, **Sport**. The **Sport** tab opens a menu
  (`sport/ui/SportScreen`, three cards) leading to **Routines**, **Gambler** and **Exercises**; each of those has a
  Back button to the menu and keeps the Sport tab highlighted. Tapping the Sport tab while inside one of them returns
  to the menu (handled in `MainActivity.goToTab`). The interval timer keeps its own tab. This leaves room for two more
  tabs (the bar holds five at most). A new function adds an item to the bar and a route in `MainActivity`.
  Tab icons are small vector drawables, no icon library.
- Notifications open screens through the intent extra `MainActivity.EXTRA_DESTINATION` (a route such as `review` or
  `timer/run`); the activity navigates there once.

## Function 2: Interval timer (implemented, package `timer`)
- **Layout of the Timer tab**: the timer form on top, then the global alert switches, **Start**, and below that two
  buttons, **Load preset** and **Save as preset**. Presets are never listed on the screen itself.
- **Data (database v6)**: `timer_presets` (name, work, rest, rounds, get-ready, `isDraft`), `timer_round_overrides`
  (preset, round, work?, rest?) and `timer_settings` (single row: sound, vibration).
  - Exactly one preset row is the **draft**: what the form edits and Start runs. Its last-used values are remembered
    across restarts. Saved presets are the rows with `isDraft = false`.
  - **Load preset** copies a preset (and its per-round times) into the draft. **Save as preset** copies the draft out
    under a name; a name that already exists (ignoring case) replaces that preset, which is also how a preset is
    changed: load, adjust, save under the same name. Deleting a preset is done in the Load dialog.
  - A null time in an override means "follow the default", so changing a default still moves every round that was
    not edited individually; an override row is deleted when both its times are null again.
- **Sound and vibration are global, not per preset** (a forgotten preset must never start beeping unexpectedly).
  Two switches on the Timer tab, saved in `timer_settings`, read when a workout starts. Both off = silent.
- **Simple by default**: the form shows work, rest, rounds and get-ready (minus / plus in 5 s steps, tap the value to
  type it) and a total duration. Per-round times are under a collapsed "Customize rounds". Everything autosaves.
- **Plan**: optional get-ready, then work and rest per round. No rest after the last round; a rest of 0 is skipped.
  The pure logic is `timer/domain` (`TimerPlan`, `TimerEngine`) and is unit tested.
- **Engine**: fed elapsed time from a monotonic clock, so a late tick never drifts. Countdown beeps for the last
  3 seconds of phases of at least 4 seconds.
- **Runs in a foreground service** (`TimerService`, type `specialUse`) so it keeps counting, beeping and vibrating
  with the screen locked or another app in front. It holds a partial wake lock only while counting (released on pause,
  stop and finish, never more than 3 hours). Controls in the app and on the notification: pause / resume, skip, stop.
  Verified on the Pixel: it keeps counting with the screen off, finishes on time, and releases everything.
- **Alerts**: generated tones (`ToneGenerator`, media stream) and vibration patterns, no audio files. Tune the sounds
  by ear; ducking other audio is not done yet.
- The run screen is full-screen and tinted by phase (get ready orange, work green, rest blue), keeps the screen on,
  and leaves itself when the timer ends or is stopped from the notification.
- **Later (not built)**: presets for other tools (routines, workout gambler), ducking music, a "previous phase" button.

## Function 1: Habit tracker with smart reminders

### Concept
One engine, two modes. A habit has a daily question with a yes/no answer.
**Yes always means a successful day, in both modes.** Questions are worded accordingly.
- **DO habit** ("Did you take a cold shower?"): yes = I did it.
- **AVOID habit** ("Did you avoid Red Bull?"): yes = I avoided it; shown as "N days without".

Habits are listed in two sections, Do and Avoid. Tapping a habit opens its detail screen (stats grow there).

### Archive = "goal achieved", and delete
- On the detail screen: **Goal achieved** archives the habit (`archived`, `archivedAt`). It leaves the Do/Avoid
  lists and shows in a collapsed "Achieved (n)" section; reminders stop; history is kept and its stats freeze at
  the archive date. **Restore** brings it back.
- **Delete** removes the habit and all its answers permanently (confirmation dialog). For mistakes.

### Day states (per habit, per calendar date)
- Stored as one `outcome` per (habit, date) row: `SUCCESS` (answered yes) or `FAILURE` (answered no).
  The mode only changes how streaks are counted and worded, never what yes means.
- **No row = UNANSWERED.** Unanswered days neither extend nor break the current streak.
- Past days can always be edited or filled in later.

### Streak rules (computed from rows, never stored as counters)
Computing from the log keeps history edits consistent and gives the leaderboard for free.
**One rule for DO and AVOID alike: only an explicit "no" ends a streak, and an unanswered day counts as a yes.**
- Current streak = calendar days since the most recent `FAILURE` (shown as "N days without" for AVOID habits).
  Today only counts once it is answered yes, so the counter never claims a day that is not over yet.
- A `FAILURE` resets the current streak to 0 and ends a streak record.
- Best streak = longest run of the above ever, per habit.
- Total yes days = every counted day except the "no" days (so unanswered days are included).
- The weekly review still lists unanswered days so mistakes can be corrected, even though they count as yes.
- Detail screen: a compact, minimalist box at the very top of plain rows (no dates, no headings):
  current streak, up to three longest streaks, total days success (yes plus unanswered), and last "Tracking since".
  The History calendar sits below it. "Tracking since" is the earlier of the creation date and the first answer,
  the same start the streaks and the review use, so back-filling an older answer moves it back.
- **Score** screen: a plain overview, not a ranking. Per habit: total days, current streak, longest streak.
- Each habit card shows current streak and best streak directly.

### Reminders
- Per habit: reminder time, weekdays, notification on/off.
- Notification shows the question with **Yes** and **No** action buttons. Tapping records the answer
  without opening the app, then dismisses the notification.
- The notification title is the habit name and its body is only the question. Same for DO and AVOID.
  If the question is left empty when creating a habit, it defaults to "Did you do it today?" /
  "Did you avoid it today?" (the name is already the title, so it is not repeated).
- **Silent option** (per habit): a second notification channel with no sound and no vibration, still
  high importance so it pops up on screen.
- **Manual tapering** (per habit): a slider with steps 1, 2, 3, 7, 14, 30, 60, 90 days between reminders,
  from "every selected day" to "every 3 months". The next reminder is counted from `lastReminderDate`
  and lands on the next selected weekday. Automatic fading (the app lowering the frequency by itself) is **Later**.
- Reminders use exact alarms. Use `USE_EXACT_ALARM` (fine for sideloaded personal use).
- Re-schedule all alarms after reboot (`BOOT_COMPLETED`), after app update (`MY_PACKAGE_REPLACED`),
  and after time or timezone change.
- `POST_NOTIFICATIONS` is requested the first time a reminder is switched on (not at first run).
  Pixel has no aggressive background killing, so no battery-optimisation workaround is expected; verify on device.
- **Implemented:** one pending alarm per habit (`ReminderScheduler`), `ReminderReceiver` shows the notification
  unless today is already answered and then schedules the next one, `SystemEventsReceiver` re-schedules after
  boot / app update / time or timezone change, and the app re-schedules everything on start as a safety net.
  The answer travels with the notification's date, so a late tap counts for the day it asked about.
- Reminders are edited on the habit's detail screen in a collapsed "Reminder" card (summary line when closed;
  switch, time, weekday toggles and a test-notification button when open). Nothing else is exposed on the overview.

### Review (implemented)
- **Review screen** (top-left "Review" on the habits page, or tapping the review notification): one card per
  active habit with its name and a circle for every day that was unanswered when the screen opened, over the last
  7 / 14 / 30 days up to yesterday and never before the habit existed. Tap cycles unanswered, yes (green), no (red),
  unanswered. The day list is a snapshot taken on entry so circles do not vanish when answered.
- **Review notification**: no buttons, only prompts; tapping opens the review screen (`open_review` intent extra).
  Skipped when nothing is open. Own channel (default importance) and own alarm (`ReviewScheduler`, request code 1_000_001).
- **Settings screen** (top-right "Settings"): on/off switch (asks for notification permission), time, weekday, and a
  slider every week / 2 weeks / month, plus a test notification. Shows "Next review: ...". **Off by default.**
  Stored in the single-row table `review_settings` (database v4). The next review is counted from `lastReviewDate`
  and lands on the chosen weekday. The slider also sets how far back the review looks.

### Screens (bare bones)
1. **Today**: list of habits with today's state, one-tap Yes/No, current and best streak on each card.
2. **Add / edit habit**: name, question text, mode (DO or AVOID), reminder on/off, time, weekdays.
3. **Habit detail**: stats, **history calendar** (month view, tap a day to set yes / no / clear; goes back 36
   months, may precede the habit's creation date so real history can be back-filled; future days are locked and
   archived habits are frozen at their archive date), collapsed reminder editor, an **Edit habit** button
   (name, question and type; same form as creating one) below it, and archive / delete.
4. **Score** (top bar of the habits page): see "Score architecture" below.
5. **Review** and **Settings**: see "Review (implemented)" above.

### Data model (Room)
- `Habit(id, name, question, mode: DO|AVOID, type: YES_NO, reminderEnabled, reminderMinutes, reminderDays, createdAt, archived, archivedAt)`
  - `reminderDays` is a bitmask, bit 0 = Monday. Also `reminderSilent`, `reminderIntervalDays`, `lastReminderDate`.
  - Database is at version 10 (auto-migrations: 1 to 2 added `archivedAt`, 2 to 3 added the three reminder fields,
    3 to 4 added the `review_settings` table, 4 to 5 added the timer tables, 5 to 6 moved sound / vibration out of
    `timer_presets` into `timer_settings` and added `isDraft` (the column removal uses the `TimerAlertsMigration`
    spec), 6 to 7 added `exercises` and `sport_settings`, 7 to 8 added `routines` and `routine_steps`, 8 to 9 added `sport_settings.starterVersion`, 9 to 10 added `routines.category`).
    Exported schemas are in `app/schemas` and must be committed with every schema change. New non-null columns
    need `@ColumnInfo(defaultValue = ...)` for auto-migration.
- `HabitEntry(id, habitId, date, outcome: SUCCESS|FAILURE, value: Double?, note: String?, answeredAt)`
  - unique on (habitId, date)
  - `value` is unused for YES_NO and exists so quantity habits can be added without restructuring.

### Planned extension, not built yet: quantity habits
Because of `Habit.type` and `HabitEntry.value`, a quantity habit (e.g. "glasses of water") is a small change:
add `type = QUANTITY` plus a `target` and `unit` column to `Habit` (one Room migration), let the entry
store the number in `value`, and derive `outcome` from `value >= target`. Streak, score and
reminder code stay unchanged because they only read `outcome`. Do not add this until asked.

### Score architecture (implemented, built to take other functions later)
- The score screen is app-level (`com.example.epeps_live.score`), not part of habits. It is a set of small
  **tables** (`ScoreTable`: id, category, title, columns, rows of strings). Rows are not ranked or compared, so
  unlike things (streak days vs workouts) can sit side by side, each with its own columns.
- Each function contributes via a `ScoreSource` (a flow of tables). `ScoreViewModel.sources` is the one list to
  add to. The screen groups tables under a heading per category and knows nothing about habits or sport.
- Habits provides one table per type, **Do** then **Avoid** (a type with no habits is omitted), columns
  Total / Current / Longest, habits in creation order, achieved habits last in their table marked "(achieved)".
  There is no separate longest-streaks list and no ranking.
- To add sport later: write `SportScoreSource` (e.g. a "Workouts" table with columns This week / Total) and register it.
- `data/Today.kt` is the shared current-date flow; the activity refreshes it on resume.
- The habits top bar is: Review (text, left), Score (text) and a settings gear (vector `ic_settings`, no icon library).

### Open UI notes
- The detail screen's bottom buttons (Goal achieved / Restore / Delete) work, but the owner dislikes their
  placement. Not urgent; revisit when the detail screen gets its next round of stats.

### Later (explicitly not now)
- Automatic reminder fading (e.g. weekly after N clean days)
- Quantity habits
- Backup / export
- Widgets
- Other app functions (to be defined)

## Package layout (target)
`com.example.epeps_live`
- `habits/data` Room entities, DAO, repository
- `habits/domain` streak calculation (pure Kotlin, unit tested)
- `habits/ui` screens and view models
- `habits/reminders` alarm scheduling, receivers, notifications
- `ui/theme` template theme
- `MainActivity.kt` navigation host
