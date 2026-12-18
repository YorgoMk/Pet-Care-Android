# Pet Care Routine and Reminder Log

Android app for pet owners who want one place for their pets' profiles, routine care and reminders.

Android Development course project · Group 4 · Yorgo Moukarzel and Maria Moussallem

## Project idea and intended users

Pet owners who look after one or more pets have to remember feeding, grooming, flea and worm treatments and vet check-ups, each on its own schedule. Today those details live in notes, messages and memory, so routine care gets missed or done twice. Pet Care keeps each pet's profile, its repeating care tasks, a daily checklist with a history of what was done, and reminders in one app that works offline.

It is meant for everyday pet owners and families who share the care of a pet. It is not a veterinary tool: see [Scope](#scope).

## Status

| Feature | Owner | Status |
|---|---|---|
| App setup, navigation, pet profiles | Yorgo | Done |
| Dog breed guide (API) | Maria | Done |
| Care tasks and recurrence | Yorgo | Done |
| Today's care and activity history | Maria | Done |
| Reminders | Maria | Done |
| Settings | Maria | Done |

A short demo video of the full app is in [`docs/demo.mp4`](docs/demo.mp4). An installable APK is attached to the [latest release](https://github.com/YorgoMk/Pet-Care-Android/releases/latest).

## How to run

Requirements: Android Studio (recent stable version) and an emulator or phone with Android 8.0 (API 26) or newer.

1. Clone the repository:
   ```
   git clone https://github.com/YorgoMk/Pet-Care-Android.git
   ```
2. Open the `Pet-Care-Android` folder in Android Studio and wait for Gradle sync to finish.
3. Breed guide only: get a free key at [thedogapi.com](https://thedogapi.com) and add this line to `local.properties` in the project folder (the file is ignored by Git, so the key is never committed):
   ```
   DOG_API_KEY=your_key_here
   ```
   Without a key, pet profiles work normally and the breed search shows "The breed service rejected the API key".
4. Select the `app` run configuration and press Run.
5. Unit tests:
   ```
   ./gradlew testDebugUnitTest
   ```

## Features

### Pet profiles (Yorgo)

- Create, view, edit and delete pet profiles: name, species, breed, birth date, weight and notes.
- Validation: name required (max 30 characters), weight between 0 and 150 kg (comma or dot), birth date not in the future.
- Stored in Room, so profiles are still there after the app is closed and reopened.

| Empty list | Validation | Filled form | Pet list |
|---|---|---|---|
| ![](docs/screenshots/01-empty-list.png) | ![](docs/screenshots/02-validation-errors.png) | ![](docs/screenshots/03-filled-form.png) | ![](docs/screenshots/04-pet-list.png) |

| Pet detail | Edit | Delete confirmation | After restart |
|---|---|---|---|
| ![](docs/screenshots/05-pet-detail.png) | ![](docs/screenshots/06-edit-pet.png) | ![](docs/screenshots/07-delete-dialog.png) | ![](docs/screenshots/08-after-restart.png) |

### Care tasks and recurrence (Yorgo)

- Each pet has its own care tasks, shown on the pet's detail screen, soonest due first.
- A task has a name, a category (food, grooming, medication, vet visit, walk/play, other), a repeat rule ("every N days, weeks or months"), a start date and notes.
- The next due date is calculated with `java.time`: monthly tasks that start on the 31st fall on the last day of shorter months (28 or 29 February), and the schedule always counts from the start date, so it never drifts.
- Each task shows "Due today", "Due in 3 days" or "Overdue by 2 days".
- Renaming a task keeps its due date; changing the repeat rule or start date recalculates it.
- Stored in a `care_tasks` Room table linked to `pets`: deleting a pet deletes its tasks. A migration (version 1 → 2) keeps existing pets when the app updates.
- `CareSchedule.firstAfter()` gives the next due date after a completion, ready for the care log and reminders.

| Tasks on a pet | New task | Edit task |
|---|---|---|
| ![](docs/screenshots/14-pet-tasks.png) | ![](docs/screenshots/15-new-task.png) | ![](docs/screenshots/16-edit-task.png) |

### Dog breed guide (Maria)

- Opened from the paw icon on "My pets". The user types a breed name and taps Search.
- `GET https://api.thedogapi.com/v1/breeds/search?q=...` with Retrofit and Gson. An OkHttp interceptor adds the `x-api-key` header from `BuildConfig.DOG_API_KEY`.
- The screen shows a start message, a loading spinner, results, "No breeds found", or an error with Retry.
- Errors are told apart: no connection, rejected key (401/403), server error (5xx, with the code).
- Pet profiles keep working offline; only this screen needs the internet.

| Entry point | Start | Results | No match | Offline error |
|---|---|---|---|---|
| ![](docs/screenshots/09-pet-list-guide-button.png) | ![](docs/screenshots/10-breed-start.png) | ![](docs/screenshots/11-breed-results.png) | ![](docs/screenshots/12-breed-no-match.png) | ![](docs/screenshots/13-breed-error.png) |

### Today's care and activity history (Maria)

- Opened from the checklist icon on "My pets". It lists every pet's tasks that are due today or overdue, most overdue first, each with a **Done** button.
- Done saves the completion in a care log and moves the task to its next due date. An overdue task catches up: a daily task missed for a week moves to tomorrow. A bar offers **Undo**, which removes the log entry and puts the task back.
- Each occurrence can be completed only once: the task is read again before saving, and a unique index on (task, due date) blocks a second entry.
- **Activity history** (clock icon) groups every completion by day, with the time it was done and "Was due …" for late ones. The log keeps the task's name, so it still reads correctly after a task is renamed or deleted.
- Stored in a `care_logs` Room table (database version 3), so the history survives closing the app.

| Today's care | Done, with Undo | Activity history |
|---|---|---|
| ![](docs/screenshots/17-today.png) | ![](docs/screenshots/18-done-undo.png) | ![](docs/screenshots/19-history.png) |

### Reminders (Maria)

- Each care task has a "Remind me" switch and a time (default 09:00) on its form.
- The reminder fires around that time on the task's due date. If the task is still not done, it fires again once a day at the same time until it is marked done. Saving a task after its time has passed never fires a reminder straight away.
- **Timing is approximate.** WorkManager runs the reminder at or after the chosen time; Android can delay it by a few minutes (Doze, battery saver). The app does not use exact alarms.
- Saving, editing, deleting, completing or un-completing a task reschedules its reminder from what is stored. WorkManager keeps one unique piece of work per task, so there are never duplicate reminders, and a repeat reminder replaces the earlier notification instead of stacking.
- Android 13+: the notification permission is requested when the switch is turned on. If it is denied, the reminder is still saved and the form says notifications are off, with a button to the app's notification settings. The worker checks the permission before posting.
- Tapping a notification opens Today's care.

| Reminder on a task | Notifications turned off | The notification |
|---|---|---|
| ![](docs/screenshots/20-task-reminder.png) | ![](docs/screenshots/21-reminder-off.png) | ![](docs/screenshots/22-notification.png) |

### Settings (Maria)

- Opened from the gear icon on "My pets".
- **Care reminders** switch pauses or resumes reminders for every task at once; each task keeps its own "Remind me" choice. Pausing cancels all scheduled reminders, resuming reschedules them.
- **Default time for new tasks** is pre-filled when a new task's reminder is switched on.
- **Notifications** shows whether Pet Care may post notifications, with a **Send a test notification** button and a shortcut to the system settings.
- Stored with Preferences DataStore, so the choices are kept after the app is closed. A damaged settings file falls back to the defaults.

## Technical design

- **UI:** Jetpack Compose with Material 3. Each screen is a stateless composable that receives a UI state and callbacks; a small `Route` composable connects it to its ViewModel.
- **Navigation:** one Activity and a Navigation Compose `NavHost`. Routes: `pets` (start), `pets/add`, `pets/{petId}`, `pets/{petId}/edit`, `pets/{petId}/tasks/add`, `pets/{petId}/tasks/{taskId}`, `today`, `history`, `settings`, `breed-guide`. Only the NavHost calls `navigate()` and `popBackStack()`.
- **State:** one ViewModel per screen, exposing `StateFlow`; work runs in `viewModelScope`.
- **Local storage:** Room (`pets`, `care_tasks` and `care_logs` tables, version 4 with a migration for each step) behind `PetRepository`, `CareTaskRepository` and `CareLogRepository`. Reads are `Flow`s, writes are `suspend` functions. Reminder settings in Preferences DataStore (`ReminderSettingsStore`).
- **Network:** Retrofit `DogApiService` behind `BreedRepository`, which maps `BreedDto` to `Breed`.
- **Dependencies:** a small `AppContainer` built in `PetCareApplication` creates the database and repositories once; `AppViewModelProvider` builds the ViewModels.
- **Background work:** WorkManager. One unique `OneTimeWorkRequest` per task (`reminder-<taskId>`); `ReminderWorker` re-reads the task before notifying. See "Reminders" above.

Data flow for "Save pet": the screen calls `onSave()` → `PetFormViewModel` validates and calls `PetRepository.savePet()` in `viewModelScope` → `PetDao.upsert()` writes to Room → Room's `Flow` emits the new list → `PetListViewModel` maps it to `PetListUiState` → Compose redraws.

```
app/src/main/java/com/usj/petcare/
  model/             Pet, Species, PetAge, Breed, CareTask, CareSchedule, CareLog, ReminderPlanner
  data/local/        AppDatabase, DAOs and entities for pets, care tasks and care logs
  data/remote/       DogApiService, DogApiClient, BreedDto
  data/repository/   PetRepository, CareTaskRepository, CareLogRepository, BreedRepository
  data/reminders/    ReminderWorker, scheduler, sync and notifier
  data/AppContainer.kt
  ui/navigation/     PetCareNavHost
  ui/view_model/     ViewModels and PetFormValidator
  ui/pets/           pet list, detail and add/edit screens
  ui/tasks/          care task form and task row
  ui/today/          today's care, activity history
  ui/breeds/         breed guide screen
  ui/settings/       reminder settings screen
  ui/theme/          Material 3 theme
app/src/test/        112 unit tests (validation, schedule and reminder dates, repositories, settings, ViewModels) with fake DAO and API
```

Built with Kotlin 2.2, AGP 9.4, Compose BOM 2026.02, Navigation 2.10, Room 2.8 (KSP), Retrofit 3.0, WorkManager 2.12. minSdk 26, targetSdk 37.

## Team members and contributions

| Member | Built | Pull requests |
|---|---|---|
| **Yorgo Moukarzel** | Project setup (Gradle version catalog, Compose, Room with KSP, theme), navigation graph and the manual dependency container; pet profiles (Room table, repository, list/detail/form screens, validation); care tasks and recurrence (`CareSchedule` date logic, `care_tasks` table and migration 1→2, task form with Next due preview); breed guide review fixes; README, screenshots and slides. Reviewed and tested Maria's PRs on the emulator. | #9, #11, #12, #13, #16, #19 |
| **Maria Moussallem** | Dog breed guide (Retrofit/Gson client for TheDogAPI, API key interceptor, loading/empty/error states with Retry); today's care and activity history (`care_logs` table, one completion per occurrence, undo); reminders (WorkManager, notification permission, rescheduling on every change); reminder settings (DataStore); the 13-step device checklist and the fix for editing a task after marking it done. Reviewed Yorgo's PRs. | #10, #14, #15, #17, #18, #20 |

### Workflow

- One issue and one short-lived branch per work package, merged through a pull request reviewed by the other member; changes to the other member's files are listed in each pull request.
- Secrets stay in `local.properties`, which is never committed.
- The final report, with user flows, architecture and the device checklist, is in [`docs/report/Pet-Care-Final-Report.pdf`](docs/report/Pet-Care-Final-Report.pdf).

## Known limitations and future improvements

**Limitations**

- **Approximate reminders.** WorkManager does not promise an exact time; Android may delay a reminder by a few minutes in Doze or battery saver.
- **Breed guide needs the internet.** Search results are not cached. Everything else (pets, tasks, the log, reminders, settings) works offline.
- **Dogs only.** TheDogAPI covers dog breeds; other species have no breed guide.
- **API key inside the app.** The free key is built into the APK, which is acceptable only because it is a free, rate-limited key.
- **No instrumented tests.** 112 unit tests run on the computer; behaviour on a device is covered by a manual checklist.

**Future improvements**

- Exact-time reminders as an option, with the `SCHEDULE_EXACT_ALARM` permission.
- Cache breed results in Room so the guide also works offline, and add TheCatAPI for cats.
- Photos on pet profiles and export of the care history (PDF or CSV) to show a vet.
- Sharing a pet between family members, which would need an account and a backend.
- Compose UI tests and Room migration tests on a device.

## Scope

The app helps owners organise routine care. It does not diagnose symptoms, recommend treatments, integrate veterinary records or handle payments.
