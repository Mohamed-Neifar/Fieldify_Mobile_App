# Task List — Smart Terrain Monitoring & Synthetic Seeding

- `[x]` Update build configuration (add JitPack and MPAndroidChart dependency) `[1]`
- `[/]` Update `FieldifyDatabaseHelper` with database version 5 and schema additions (`monitoring_seed_runs`, `terrain_schedule`, `terrain_unavailability`) `[2]`
- `[x]` Implement `MonitoringDemoSeeder` for automatic background data generation (10,000 reservations, schedules, players) `[3]`
- `[/]` Integrate `MonitoringDemoSeeder` startup trigger in `WelcomeActivity` `[4]`
- [ ] Implement `MonitoringRepository` with high-performance SQL aggregation queries scoped to manager ID `[5]`
- [ ] Update manager bottom navigation menu (`bottom_nav_manager_menu.xml`) and `ManagerDashboardActivity` `[6]`
- [ ] Create `fragment_monitoring.xml` layout and `MonitoringFragment.java` with summary cards, filters, and MPAndroidChart views `[7]`
- [ ] Build, verify, and test the complete module `[8]`
