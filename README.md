## 🌐 Live Cloud Deployment

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room_DB-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Retrofit](https://img.shields.io/badge/Retrofit-48B983?style=for-the-badge&logo=square&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit_4-25A162?style=for-the-badge&logo=junit5&logoColor=white)
![Render](https://img.shields.io/badge/API_on_Render-46E3B7?style=for-the-badge&logo=render&logoColor=black)


> **Backend API:** Powered by a live Spring Boot 3 + PostgreSQL REST API deployed on Render — view
> the backend repository here:
> **[itinerarysync-backend](https://github.com/BoyleJonathan23/itinerarysync-backend)**

> ## 📲 Download APK

Try the app directly on any Android device (Android 8.0 / API 26 or higher) without building from
source:

[![Download Latest APK](https://img.shields.io/badge/Download_APK-Latest_Release-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/BoyleJonathan23/ItinerarySync/releases/latest)

1. Download **`ItinerarySync.apk`** from
   the [Latest Release](https://github.com/BoyleJonathan23/ItinerarySync/releases/latest) page.
2. Open the file on your Android device (allow **Install unknown apps** if prompted).
3. Launch **ItinerarySync**—the first sync may take ~30–60 seconds while the free-tier Render
   backend wakes up from sleep.

The backend REST API is deployed live on **Render** (Docker) and backed by a **Neon Serverless
PostgreSQL** database:

* **Base URL:** `https://itinerarysync-api.onrender.com/api/`
* **Endpoints:** `GET/POST/PUT/DELETE /api/vacations` and `/api/excursions`

> **Note:** Render's Free tier spins down after 15 minutes of inactivity. The first request after an
> idle period may take ~30–60 seconds while the container wakes up; the Android Retrofit client is
> configured with extended timeouts to handle cold starts gracefully.

## 🔄 Offline-First Sync Architecture

* **Local Source of Truth:** Room (SQLite) stores vacations and excursions locally with `isSynced`,
  `isDirty`, and `isPendingDelete` flags.
* **Unified Sync Pipeline:** All CRUD operations (`insert`, `update`, `delete`) persist locally
  first and delegate network synchronization exclusively to `Repository.syncFromBackend()`.
* **Race-Condition Prevention:** A process-wide `static AtomicBoolean isSyncing` lock prevents
  overlapping background sync threads across multiple activities (`VacationList`, `VacationDetails`,
  `ExcursionDetails`) from issuing duplicate `POST` or `DELETE` requests.
* **Phased Execution:**
    1. **Phase 0A:** Push pending offline deletes (`DELETE`, excursions first then vacations).
    2. **Phase 0B:** Push pending local edits (`PUT` for dirty synced records).
    3. **Phase 1:** Push unsynced offline vacations (`POST`) and remap local IDs to server-assigned
       PostgreSQL IDs across child excursions.
    4. **Phase 2:** Push unsynced offline excursions (`POST`).
    5. **Phase 3:** Pull the latest state from PostgreSQL and prune stale local rows.
