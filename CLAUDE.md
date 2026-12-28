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
- Jetpack Glance (`glance-appwidget`) for home-screen widgets, currently the tasks widget
- Windows dev machine; build with `.\gradlew.bat assembleDebug`

## Working rules
- Small steps, each one builds and runs on the phone before the next starts.
- **Commit after every development step**, once it builds and the tests pass, with a message saying what changed
  and why. Never leave a working feature uncommitted at the end of a session, so going back is always easy.
  Milestones are tagged (`m1-habits-core`, `m2-habit-tracker-complete`, `m3-interval-timer`, `m4-sport`,
  `m5-sport-menu-and-content`, `m6-recurring-tasks`; next `m7-...`).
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
- **Pack 4** (2026-12-28, `StarterPack4`): 7 new core exercises (heel taps, reverse plank, plank jacks, hollow rock, windshield wipers,
  plank with leg lift, side plank leg lift), a description for 100 existing exercises (`StarterPack.describe`, applied only where the
  description is empty), and three routines that run by themselves: category **Jump rope** (10 min: 9 x 50 s on, 15 s off; 15 min;
  20 min build-up that grows to 75 s intervals and ends in 30 s and 20 s ones); their lengths are checked by `StarterPack4Test`. From
  pack 4 on a routine step may go beyond an exercise's range (the range only steers the gambler).
- **Pack 5** (2026-12-28, `StarterPack5`): the Core routines **Ben runs core** (24 moves, 45 s on / 15 s off) and **Philly core** (warm-up, six
  moves 40 s on / 20 s off twice, cool-down), built from move lists the owner copied from two videos; they run by themselves, so every
  move is a timed exercise (reps-only ones got a "(timed)" twin). `StarterPack.retire` deletes routines by name from phones: it removed
  the first, self-made "Runner core" routines of pack 4. Some move names were unclear and have no description (Plank dive, Leg kicks, Dying turtle).
- **To ship new content later**: add a `StarterPack` with the next version to `StarterContent.packs`. The unit test
  `StarterContentTest` checks that names are unique, ranges valid, every routine step names a real exercise within
  its range, and which packs a phone still needs.
- The built-in content is only a starting point; every item can be edited or deleted in the app. There is no
  "restore built-in content" button yet.

### Jump rope gambler (implemented 2026-10-25, package `jumprope`)
- Sport menu tile **Jump rope**. Set rounds (1-50), the shortest / longest **work** time, the shortest / longest **rest**
  time and the get-ready countdown (steps of 5 s, tap a value to type it). **Spin** draws every round's work and rest from
  those ranges (multiples of 5 s; `JumpRopeGambler`, unit tested), lists the rounds with the total time, and **Start**
  runs it through the interval timer's service (`PreparedTimer` with a plan built by `TimerPlan` with per-round times),
  so it counts and beeps with the screen locked and uses the Timer tab's sound / vibration switches. The Timer tab's own
  form is not touched. Ranges are remembered in SharedPreferences (not in the database, so not in a backup).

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
- **Run by itself** (2026-12-28, database v24): a routine can have the switch **Run by itself** (`routines.autoRun`) and each step
  a **rest after it** in seconds (`routine_steps.restAfter`, set from the step menu once the switch is on). Then a timed step
  starts counting as soon as it comes up, a **Rest** countdown with "Next: ..." and **Skip rest** follows, and the next step starts
  without a tap; the last step has no rest, Next skips a timed step with its rest, a reps step still waits for Next and then
  rests. The run is logged as finished at the end like any other. Used by the jump rope and core routines of pack 4.
- **Descriptions**: every exercise has an optional short description (`exercises.description`: where you start and what moves
  how), edited in the exercise dialog and shown in the library, on the routine run screen and on the gambler's result. Pack 4 fills
  in the descriptions of the built-in exercises whose name does not say it (only where the exercise has none yet).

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
4. Recurring tasks (**done**, see "Function 3: Recurring tasks"): chores and bills that fall due weekly, monthly or
   N days after the last time, with reminders before the due date and a home-screen widget.
5. **To do: "N times per week" goals**, e.g. run 3 times a week. See below.
6. Training window timer ("next training within 72 h"): **mostly covered** by a Tasks entry counted in hours; the
   remaining ideas (hour-based reminder steps) are listed below.
7. Ideas, not committed: workout log feeding habits, strength progress, backup/export.

### Weekly goals (implemented 2026-10-25, package `goals`)
"Do it N times per week", e.g. run 3 times. Lives on the **Tasks tab** above the recurring tasks (the + button asks
"Recurring task" or "Weekly goal"). Weeks run Monday to Sunday.
- **Data (database v15)**: `goals` (name, targetPerWeek 1-7, colorIndex, nudge switch / weekday / time, createdOn) and
  `goal_completions` (goal, date; at most one per goal and day; cascade delete).
- **Card**: name, "2 of 3 this week", "N weeks in a row" (finished weeks in which the target was met, plus the current
  week once met; never looks before the week the goal was created), and a **Done today** button. Bar is green once the
  week is met, otherwise the goal colour; whole card tinted by the goal colour.
- **Editor**: name, colour, times per week, a collapsed **Nudge** card, and the last 14 days as chips to mark or unmark
  any day (this is how forgotten days are added or mistakes removed).
- **Nudge**: one weekly alarm per goal (`GoalScheduler`, request codes from 4_000_000) on the chosen weekday and time
  (default Friday 17:00). `GoalReceiver` shows a notification only if the target is at risk (`GoalStats.atRisk`: still
  needed >= days left in the week minus one), with a Done today button. Re-created after reboot / time change / app start.
- Pure logic in `goals/domain/GoalStats` is unit tested. Not built: appearing on the Score screen or the widget.

### Training window timer (mostly covered by Tasks since 2026-10-25)
The idea: a long countdown started right after a training, e.g. "next endurance training within 72 hours". It is now
simply a task of the kind **After last done, in hours** (a task counts to the minute from the moment it is marked done,
shows "due in 30 h" under 72 hours, has reminders, and sits on the widget). What is **not** built yet and may be wanted:
- **Reminders in hours before the deadline** (built, database v16): besides the day steps, a task can remind at 48, 24, 12, 6,
  1 hour(s) before or when it is due (`tasks.reminderHours`, "And counting in hours" chips in the Reminders card). Hour
  steps arrive at the exact moment, not at the reminder time of day.
- **Start from the widget**: the widget's Done button marks a task done (= restarts the 72 h), which already covers
  "I trained, restart the timer". A separate widget for just one countdown was not built.
- **Maybe also a minimum**: "not before X h" (recovery) as well as "within Y h"; ask the owner before adding it.
- Starting it could later be tied to the sport log, so a logged training restarts the countdown automatically.

## Navigation (implemented)
- A bottom bar (`ui/MainBottomBar.kt`) with five tabs: **Day**, **Habits**, **Sport**, **Tasks**, **More**. **More** is a small menu
  with **Score** (all score tables) and **Settings** (the app-wide settings, see "Settings"). The **Sport** tab
  opens a menu (`sport/ui/SportScreen`, six cards) leading to **Timer** (the interval timer, moved here from its own tab on
  2026-12-28), **Routines**, **Gambler**, **Jump rope**, **Exercises** and **Log**; each of
  those has a Back button to the menu and keeps the Sport tab highlighted. Tapping the Sport tab while inside one of
  them returns to the menu (handled in `MainActivity.goToTab`; the same for the Day and More sub-screens). The bar is full
  (five is the maximum): a new function goes into a menu (Sport, More) or replaces a tab. A new route lives in `MainActivity`.
  Tab icons are small vector drawables, no icon library.
- Notifications open screens through the intent extra `MainActivity.EXTRA_DESTINATION` (a route such as `review` or
  `timer/run`); the activity navigates there once.

## Colours (implemented 2026-10-25)
- **Palette** (`ui/ColorPalette`): 20 colours chosen from a **5 x 4 grid** (`ColorPickerDialog`, plus "No colour").
  Stored as the palette *index* (-1 = none), so a shade can be tuned later without touching saved data.
  `ColorDot` is the round swatch (an empty outlined circle means none; tapping it opens the picker).
- **Habits** have their own colour (`habits.colorIndex`, set in the new / edit habit form): a coloured bar on the habit
  card and the accent colour of its reminder notification (`setColor`, which tints the small icon and app name; Android
  does not allow colouring a whole ordinary notification).
- **Categories** have a colour by name in `category_colors` (database v13), **shared by exercises and routines** (so
  "Cardio" is one colour everywhere; names match ignoring case). `ui/CategoryCard` is the collapsible category section
  used by both screens: a coloured bar on the left edge, a colour dot you tap to pick the colour, the name with its
  count, and Show / Hide. The routine editor has "Colour of this category"; the gambler's result and the exercise
  picker show the category's colour dot.
- **Tasks** also have a personal colour (`tasks.colorIndex`, database v14, set in the task editor): it tints the whole card and\n  the reminder notification accent, while the bar and status text keep the green / amber / red state, so the two do not compete.\n  The widget rows take a soft tint of it too.

## Function 3: Recurring tasks (implemented 2026-10-25, package `tasks`)
Chores, bills and other things that fall due on a repeating schedule. Decisions made with the owner: both fixed and
counted-from-last schedules, chosen per task; a task **stays overdue until it is done**; reminders come as **adjustable
steps before the due date**; and a **home-screen widget** so the app need not be opened. Own tab: **Tasks**.
- **Data (database v11, plus `dueMinutes` and `showInWidget` in v12)**: `tasks` (name, kind, interval, unit, weekday,
  dayOfMonth, `dueDate` and `dueMinutes` = the due moment, `lastDone`, `showInWidget`, reminder switch, reminder time,
  reminder steps as text "0,1"). The due moment is always the next one; it stays in the past while the task is overdue.
  New and migrated tasks are due at 18:00 unless changed.
- **Schedules** (`tasks/domain/TaskSchedule`, pure and unit tested):
  - *Weekly*: every N weeks on a weekday. *Monthly*: every N months on a day of the month (the last day in shorter
    months). *After last done*: N **hours**, days, weeks or months after the last time it was done.
  - Marking a fixed task done moves it to the next occurrence after the **later** of its due date and the day it was done:
    doing it early still uses up the occurrence it was early for, doing it late skips occurrences that already passed.
    An after-last task starts counting again from the moment it was done: in hours to the minute (the due time of day
    is then taken from that moment), in days / weeks / months from that day at the task's due time. "Done on another
    date" is supported (it uses the current time of day).
  - Changing the schedule of a task restarts it: the due moment is worked out again from now (or from the chosen last
    done date). The next due date can be set by hand, and the time of day separately ("Change date" / "Change time").
- **Hours instead of days** (`TaskText.due`, used on the Tasks list, the editor and the widget): the short form without
  "due in" (the colour already says what it is): under an hour "25 min"; up to 72 hours "30 h" (rounded down; exactly
  72 h still reads as hours); beyond that "5 days", and a date from two weeks away ("8 Nov"); overdue is "overdue by
  5 h" / "overdue by 4 days". The reminder notification uses the full sentence (`TaskText.dueSentence`: "Due in 30 h",
  "Overdue by 5 h") because a bare "30 h" on a lock screen would be cryptic. The Tasks screen refreshes its clock twice
  a minute; the widget at least every 30 minutes, so its hours can lag by up to half an hour.
- **Colour states** (`TaskText.urgency`, `tasks/ui/UrgencyPalette`, shared by the app and the widget): **green** while
  there is time, **amber** in the last 24 hours before it is due, **red** (theme error colour) once overdue. Shown as a
  coloured bar at the start of each task and as the colour of the status text; the Done button is filled when amber or
  red and outlined when green.
- **Tasks tab**: every task soonest-due first (overdue on top) with how it repeats, the due text above, and a Done button
  (filled when due soon, outlined when far off). Tap a task to edit it: name, how it repeats (weekly / monthly / after
  last done, with Hours / Days / Weeks / Months) with only the controls that kind needs, next due date and time, a collapsed
  **Reminders** card, a **Show on the widget** switch, Mark done today, Done on another date, Delete.
- **Reminders** (`tasks/reminders`): per task an on/off switch, a time of day and any of the steps *on the day*, *1, 2, 3
  days before*, *1 week before*, *2 weeks before*. One exact alarm per task for its next step (`TaskReminders.next`); the
  notification shows the task and how soon it is due, with a **Done** button that completes it from the shade. An overdue
  task gets no further reminders (it is shown as overdue in the list and on the widget). The receiver re-checks that today
  really is one of the task's reminder days. Alarms are re-created after reboot, update and time changes
  (`SystemEventsReceiver`) and at every app start.
- **Widget** (`tasks/widget`, built with **Jetpack Glance 1.2.0** and `glance-material3`: Glance lets the widget be
  written in the same Compose style as the app and handles refreshing and button actions, where the plain RemoteViews
  route needs XML layouts and a list service; the Material 3 part gives it the app's wallpaper-based colours, light and
  dark). It has **no title**, to stay clean. It shows up to five tasks that have **Show on the widget** switched on,
  soonest due first, each with a coloured bar (green / amber / red), its short due text in the same colour, and a
  soft-coloured **Done** button that works without opening the app; tapping a row opens the Tasks tab; "+N more" when
  there are more. It reads the database itself, and is refreshed when a task changes, at
  midnight (`DATE_CHANGED`) and every 30 minutes. `WidgetRows` (pure, tested) prepares the rows. To use it: long-press the
  home screen, Widgets, choose the app's "Tasks" widget. The owner placed it and did not like the first look; the look was
  reworked (theme colours, rounded system corners, quieter buttons) and has not been reviewed by the owner yet.
- **Not built**: repeating nudges while overdue, notes on a task, completion history.

## Day view (implemented 2026-12-28, package `day`)
The first tab and the start screen: **today as the layout planned for it**. A layout (preset) is a list of **blocks**: a start time,
an optional end time, a title, a colour, and optional connections to habits, tasks and weekly goals (several of each allowed).
- **Phases, base layouts and add-ons (database v22)**: a **layout** is either a **base** (a whole day: "Weekday", "Weekend") or an
  **add-on** (a few extra blocks merged into the base on chosen weekdays: "Sport", "Cold dip", "Cooking"; the Add-on switch in the layout
  editor). A **phase** (`day_phases`: name, optional start and end date) holds its own weekly plan: per weekday one base layout
  (`day_phase_plan`) and any number of add-ons (`day_phase_addons`). The phase in force on a date is the one whose dates include it;
  where several match the one that started last wins, and a phase without dates is only the fallback (`DayLogic.activePhase`). So a Monday
  automatically becomes "Weekday + Sport", and when lectures start another phase takes over with a different plan (phases can be
  duplicated). A date can have its own base layout or "No plan" (`day_overrides`, chosen with the layout button on the Day screen; the
  add-ons of the weekday still apply). `DayLogic.plannedFor`. Layouts can be created, renamed, duplicated and deleted.
- **Swiping**: swipe sideways (or use the arrows) to go to the day before or after; "Today" jumps back. Past days can be answered (habits,
  goals and tasks are answered for that date), days ahead only show the plan (greyed, no tapping).
- **Tapping a block**: once = done, twice = no, three times = open again. A block connected to habits passes the answer to every
  one of them for that day (yes / no / cleared, with the same side effects as on the Habits tab: pending notification dismissed, fading
  brought up to date) and **shows what the habits say**, so answering a habit elsewhere updates the block (all yes = done, any no = no,
  else open). A connected goal is ticked for that day (and un-ticked when the block leaves "done"); a connected task is marked done when
  the block turns done (that is not undone by tapping on). A block with nothing connected just stores its answer for the date
  (`day_block_states`). Progress ("4 of 14 done") and the block going on now (outlined; the screen opens scrolled to it).
- **Habits that ask about yesterday** (`Habit.reminderDayOffset = -1`, switch "Asks about yesterday" in the Reminder card): the reminder
  and its Yes / No buttons answer the previous day. Used for Journal: the block "Journal (phone off)" sits in the evening of day D, and the
  next morning the notification (or swiping the Day view back to D) answers it for D.
- Data: `day_presets` (name, isAddon), `day_blocks` (preset, start, end or -1, title, colour), `day_block_links` (block, HABIT / TASK / GOAL,
  target id), `day_phases`, `day_phase_plan`, `day_phase_addons`, `day_overrides` (preset 0 = no plan), `day_block_states`. Deleting a layout
  removes its blocks, links, answers and the weekdays of phases that used it.
- Seeded on the owner's phone (2026-12-28): phase **Learning period** from 28 Dec 2026, no end. Base layouts **Weekday** (up 05:00, core workout,
  cold shower, breakfast, transport 06:30, study 07:00-11:00, lunch and walk, study 12:30-16:00, day check 19:30, wind-down 20:15, journal
  20:30, bed 20:45, sleep 21:00) and **Weekend** (a gentler draft, to be corrected by the owner); add-ons **Sport** (ASVZ 16:30, Mon / Wed /
  Fri), **Cold dip** (16:30, Tue) and **Cooking** (18:00, Tue / Thu / Sun). Mon-Fri Weekday, Sat and Sun Weekend.
- **Not built**: notifications driven by the blocks (habits keep their own reminders), quantity habits in a block (tap sets the target),
  a way to un-do a task through the block, a Lectures phase (to be defined by the owner).

## Settings (implemented 2026-12-28, package `settings`)
More tab, **Settings**: one screen of app-wide choices, stored in the database (so they travel with a backup): `app_settings`
(key / value) and `message_lines` (database v23).
- **Messages** (about 150 built-in lines, cheeky and self-ironic): how often a message pops up (**Off / Now and then / Often (default) / Always**, `MessageFrequency`), and **Edit the
  messages**: seven kinds (`MessageKind`: habit done, streak milestone, habit missed, long streak lost, task or goal done, overdue task
  done, overdue reminder), each with its own list of lines to change, add, delete, try out ("Try one" shows it in the message bar) or
  reset. The owner's lines replace the built-in ones of that kind; with none of their own the built-in ones are used. Placeholders:
  `{n}` (days) in milestone and long-streak lines, `{name}` and `{status}` in the overdue reminder. `Feedback` keeps the loaded
  settings (`Feedback.load` at app start and before anything speaks from a notification button or the widget).
- **Habits**: where Morning and Midday end for the time-of-day grouping (`DayPartLimits`, default 10:00 and 17:00).
- **Review** (the weekly review: switch, time, weekday, frequency; moved here from the Habits tab) and **Backup**.

## Messages (implemented 2026-10-25, package `feedback`)
- Small encouraging / disappointed lines when a habit is answered or a task is done. `Encouragement` is pure and unit
  tested: shown about 2 times in 3 by default (a setting, see "Settings"); streak milestones (3, 7, 14, 21, 30, 50, 100, 200, 365 days),
  a "no" ending a streak of 7+, and finishing an overdue task are always shown unless messages are off. Never the same line twice in a row.
- In the app: `MessageBar` at the bottom of `MainActivity` fades by itself after 3.5 s (`MessageCenter.show`).
  From a notification button or the widget (app closed): a short system toast (`Feedback.toastSink`).
- Once a day, opening the Tasks tab with something overdue gives a nudge about the worst one (`nudgeAboutOverdue`).

## Backup and restore (implemented 2026-10-25, package `backup`)
- Settings screen (More tab), **Backup** card: **Save a backup** writes a copy of the whole database
  (`epeps_live.db`, after a WAL checkpoint) to a file chosen through the system file picker (`epeps-live-backup-DATE.db`);
  **Restore from a backup** picks such a file, checks it (SQLite header, has the `habits` table, version not newer than
  `AppDatabase.VERSION`), asks for confirmation, keeps the current database once as `before-restore.db` in the app's private
  folder, replaces the database and restarts the app. An older backup is upgraded by the normal migrations.
- No permission and no network: the file picker does the access. Bump `AppDatabase.VERSION` with every schema change.
- Not included: SharedPreferences (only the once-a-day overdue nudge date).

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

The Habits tab has a remembered switch: **By time of day** (the default: Morning before 10:00, Midday until 17:00, Evening after, Anytime when there is no reminder; `DayPart`, taken from the reminder time; each group has a coloured band with "3 / 5" or "all done", habits in reminder-time order) or **Do and avoid**. In the Do and avoid view the habits are listed in two sections, Do and Avoid, each ordered by current streak, shortest first (so the ones being struggled with are on top; on equal streaks the ones not yet answered today come first, then creation order). Tapping a habit opens its detail screen (stats grow there).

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
  and lands on the next selected weekday. Automatic fading is implemented, see "Automatic reminder fading".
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
  - Database is at version 24 (auto-migrations: 1 to 2 added `archivedAt`, 2 to 3 added the three reminder fields,
    3 to 4 added the `review_settings` table, 4 to 5 added the timer tables, 5 to 6 moved sound / vibration out of
    `timer_presets` into `timer_settings` and added `isDraft` (the column removal uses the `TimerAlertsMigration`
    spec), 6 to 7 added `exercises` and `sport_settings`, 7 to 8 added `routines` and `routine_steps`, 8 to 9 added `sport_settings.starterVersion`, 9 to 10 added `routines.category`, 10 to 11 added `tasks`, 11 to 12 added `tasks.dueMinutes` and `tasks.showInWidget`, 12 to 13 added `habits.colorIndex` and `category_colors`).
    Exported schemas are in `app/schemas` and must be committed with every schema change. New non-null columns
    need `@ColumnInfo(defaultValue = ...)` for auto-migration.
- `HabitEntry(id, habitId, date, outcome: SUCCESS|FAILURE, value: Double?, note: String?, answeredAt)`
  - unique on (habitId, date)
  - `value` is unused for YES_NO and exists so quantity habits can be added without restructuring.

### Quantity habits (implemented 2026-10-25)
A habit can count an amount per day instead of a yes / no (`Habit.type = QUANTITY`, `target`, `unit`; database v19). A DO habit
is "at least the target" (8 glasses of water), an AVOID habit "at most the target" (2 coffees). The day's amount is stored in
`HabitEntry.value`, and `habits/domain/QuantityRules` turns it into the usual yes / no when the repository builds the outcomes, so
streaks, review and score are unchanged: while the day runs a shortfall is undecided (an "at least" day is a yes once reached; an
"at most" day is a no once passed); after midnight any logged amount that missed the target is a no; a day with nothing logged is
unanswered, which counts as a yes. An entry without an amount falls back to its stored yes / no, so changing a habit's type loses
nothing. The card shows minus, "5 / 8 glasses" (tap to type an exact amount) and plus over a thin progress bar (green when
reached, red when an at-most limit is passed); reaching the target gives the usual little message. The reminder notification has a
**+1** button instead of Yes / No. In the history calendar a day is changed by typing its amount; in the review a tap stands for the
amount that equals a yes or no (`QuantityRules.amountFor`).

### Automatic reminder fading (implemented 2026-10-25)
Per habit, a switch **Fade automatically** in the Reminder card (`Habit.reminderFade`; database v20). The longer the current streak, the
rarer the reminders (`habits/reminders/ReminderFade`): from 14 days in a row at least every 3rd day, from 30 days once a week, from 60
days every 2 weeks, from 90 days once a month. The steps are fixed. The manual frequency slider stays the base: fading only ever raises
the interval (`Habit.effectiveIntervalDays()` = the larger of the slider and the fade), so a manual "once a week" is never made more
frequent. `Habit.fadeIntervalDays` holds what fading asks for right now and is kept up to date by `HabitRepository.refreshFade`, which
recomputes it from the streak when a reminder fires, after any answer (in the app, from the notification, the calendar, the review), when
the switch is changed and at app start; each time the alarm is rescheduled. A "no" ends the streak, so the reminders return to normal at
once. The card shows "Right now: every 3rd day" (or when fading starts).

### Score architecture (implemented, built to take other functions later)
- The score screen is app-level (`com.example.epeps_live.score`), not part of habits. It is a set of small
  **tables** (`ScoreTable`: id, category, title, columns, rows of strings). Rows are not ranked or compared, so
  unlike things (streak days vs workouts) can sit side by side, each with its own columns.
- Each function contributes via a `ScoreSource` (a flow of tables). `ScoreViewModel.sources` is the one list to
  add to. The screen groups tables under a heading per category and knows nothing about habits or sport.
- Habits provides one table per type, **Do** then **Avoid** (a type with no habits is omitted), columns
  Total / Current / Longest, habits in creation order, achieved habits last in their table marked "(achieved)".
  There is no separate longest-streaks list and no ranking.
- **Sport log** (2026-10-25, database v18): `workout_log` has one line per thing done: date, kind, `name` (the exercise, or
  "Jump rope" / "Interval timer"), `reps`, `seconds`, `routine` (the routine's name) and `session` (lines of one routine run
  share it). Logged when an interval timer or jump rope workout runs to its end (not when stopped; `TimerService`), when a
  routine is stepped through to Finish (one line per exercise, `WorkoutRepository.logRoutine`) and when a gambler result is
  marked **Did it**. It has its own tile on the **Sport menu** (**Log**, route `log`, `SportLogScreen`) with two views, both ending in a **Total** card (sessions, reps, time): **Recent** shows what was done, newest first: a gambler
  exercise, a timer or jump rope workout, or a whole routine run as ONE line named after the routine ("Routine, 6 exercises"; 30
  lines, "Show all"); tap an entry to delete it (a routine run removes all its exercise lines, so it also leaves the totals); **Per exercise** breaks routines up into their exercises and adds everything up per exercise (times done, total
  reps and time), grouped in collapsible category cards like the Exercises screen (category from the exercise library by name,
  its colour, "Other" for names not in the library such as Jump rope; categories alphabetical, Other last). Old lines logged before v18 have the routine's name as the exercise.
- **Score screen** keeps only the summaries: `SportScoreSource` has **Sessions** (All sport / Interval timer / Jump rope /
  Routines / Gambler; Week / Month / Total; a routine run counts once) and **Time** (timer and jump rope only);
  `GoalsScoreSource` has **Weekly goals** (This week "2 / 3", In a row, Best). `TasksScoreSource` has **Tasks / Done** (per task:
  done this month, in total, and the share done before it was overdue; fed by `task_completions`, which logs every "done" from
  2026-12-28 on, so older ones are not counted). Weeks run Monday to Sunday; empty tables are left out. The Score screen is opened from
  the More tab.
- `data/Today.kt` is the shared current-date flow; the activity refreshes it on resume.
- The habits top bar is: Review (text, left), Score (text) and a settings gear (vector `ic_settings`, no icon library).

### Open UI notes
- The detail screen's bottom buttons (Goal achieved / Restore / Delete) work, but the owner dislikes their
  placement. Not urgent; revisit when the detail screen gets its next round of stats.

### Later (explicitly not now)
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


















