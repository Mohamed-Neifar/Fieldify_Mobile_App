# Implementation Plan — Smart Terrain Monitoring & Synthetic Data Seeding for Fieldify

Implement a complete Smart Terrain Monitoring module for Managers, powered by an automatic synthetic dataset generator (10,000+ reservations) in SQLite, database migrations for schedules and unavailabilities, MPAndroidChart visualizations, and high-performance SQL aggregations.

## User Review Required

> [!IMPORTANT]
> - **Database Version Upgrade**: `DATABASE_VERSION` will be incremented from `4` to `5`, adding tables `monitoring_seed_runs`, `terrain_schedule`, and `terrain_unavailability`.
> - **Manager Navigation**: A new tab ("Suivi" / Monitoring) will be added to `bottom_nav_manager_menu.xml` and `ManagerDashboardActivity` so managers can directly access the Monitoring dashboard.
> - **Automatic Seeding**: On first app launch, `MonitoringDemoSeeder` will automatically run in the background (via `ExecutorService`) to seed 10,000 synthetic reservations, players, schedules, and favorites without blocking the main thread.

## Open Questions
- None. All requirements strictly adhere to Java 11, native Android XML, SQLite, and MPAndroidChart.

## Proposed Changes

### Database & Seeding Component
#### [MODIFY] [FieldifyDatabaseHelper.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/database/FieldifyDatabaseHelper.java)
- Increment `DATABASE_VERSION` to `5`.
- Add tables in `onCreate` and `onUpgrade`:
  - `monitoring_seed_runs`: tracks seed execution status, start/completion timestamps, record count.
  - `terrain_schedule`: operating hours (`opens_at`, `closes_at`, `slot_minutes`, `is_open`, `day_of_week`) per terrain.
  - `terrain_unavailability`: exceptional closures (`start_datetime`, `end_datetime`, `reason`).
- Insert default operating schedules for all demo terrains during initial data insertion.

#### [NEW] [MonitoringDemoSeeder.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/database/MonitoringDemoSeeder.java)
- Background executor (`ExecutorService`) checking `monitoring_seed_runs`.
- Generates ~100 synthetic players (PLAYER role).
- Generates 10,000 realistic reservations distributed across past 6 months, current month, and coming weeks with statuses (`PENDING`, `CONFIRMED`, `COMPLETED`, `REJECTED`, `CANCELLED`, `EXPIRED`).
- Generates associated invitations, favorites, and notifications.
- Idempotent execution (runs once successfully).

#### [MODIFY] [WelcomeActivity.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/WelcomeActivity.java)
- Trigger `MonitoringDemoSeeder.seedDatabaseIfNeeded(context)` asynchronously on app startup.

### Dependencies & Configuration
#### [MODIFY] [settings.gradle.kts](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/settings.gradle.kts)
- Ensure JitPack repository is configured for MPAndroidChart.

#### [MODIFY] [app/build.gradle.kts](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/build.gradle.kts)
- Add MPAndroidChart dependency: `implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")`.

### Monitoring Repository & Logic
#### [NEW] [MonitoringRepository.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/database/MonitoringRepository.java)
- SQL aggregation methods scoped to authenticated manager (`terrains.manager_id = ?`):
  - `getTotalReservations(managerId, startDate, endDate, terrainId, sportName)`
  - `getEstimatedRevenue(managerId, startDate, endDate, terrainId, sportName)`
  - `getPendingReservationsCount(managerId, terrainId, sportName)`
  - `calculateOccupancyRate(managerId, startDate, endDate, terrainId, sportName)`
  - `getMonthlyReservations(managerId, months)`
  - `getTerrainPerformance(managerId, startDate, endDate)`
  - `getStatusDistribution(managerId, startDate, endDate)`
  - `getOccupancyPerTerrain(managerId, startDate, endDate)`

### Monitoring UI & Navigation
#### [MODIFY] [bottom_nav_manager_menu.xml](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/res/menu/bottom_nav_manager_menu.xml)
- Add monitoring menu item (`nav_manager_monitoring`).

#### [MODIFY] [ManagerDashboardActivity.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/ManagerDashboardActivity.java)
- Handle fragment transaction for `MonitoringFragment`.

#### [NEW] [MonitoringFragment.java](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/java/com/example/fieldify/monitoring/MonitoringFragment.java)
- UI controller for KPIs, filters (Date range, Terrain, Sport), and 4 MPAndroidChart views.

#### [NEW] [fragment_monitoring.xml](file:///C:/Users/User/AndroidStudioProjects/Fieldify_Mobile_App/app/src/main/res/layout/fragment_monitoring.xml)
- Scrollable layout with Summary Cards, Filter Spinners, and BarChart / PieChart views styled with Fieldify orange palette.

## Verification Plan

### Automated Tests
- Run unit/instrumented tests via Gradle build: `./gradlew app:assembleDebug`.

### Manual Verification
- Deploy to device/emulator.
- Verify automatic seeding on first launch (check logs for `MonitoringDemoSeeder`).
- Log in as demo manager (`gestionnaire@fieldify.tn` / `123456`).
- Navigate to the new Monitoring tab.
- Verify summary cards (Total Reservations, Estimated Revenue, Pending, Occupancy Rate).
- Verify charts render correctly (Monthly Reservations, Terrain Performance, Status Distribution, Occupancy).
- Test filters and ensure data updates dynamically.
