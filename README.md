# FIELDIFY
### Sports Facility Booking & Management Platform

**A native Android application powered by a Spring Boot backend, designed to simplify sports facility booking, reservation management, and operational monitoring.**

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square" alt="Android"/>
  <img src="https://img.shields.io/badge/Language-Java%2011-orange?style=flat-square" alt="Java 11"/>
  <img src="https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?style=flat-square" alt="Spring Boot"/>
  <img src="https://img.shields.io/badge/Architecture-REST%20API-blue?style=flat-square" alt="REST API"/>
  <img src="https://img.shields.io/badge/UI-XML%20%7C%20Material%20Design-757575?style=flat-square" alt="XML and Material Design"/>
</p>

---

## Overview

Fieldify is a sports facility booking and management platform built around two independent projects:

- **Android Client:** A native mobile application developed using Java and XML.
- **Spring Boot Backend:** A REST API responsible for business logic, data management, and centralized persistence.

The application provides distinct experiences for players and facility managers. Players can discover sports facilities and manage their reservations, while managers can oversee their facilities, handle booking requests, and monitor operational performance.

A dedicated **Manager Monitoring Dashboard** provides a consolidated view of reservation activity, estimated revenue, pending requests, occupancy, and terrain performance.

The architecture combines centralized backend data management with local Android storage for appropriate caching and demonstration scenarios.

---

## Platform Highlights

| Player Experience | Manager Experience |
|---|---|
| Browse available sports facilities | Manage owned sports facilities |
| Explore terrain details and equipment | Review and process reservation requests |
| Search and filter terrains | Track reservation activity |
| Create and manage reservations | Monitor facility performance |
| Manage invitations and personal activity | Analyze operational statistics |

### Manager Monitoring Dashboard

The monitoring interface is designed around a clean, light-mode visual system that follows Fieldify's existing application identity.

**Key performance indicators**

- Total Réservations
- Revenu Estimé
- En Attente
- Taux Occupation

**Data visualizations**

- Évolution Mensuelle des Réservations
- Performance par Terrain
- Répartition des Statuts

**Interactive controls**

- Period selection, including `6 Derniers mois`.
- Terrain selection, including `Tous les terrains`.
- Refreshable monitoring information.

The dashboard uses MPAndroidChart to present reservation trends and terrain performance.

Monitoring statistics are retrieved from the Spring Boot backend. Android SQLite is not treated as an independent source of live monitoring statistics.

---

## Core Technical Features

### 1. Native Android Architecture

The mobile application is developed using Java and native XML layouts.

- Native Android Activities and Fragments.
- Material Design components.
- Responsive layouts for different screen sizes.
- Retrofit-based backend communication.
- Structured local storage using SQLite.
- Session management using SharedPreferences.

### 2. Manager Monitoring & Analytics

A dedicated dashboard provides managers with a consolidated view of their facility activity.

- Balanced 2 × 2 KPI summary cards.
- French-compatible financial number formatting.
- Interactive period and terrain filters.
- Reservation trend visualization.
- Terrain performance comparison.
- Reservation status distribution.
- Clear loading, empty, and error states.

Charts and statistics are populated using real Spring Boot responses rather than hardcoded demonstration values.

### 3. Synthetic Data Initialization

The Android project includes `MonitoringDemoSeeder`, which supports local demonstration data generation.

Its configured responsibilities include:

- Generating up to 10,000 synthetic reservations.
- Creating approximately 100 synthetic players.
- Populating supporting schedules and favorites.
- Saving demonstration records in local SQLite.
- Executing in the background.
- Using idempotent initialization to avoid repeating successful seeding unnecessarily.

**Data separation:** Local demonstration records are not authoritative backend records. Live monitoring statistics must be retrieved from Spring Boot. Local data must not silently replace unavailable backend responses with fabricated statistics.

### 4. Automatic Backend Discovery

Fieldify includes `BackendDiscoveryManager` to simplify network configuration during development.

**Android Emulator**

Uses the standard host-machine bridge:

`http://10.0.2.2:8081/`

**Physical Android Device**

Uses Android Network Service Discovery (NSD) to discover a Spring Boot service advertising:

`_fieldify-api._tcp.`

The backend uses port `8081`.

When discovery is unavailable, the application can use its configured fallback address.

This discovery mechanism requires the backend to advertise the corresponding mDNS service and the local network to permit discovery traffic.

### 5. Centralized Spring Boot Integration

Spring Boot acts as the authoritative source of truth for shared business data.

Centralized backend responsibilities include:

- User and account management.
- Sports and terrain information.
- Reservation operations.
- Manager-related operations.
- Monitoring statistics and aggregations.

Android communicates with the backend through REST endpoints using Retrofit and Gson.

SQLite remains available for local storage and caching where appropriate. It must not become a competing source of truth for shared business operations.

---

## System Architecture

```mermaid
flowchart TD
    subgraph Android["Android Application — Java / XML"]
        UI["Activities & Fragments"]
        REPO["Repository Layer"]
        API["Retrofit API Client"]
        LOCAL[("SQLite Local Storage")]
        UI --> REPO
        REPO --> API
        REPO <--> LOCAL
    end

    subgraph Backend["Spring Boot Backend — Separate Project"]
        CTRL["REST Controllers"]
        SERVICE["Business Services"]
        JPA["Spring Data JPA"]
        DB[("H2 / MySQL Database")]
        CTRL --> SERVICE
        SERVICE --> JPA
        JPA --> DB
    end

    API <-->|"HTTP / JSON"| CTRL
```

**Data ownership principle:** Spring Boot manages shared business data. Android communicates through the API and may keep local copies for caching or offline scenarios. Monitoring statistics must originate from backend data.

---

## Technology Stack

### Android Client

| Component | Technology |
|---|---|
| Language | Java 11 |
| UI | XML Layouts |
| UI Components | Material Components |
| Charts | MPAndroidChart 3.1.0 |
| Maps | osmdroid |
| Networking | Retrofit 2 |
| Serialization | Gson Converter |
| Local Database | SQLite |
| Database Helper | `FieldifyDatabaseHelper` |
| Session Management | SharedPreferences / `SessionManager` |
| Backend Discovery | Android NSD |

### Spring Boot Backend

| Component | Technology |
|---|---|
| Language | Java |
| Framework | Spring Boot |
| Persistence | Spring Data JPA |
| Database | H2 / MySQL, depending on configuration |
| API | REST / HTTP / JSON |
| Build Tool | Maven |

**Backend repository:**  
[Fieldify Spring Backend](https://github.com/Rayen74/fieldify-spring-backend/tree/main/Back-End-Spring-Boot/fieldify-backend)

---

## Project Structure

The Android and Spring Boot projects are maintained independently.

```text
Fieldify/
│
├── Fieldify_Mobile_App/
│   │
│   └── app/
│       └── src/
│           └── main/
│               ├── java/
│               │   └── com/example/fieldify/
│               │       ├── activities/
│               │       ├── fragments/
│               │       ├── adapters/
│               │       ├── models/
│               │       ├── database/
│               │       ├── network/
│               │       ├── repository/
│               │       └── utils/
│               │
│               ├── res/
│               │   ├── layout/
│               │   ├── drawable/
│               │   ├── values/
│               │   └── menu/
│               │
│               └── AndroidManifest.xml
│
└── fieldify-backend/
    │
    └── src/
        └── main/
            ├── java/
            │   └── ...
            └── resources/
                └── application.properties
```

The package names and folders above illustrate the logical organization. Refer to the actual repository for the complete source structure.

---

## System Requirements

### Android Development

- Android Studio compatible with the project's Gradle and Android Gradle Plugin versions.
- Android SDK configured for the project.
- Java 11 source compatibility.
- Compile SDK: 37, as configured in the project.
- Target SDK: 37, as configured in the project.
- Minimum SDK: 24.

### Spring Boot Backend

- JDK 21 for the current backend build configuration.
- Maven Wrapper or compatible Maven installation.
- H2 or MySQL, depending on the active database configuration.
- Network access between the Android device and the backend.

Use the Java version configured by each project's build files. The Android source compatibility and the backend JDK requirement are separate settings.

---

## Installation & Setup

### Step 1 — Start the Spring Boot Backend

Clone the backend repository:

```bash
git clone https://github.com/Rayen74/fieldify-spring-backend.git
```

Open the backend project directory:

```bash
cd fieldify-spring-backend/Back-End-Spring-Boot/fieldify-backend
```

Verify the Java version:

```bash
java -version
```

The current backend build requires JDK 21.

**Windows PowerShell**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS**

```bash
./mvnw spring-boot:run
```

Keep the backend process running.

The expected server port is:

```text
8081
```

Verify the available API endpoints using the actual controller mappings in the backend project. Example endpoints include:

```text
http://localhost:8081/api/terrains
http://localhost:8081/api/sports
```

### Step 2 — Configure Network Connectivity

The Android application and backend must be able to communicate over the network.

| Environment | Backend address |
|---|---|
| Windows host | `http://localhost:8081/` |
| Android Emulator | `http://10.0.2.2:8081/` |
| Physical Android device | Backend PC's LAN IP on port `8081` |

**Physical device requirements**

1. Connect the Android phone and backend computer to the same Wi-Fi network.
2. Ensure the backend listens on the appropriate network interface.
3. Allow inbound TCP traffic on port `8081` through Windows Firewall.
4. Allow local mDNS discovery traffic on UDP port `5353` when using automatic discovery.
5. Ensure the backend advertises `_fieldify-api._tcp.` if NSD discovery is enabled.

If automatic discovery fails, verify the configured fallback IP in `BackendDiscoveryManager`.

### Step 3 — Open and Run the Android Application

1. Open `Fieldify_Mobile_App` in Android Studio.
2. Wait for Gradle synchronization to complete.
3. Verify the configured SDK and Java compatibility.
4. Connect an Android emulator or physical device.
5. Build and run the application.

### Step 4 — Verify Backend Integration

With Spring Boot running, verify that:

- Terrains are retrieved from the backend.
- Sports are retrieved from the backend.
- Reservation operations use the backend.
- Manager operations respect the authenticated user's permissions.
- Monitoring statistics come from Spring Boot.
- Refreshing the Monitoring screen retrieves updated backend information.

Local SQLite records must not be mistaken for current backend records.

---

## Demo Credentials

The following development credentials are intended for testing the Manager Dashboard, provided that the backend initialization process creates the corresponding account.

| Field | Value |
|---|---|
| Email | `gestionnaire@fieldify.tn` |
| Password | `123456` |
| Role | `MANAGER` |

After successful authentication:

1. Open the Manager Dashboard.
2. Navigate to the `Suivi` tab.
3. Explore the KPI cards.
4. Change the monitoring period.
5. Filter by terrain.
6. Review reservation trends and terrain performance.

These credentials are for development and demonstration only. Do not use them in a production environment.

---

## Data Persistence & Environment Notes

The active database configuration determines whether backend records survive a restart.

For example, an H2 configuration using:

```properties
spring.datasource.url=jdbc:h2:mem:fieldifydb
```

creates an in-memory database. Its data is lost when the Spring Boot process stops.

For persistent development data, use a file-based H2 configuration or a properly configured MySQL database.

Before relying on the initialized dataset, verify the active database URL and initialization behavior.

The Android synthetic data seeder and Spring Boot data initializer are separate mechanisms. Data created in local SQLite is not automatically inserted into the Spring Boot database.

---

## Troubleshooting

| Problem | What to check |
|---|---|
| `mvnw.cmd` not recognized in PowerShell | Run `.\mvnw.cmd spring-boot:run` from the backend project directory. |
| Java release version error | Check `java -version` and ensure Maven uses JDK 21. |
| Android cannot reach the backend | Verify the backend is running, the IP address, port, and firewall rules. |
| Emulator connection fails | Use `10.0.2.2`, not `localhost`. |
| Physical phone connection fails | Confirm both devices are on the same network and TCP port `8081` is accessible. |
| NSD cannot discover the backend | Check backend service advertisement and UDP port `5353`. |
| Monitoring data is missing | Inspect the Spring Boot API response and backend database, rather than relying on SQLite counts. |
| Records disappear after backend restart | Check whether the active H2 configuration uses `jdbc:h2:mem:`. |
| API returns unauthorized | Verify the authentication token, user role, and endpoint permissions. |

---

## Development Principles

Fieldify follows these architectural principles:

- **Separation of concerns:** Android presentation and backend business logic remain separate.
- **Centralized data ownership:** Spring Boot manages shared application data.
- **Native Android experience:** Java and XML are retained for the mobile application.
- **Reliable communication:** Retrofit handles API requests and responses.
- **Data integrity:** Business validation and reservation rules are enforced by the backend.
- **Graceful failure handling:** Network failures should not silently become fabricated success responses.
- **Maintainability:** Existing components and repositories should be reused where appropriate.

---

## Repository

**Android Application:** [Fieldify Mobile App](https://github.com/Mohamed-Neifar/Fieldify_Mobile_App)

**Spring Boot Backend:** [Fieldify Spring Backend](https://github.com/Rayen74/fieldify-spring-backend/tree/main/Back-End-Spring-Boot/fieldify-backend)

---

<p align="center">
  <strong>FIELDIFY</strong><br/>
  Sports Facility Booking & Management<br/>
  <sub>Native Android · Spring Boot · Centralized Data · Operational Analytics</sub>
</p>