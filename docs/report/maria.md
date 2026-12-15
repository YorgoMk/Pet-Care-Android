# Report sections — Maria Moussallem

Draft sections for the final report: user flows, testing, and my contribution
statement. Group 4 · Pet Care Routine and Reminder Log.

## 1. User flows

### Look up a dog breed (issue #7)
1. On **My pets**, tap the paw icon → **Breed guide**.
2. Type a breed (e.g. "beagle") and tap **Search**. A spinner shows while the
   request runs.
3. Results show the breed's photo, temperament, life span and group.
   "No breeds found" if nothing matches.
4. If the search fails, the screen says why (no connection, rejected API key,
   service down with its error code) and offers **Retry**. Pet profiles and
   care tasks keep working offline; only this screen needs the internet.

### Do today's care (issue #5)
1. On **My pets**, tap the checklist icon → **Today's care**.
2. **To do** lists every pet's tasks that are due today or overdue, overdue
   first, each with the pet's name and "Due today" / "Overdue by N days".
3. Tap **Done**. The task moves to **Done today** with the time, and its next
   due date is calculated. A snackbar offers **Undo** for a mis-tap.
4. When nothing is left the screen says "All done for today".
5. Tap the history icon → **Activity history**: everything marked done, grouped
   by day ("Today", "Yesterday", dates), with "Was due …" for late ones. The
   history is stored in Room, so it is still there after the app is closed.

### Get reminded (issue #6)
1. Open a pet → add or edit a care task → switch on **Remind me** and pick a
   time (pre-filled with the default from Settings).
2. On Android 13+, the app asks for notification permission at that moment.
   If the user refuses, the reminder is still saved and the form says
   notifications are off, with a button to the app's notification settings.
3. Around the chosen time on the due date a notification appears
   ("🐾 Luna: Flea drops · Due today"). Tapping it opens **Today's care**.
4. If the task isn't marked done, it reminds again once a day at that time.
   Marking it done removes the notification and moves the reminder to the
   next due date.

### Change reminder settings (issue #8)
1. On **My pets**, tap the gear icon → **Settings**.
2. **Care reminders** pauses or resumes reminders for every task at once.
   Each task keeps its own "Remind me" choice for when they're turned back on.
3. **Default time for new tasks** sets the time pre-filled on the task form.
4. **Notifications** shows whether Pet Care may post notifications, with
   **Send a test notification** and a shortcut to the system settings.
5. The choices are saved (Preferences DataStore) and kept after a restart.

## 2. Testing

### Automated unit tests

`./gradlew testDebugUnitTest` runs **104 JVM unit tests**. None need an
emulator: Room DAOs, the Dog API and WorkManager are replaced by small fakes
in `app/src/test/.../fakes/`, and the settings tests use a real DataStore file
in a temporary folder. My tests:

| Area | Test class | Tests | What it checks |
|---|---|---|---|
| Breed API | `BreedRepositoryTest` | 4 | DTO → model mapping, missing fields, query passed through |
| Breed screen | `BreedViewModelTest` | 12 | loading/results/empty states; failures below |
| Completing care | `CareLogRepositoryTest` | 9 | log + next date, no double completion, overdue catch-up, undo |
| Today's care | `TodayViewModelTest` | 3 | due list order, Done → Done today, undo |
| History | `CareHistoryViewModelTest` | 2 | empty state, grouped by day newest first |
| Reminder timing | `ReminderPlannerTest` | 7 | due-date time, never fires at once when late, daily overdue nudge |
| Reminder scheduling | `TaskReminderSyncTest` | 8 | schedule, replace on edit, off, delete, complete, undo, one per task |
| Reminder form | `CareTaskFormViewModelTest` | 4 of 9 | reminder saved/cleared, default time, paused notice |
| Settings storage | `ReminderSettingsStoreTest` | 3 | defaults, kept after restart, damaged file |
| Settings screen | `SettingsViewModelTest` | 4 | master switch cancels/restores all, default time |

### Failure cases covered

| Failure | How the app reacts | Covered by |
|---|---|---|
| No internet / timeout during breed search | "No internet connection…" + Retry; retry recovers | `noConnectionShowsErrorThenRetryRecovers`, `timeoutIsTreatedLikeNoConnection` |
| API key rejected (401 / 403) | Explains to check `DOG_API_KEY` | `rejectedKeyExplainsWhatToCheck`, `forbiddenKeyIsExplainedLikeARejectedOne` |
| Rate limit (429) / server error (5xx) | Shows the status code | `rateLimitShowsTheStatusCode`, `serverErrorShowsTheStatusCode` |
| Malformed JSON from the API | Generic error, no crash | `malformedResponseShowsAGenericErrorInsteadOfCrashing` |
| Double tap on Done / stale screen | Logged once (unique index + re-read) | `aSecondTapTheSameDayLogsNothing`, `anOccurrenceAlreadyLogged…` |
| Task deleted, done or reminder turned off after scheduling | Reminder cancelled; worker re-reads the task and posts nothing | `deletingTheTaskCancelsItsReminder`, `turningTheReminderOffCancelsIt`, `completingMoves…` |
| Task edited | Old reminder replaced, never duplicated | `editingTheTimeReplacesTheReminder…`, `refreshingTwiceStillLeavesOneReminder` |
| Reminders paused in Settings | All reminders cancelled; new tasks schedule nothing | `switchingRemindersOffCancelsEveryTask…`, `savingATaskWhileRemindersAreOff…` |
| Damaged settings file | Defaults used, no crash | `aDamagedFileFallsBackToTheDefaults…` |
| Notification permission denied | Reminder saved, warning + settings button; worker checks before posting | manual (below): needs a device |

### Manual tests on a device

These need a real phone or emulator, because they involve the system
permission dialog, notifications and WorkManager timing. *Fill in the
result column after running them.*

| # | Steps | Expected | Result |
|---|---|---|---|
| M1 | Task due today, reminder 2 min from now, wait | Notification arrives within a few minutes | |
| M2 | Tap the notification | App opens on Today's care | |
| M3 | Mark the task done while its notification is showing | Notification disappears | |
| M4 | Switch on Remind me, choose **Don't allow** | Reminder saved; red "notifications are off" note + settings button | |
| M5 | Settings → Send a test notification with permission denied | "Couldn't send it" message | |
| M6 | Allow notifications in system settings, go back | Warning disappears | |
| M7 | Settings → turn Care reminders off, wait past a reminder time | No notification | |
| M8 | Turn reminders back on | Next reminder arrives | |
| M9 | Change the default time, close and reopen the app | New time kept | |
| M10 | Airplane mode → Breed guide search | "No internet connection" + Retry | |
| M11 | Wrong `DOG_API_KEY` → search | Rejected-key message | |
| M12 | Mark tasks done, force-stop the app, reopen | Done today and history still there | |
| M13 | Restart the phone with a reminder pending | Reminder still arrives (WorkManager survives reboot) | |

### Known limits
- Reminder timing is approximate (WorkManager, no exact alarms); Android may
  delay a reminder by a few minutes in Doze or battery saver.
- No instrumented (on-device) tests; device behaviour is covered by the manual
  checklist above.

## 3. Contribution statement (draft — edit before submitting)

I (Maria Moussallem) built the breed guide, today's care and activity history,
care reminders, and the reminder settings:

- **Breed guide** (issue #7, PR #10): Retrofit/Gson client for TheDogAPI with an
  OkHttp interceptor for the API key, repository mapping, and a screen with
  loading, results, empty and error-with-Retry states.
- **Today's care and activity history** (issue #5, PR #14): `care_logs` Room
  table with a migration, one-completion-per-occurrence rule, undo, and the
  Today's care and Activity history screens.
- **Reminders** (issue #6, PR #15): per-task reminder time, WorkManager
  scheduling (one unique job per task), notification permission handling, and
  rescheduling on edit, delete, completion and undo.
- **Settings and delivery** (issue #8): DataStore reminder preferences, the
  Settings screen, failure tests for the API and reminders, and these report
  sections.
- **Reviews:** I reviewed and approved Yorgo's PR #9 (pet profiles, project
  setup). *[Add any other reviews, e.g. #11 / #13, if you reviewed them
  outside GitHub.]*

Yorgo built app setup and navigation, pet profiles, and care tasks with
recurrence, which my features build on. *[Adjust the split and add anything
you did together.]*

Some of the code in my PRs was written with help from an AI coding assistant
(Claude Code), which I reviewed, tested and take responsibility for. *[Keep,
reword or remove this sentence to match the course policy.]*
