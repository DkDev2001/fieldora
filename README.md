# Fieldora — Field Visit Logger

A small offline-first Android app for field agents to record shop visits and review today's activity.

## Features

- Log a shop, outcome, and optional note without waiting for connectivity.
- Store visits locally in Room and show today's visits newest first.
- Show Pending, Retrying, or Synced status on each visit.
- Retry pending visits with **Sync now**; the UI stays backed by local Room data.
- Edit or delete a visit from its card menu.
- Toggle Light/Dark appearance with an animated, custom-drawn sun/moon switch; the choice is saved across launches.
- Draw edge-to-edge with status, navigation, and cutout insets applied to the app content.
- Use arrow-only back navigation, custom action icons, taller outcome selection rows, and bold, larger primary actions.
- Use the supplied shop-location artwork as an optimized WebP launcher icon.

## Stack

Kotlin, native Android Views with XML layouts and ViewBinding, MVVM, Room, coroutines/Flow, Material Components with custom Fieldora style resources, and a local fake sync service.

## Run

1. Open this folder in Android Studio and let Gradle sync.
2. Use Android Studio's Run action with an emulator or connected Android device (API 26+).
3. Or build a debug APK from this folder with `./gradlew assembleDebug`.

## Offline storage and sync

`VisitRepository.save` inserts each visit into Room first. The home screen observes Room's flow, so saved visits remain visible after app restarts. `FakeVisitSyncService` acts as a local deterministic endpoint stub and accepts visits using their stable UUID. A sync exception leaves the item in Room with a retry status and error message. Use **Sync now** to retry; pending records are also checked when the app opens. Replace the fake service with an API-backed implementation when an endpoint is available.

## Verification

- `./gradlew assembleDebug --offline` — passed.
- Manually exercised on the API 36.1 emulator: empty state, blank shop/outcome validation, outcome selection, local save and synced status, process restart persistence, edit, delete confirmation, Light/Dark switching and persistence, dark dropdown/input contrast, edge-to-edge system-bar insets, and the revised home/form layouts.
- Captured current light and dark home/form screenshots plus the taller light-mode outcome dropdown.
- No automated tests are included yet; the fake sync service always succeeds, so the exception/retry branch was not forced during the manual run.

## Limitations

- Sync is a local stub, not a real backend; no network request is made.
- Retry is triggered on app launch or manually. WorkManager connectivity scheduling is not included.
- Photo attachments and automated persistence/sync tests are not included.
