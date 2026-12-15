## Offline-First Cloud Synchronization Architecture

ItinerarySync uses **SQLite (Room)** as the local source of truth so all CRUD operations work
seamlessly offline, backed by a **Spring Boot & PostgreSQL** REST API for cloud persistence.

> **Companion Backend
API:** [ItinerarySync Backend (Spring Boot + PostgreSQL)](https://github.com/BoyleJonathan23/itinerarysync-backend)

### 4-Phase Bi-Directional Sync Engine (`Repository.java`)

Triggered automatically on lifecycle resume (`onResume`) and guarded by an `AtomicBoolean` lock to
prevent race conditions, `syncFromBackend()` executes in four ordered phases:

1. **Phase 0A — Pending Deletes:** Pushes locally queued deletions (`isPendingDelete = true`) to
   PostgreSQL—processing child excursions before parent vacations to respect backend relational
   integrity.
2. **Phase 0B — Pending Updates:** Pushes offline edits (`isDirty = true`) via `PUT` requests and
   clears dirty flags upon HTTP 200 confirmation.
3. **Phase 1 & 2 — Offline Creation & ID Remapping:** Pushes newly created offline vacations
   (`isSynced = false`) first, captures the PostgreSQL-generated primary key, remaps any child
   excursions' `vacationId` foreign keys in Room, and then pushes those excursions.
4. **Phase 3 — State Reconciliation & Pruning:** Pulls the latest server state via `GET`, skips
   overwriting any rows with unpushed local changes (`isDirty` or `isPendingDelete`), and prunes
   stale synced rows deleted externally.

### Local Setup (Android + Backend)

1. Start the Spring Boot backend on port `8081`.
2. Forward the local port to your Android emulator or USB-connected device:
   ```bash
   adb reverse tcp:8081 tcp:8081