# Online Travel Booking Platform — Review 2 Technical Report

**Project:** `com.travel:travel-booking-platform` (`1.0-SNAPSHOT`, WAR)  
**Database:** MySQL (`travel_db` — 13 tables)  
**Build & Packaging:** Apache Maven + Jakarta Servlet 6.0 / JSP + JSTL 3.0 + JDBC (`mysql-connector-j`)  
**Java Target:** Java 17  

---

## 1. Executive Summary

The Online Travel Booking Platform is a three-role, server-rendered Java web application built on a layered Jakarta Servlet / JSP / JDBC architecture. Travelers can search and book hotels, flights, and rental cars, manage bookings with transactional availability restoration on cancellation, design day-wise custom itineraries, and exchange AJAX-polled messages with travel agents. Travel Agents create listings (submitted for Admin approval), manage pricing/availability, build travel packages, confirm/cancel bookings on their services, and respond to traveler messages. Administrators govern user accounts (create, edit, role assignment, activate/deactivate, delete), approve or reject agent listings, oversee bookings and travel packages, inspect platform analytics, and manage persistent system configuration settings (`settings` table).

---

## 2. Technology Stack & Layered Architecture

### 2.1 Technology Stack (Observed from `pom.xml` and `WEB-INF/web.xml`)

| Layer | Technology / Library | Version / Detail |
| :--- | :--- | :--- |
| Language & Runtime | Java SE | Target `17` (`maven-compiler-plugin:3.13.0`) |
| Web Tier | Jakarta Servlet API + JSP + JSTL | `jakarta.servlet-api:6.0.0`, `jakarta.servlet.jsp.jstl:3.0.1` |
| Persistence | MySQL + JDBC | `mysql-connector-j:9.0.0`, custom `DBConnection` via `db.properties` |
| Security | Custom Servlet Filter + Crypto | `PBKDF2WithHmacSHA256`, `AuthFilter`, `CsrfUtil`, JSTL XML escaping |
| Testing | JUnit Jupiter (JUnit 5) | `junit-jupiter:5.10.2`, `maven-surefire-plugin:3.6.0` |
| Packaging & Container | Maven WAR + Cargo Tomcat 10x | `maven-war-plugin:3.4.0`, `cargo-maven3-plugin:1.10.13` (`tomcat10x` on port `8080`) |

### 2.2 Application Layers (`src/main/java/com/travel/`)

1. **Web Security & Session Filter (`com.travel.filter.AuthFilter`)**
   - Mapped to `@WebFilter("/*")`.
   - Enforces authentication, active-account status, and RBAC prefixes (`/admin/*` -> `Role.ADMIN`, `/agent/*` -> `Role.AGENT`, `/traveler/*` -> `Role.TRAVELER`).
   - Validates synchronizer CSRF tokens on all `POST` requests (`csrfToken` parameter or `X-CSRF-Token` header) via `CsrfUtil`.
   - Blocks direct `.jsp` URL access under dashboard paths and applies security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Cache-Control`).
   - Hardened session configuration in `src/main/webapp/WEB-INF/web.xml` (`http-only` cookies, `COOKIE` tracking mode, 30-minute timeout).

2. **Presentation Layer (`src/main/webapp/` & `com.travel.servlet.*` — 19 Servlets)**
   - **Auth Servlets:** `LoginServlet` (`/login`), `RegisterServlet` (`/register`), `LogoutServlet` (`/logout`).
   - **Traveler Servlets:** `TravelerDashboardServlet` (`/traveler/dashboard`), `TravelerSearchServlet` (`/traveler/search`), `BookingServlet` (`/traveler/book`), `CancelBookingServlet` (`/traveler/cancel`), `ItineraryServlet` (`/traveler/itineraries`).
   - **Shared Messaging Servlet:** `MessageServlet` (`/traveler/messages`, `/agent/messages`) — renders conversations and serves JSON polling payloads.
   - **Agent Servlets:** `AgentDashboardServlet` (`/agent/dashboard`), `AgentHotelListingServlet` (`/agent/add-hotel`), `AgentFlightListingServlet` (`/agent/add-flight`), `AgentCarListingServlet` (`/agent/add-car`), `AgentListingManageServlet` (`/agent/listings/manage`), `AgentPackageServlet` (`/agent/packages`), `AgentBookingManageServlet` (`/agent/bookings/manage`).
   - **Admin Servlets:** `AdminDashboardServlet` (`/admin/dashboard`), `AdminApprovalServlet` (`/admin/approve`), `AdminManageServlet` (`/admin/manage`).
   - **JSP Views & Frontend Assets:** `index.jsp`, `WEB-INF/jsp/login.jsp`, `WEB-INF/jsp/register.jsp`, `WEB-INF/jsp/fragments/chat-panel.jsp`, `traveler/dashboard.jsp`, `agent/dashboard.jsp`, `admin/dashboard.jsp`, `css/style.css`, `css/login.css`, `js/chat.js`.

3. **Service Layer (`com.travel.service.*` — 7 Services)**
   - `AuthService`, `ListingService`, `BookingService`, `ItineraryService`, `MessageService`, `TravelPackageService`, `AdminService`.
   - Encapsulates validation, ownership checks, role authorization, price calculations, setting enforcement (`max_bookings_per_traveler`), and business exceptions.

4. **Data Access Layer (`com.travel.dao.*` — 1 Interface + 7 DAOs)**
   - `Repository<T>` generic interface implemented by `UserDao`, `ListingDao`, and `BookingDao`.
   - Domain DAOs: `ItineraryDao`, `MessageDao`, `TravelPackageDao`, `SettingsDao`.
   - Uses parameterized `PreparedStatement` queries exclusively and explicit JDBC transactions (`setAutoCommit(false)`, `SELECT ... FOR UPDATE`, `commit()`, `rollback()`).

5. **Domain Model & Exception Hierarchy (`com.travel.model.*`, `com.travel.exception.*`)**
   - 18 model/DTO/enum types and 5 custom exception classes.

---

## 3. Implemented Features by Role

### 3.1 Authentication & Registration (`AuthService`, `LoginServlet`, `RegisterServlet`, `LogoutServlet`)
- Secure registration with role selection restrictions, duplicate-email guard, and `PBKDF2WithHmacSHA256` salted hashing (`PasswordUtil`).
- Deactivated users (`active = false`) are blocked at login and actively invalidated in `AuthFilter`.
- CSRF protection across all POST forms and AJAX requests.

### 3.2 Traveler Module (`traveler/dashboard.jsp`)
- **Multi-Type Search & Discovery (`TravelerSearchServlet`, `ListingService`):** Search approved listings across **Hotels** (by city), **Flights** (by origin, destination, and departure date), and **Rental Cars** (by pickup city, car type, pickup date, and return date).
- **Booking & Cancellation (`BookingService`, `BookingServlet`, `CancelBookingServlet`):**
  - Books hotels, flights, and rental cars inside a single JDBC transaction with `SELECT ... FOR UPDATE` row locking on `listings`.
  - Validates dates (hotel check-out after check-in; flight departure not in past; rental car return date >= pickup date with automatic per-day total price calculation and overlapping reservation prevention).
  - Enforces the persistent `max_bookings_per_traveler` cap read from `settings`.
  - Cancels bookings transactionally (prevents duplicate cancellations, transitions status to `CANCELLED`, restores `available_count`).
  - Spawns daemon worker confirmation logging asynchronously via `ExecutorService`.
- **Custom Itinerary Planner (`ItineraryService`, `ItineraryServlet`):**
  - Create, edit, and delete trip itineraries (`name`, `destination`, `start_date`, `end_date`, `estimated_budget`).
  - Add/remove day-wise timeline activities (`day_number`, `activity_time`, `location`, `description`, `estimated_expense`).
  - Associate/remove existing traveler bookings without double-counting costs.
- **In-App Messaging (`MessageService`, `MessageServlet`, `chat.js`):**
  - Start or continue threads with travel agents, mark messages read, view unread counts, and auto-refresh via AJAX polling.

### 3.3 Travel Agent Module (`agent/dashboard.jsp`)
- **Dashboard Metrics & Charts (`AgentDashboardServlet`, `AgentStats`):** Total bookings, confirmed bookings, cancelled bookings, confirmed revenue, active listings, and active packages.
- **Listing Management (`AgentHotelListingServlet`, `AgentFlightListingServlet`, `AgentCarListingServlet`, `AgentListingManageServlet`):**
  - Submit new Hotel, Flight (`airline_name`, `flight_number`, `origin`, `destination`, `departure_time`, `arrival_time`), and Car (`pickup_city`, `car_type`) listings in `PENDING` state for admin approval.
  - Edit price and availability (`available_count`) on agent-owned listings and delete owned listings.
- **Travel Packages (`AgentPackageServlet`, `TravelPackageService`):** Create, edit, activate/deactivate, and delete agent-owned packages linked to agent-owned listings via `travel_package_items`.
- **Agent Booking Tracking (`AgentBookingManageServlet`, `AgentBookingView`):** Search/filter bookings linked to the agent's own listings and confirm (`PENDING` -> `CONFIRMED`) or cancel (`CANCELLED`, restoring `available_count`) owned service bookings.
- **Messaging (`MessageServlet`):** Reply to traveler enquiries inside the shared AJAX chat UI.

### 3.4 Admin Module (`admin/dashboard.jsp`)
- **Platform Analytics & Activity Feed (`AdminDashboardServlet`, `AdminService`, `AdminStats`, `AdminActivityItem`):** Total users, travelers, agents, listings, bookings, cancellations, revenue, and recent platform activity timeline.
- **User Governance (`AdminManageServlet`, `AdminService`, `UserDao`):**
  - Filter users by search query, role, and active status.
  - **Create** new users (`ADMIN`, `AGENT`, `TRAVELER`) with validation and hashed password storage.
  - **Edit** user name, email, role promotion/demotion, active status, and optional password reset.
  - **Activate/Deactivate** accounts and **Delete** users, with guards preventing an admin from deactivating, demoting, or deleting their own active session or the last remaining active admin.
- **Listing Approval & Moderation (`AdminApprovalServlet`, `AdminManageServlet`):** Approve or reject `PENDING` agent listings across hotels, flights, and cars, and inspect/delete listings across the platform.
- **Booking & Package Oversight (`AdminManageServlet`):** Filter bookings platform-wide by status/listing type, confirm/cancel bookings with availability restoration, and activate/deactivate/delete travel packages.
- **Persistent System Settings (`SettingsDao`, `AdminService`, `AdminManageServlet`):** View, create/update, and delete persisted settings in MySQL `settings` (`site_name`, `max_bookings_per_traveler` with validation `1..1000` and protection against deleting core keys).

---

## 4. Database Schema (`travel_db` — 13 Tables)

Defined in `src/main/resources/db/schema.sql`:

| Table | Purpose | Primary Key | Foreign Keys / Constraints |
| :--- | :--- | :--- | :--- |
| `users` | Platform accounts (`ADMIN`, `AGENT`, `TRAVELER`) | `id` | `email` UNIQUE; `role` ENUM; `active` BOOLEAN |
| `settings` | Persistent system configuration key-value pairs | `id` | `setting_key` UNIQUE (`site_name`, `max_bookings_per_traveler`) |
| `listings` | Shared base attributes for bookable inventory | `id` | `agent_id` -> `users(id)` ON DELETE CASCADE; `type` ENUM; `status` ENUM |
| `flight_details` | Flight-specific timing and route fields | `listing_id` | `listing_id` -> `listings(id)` ON DELETE CASCADE |
| `hotel_details` | Hotel-specific location (`city`) | `listing_id` | `listing_id` -> `listings(id)` ON DELETE CASCADE |
| `car_details` | Rental car pickup city & vehicle type | `listing_id` | `listing_id` -> `listings(id)` ON DELETE CASCADE |
| `bookings` | Traveler reservations & total calculated price | `id` | `traveler_id` -> `users(id)`, `listing_id` -> `listings(id)` ON DELETE CASCADE |
| `itineraries` | Custom trip plans per traveler | `id` | `traveler_id` -> `users(id)` ON DELETE CASCADE |
| `itinerary_items` | Many-to-many link between itineraries and bookings | `(itinerary_id, booking_id)` | `itinerary_id` -> `itineraries(id)`, `booking_id` -> `bookings(id)` |
| `itinerary_activities` | Day-wise planned activities & expenses | `id` | `itinerary_id` -> `itineraries(id)` ON DELETE CASCADE |
| `messages` | Private traveler-agent chat history & read state | `id` | `sender_id` -> `users(id)`, `receiver_id` -> `users(id)` ON DELETE CASCADE |
| `travel_packages` | Agent-created multi-day packages | `id` | `agent_id` -> `users(id)` ON DELETE CASCADE |
| `travel_package_items` | Many-to-many link between packages and listings | `(package_id, listing_id)` | `package_id` -> `travel_packages(id)`, `listing_id` -> `listings(id)` |

---

## 5. Java OOP & Engineering Concepts Used

| Concept | Actual Codebase Implementation |
| :--- | :--- |
| **Abstraction** | `User` (`abstract class`), `Listing` (`abstract class`), `Bookable` (`interface`), `Repository<T>` (`interface`) |
| **Inheritance** | `Admin`, `TravelAgent`, `Traveler` extend `User`; `HotelListing`, `FlightListing`, `CarListing` extend `Listing`; `InvalidBookingException`, `NoAvailabilityException`, `UnauthorizedActionException` extend `TravelException`; all 19 servlets extend `HttpServlet` |
| **Polymorphism** | `Bookable` methods `checkAvailability()` and `book(int)` overridden per subtype (`HotelListing`, `FlightListing`, `CarListing`); `ListingDao` hydrates concrete subtypes from unified SQL joins; `AuthService` and `UserDao` instantiate `Admin`/`TravelAgent`/`Traveler` dynamically from `Role` |
| **Encapsulation** | Private fields with typed getters/setters across all 18 model/DTO classes; password verification encapsulated in `PasswordUtil` |
| **Generics** | `Repository<T>` (`UserDao implements Repository<User>`, `ListingDao implements Repository<Listing>`, `BookingDao implements Repository<Booking>`); generic enum helper `<E extends Enum<E>> E parseEnum(...)` in `AdminDashboardServlet` & `AgentDashboardServlet` |
| **Collections & Streams** | `List`, `Map`, `Collections.singletonList(...)`, and Java Streams (`ListingService` grouping via `Collectors.groupingBy(this::getType)`) |
| **Custom Exception Handling** | Checked domain hierarchy (`TravelException` -> `InvalidBookingException`, `NoAvailabilityException`, `UnauthorizedActionException`) + unchecked `DataAccessException` wrapping `SQLException` |
| **Multithreading** | `BookingService` defines a daemon `ExecutorService` (`CONFIRMATION_EXECUTOR = Executors.newCachedThreadPool(...)`, worker thread `"booking-confirmation-worker"`) for asynchronous booking confirmation tasks |
| **JDBC Transactions & Locking** | `BookingService` and `AdminService` manage explicit transaction boundaries (`conn.setAutoCommit(false)`, `FOR UPDATE` row locking in `ListingDao`/`BookingDao`, `commit()`, `rollback()` on failure) |

---

## 6. Architecture & Modeling Diagrams

### 6.1 Use Case Diagram

```mermaid
flowchart LR
    Traveler(["Traveler"])
    Agent(["Travel Agent"])
    Admin(["Admin"])

    subgraph Platform["Online Travel Booking Platform"]
        UC_Auth["Register, Login and Logout"]
        UC_Search["Search Approved Hotels, Flights and Cars"]
        UC_Book["Book Listing and Auto-Calculate Price"]
        UC_Cancel["Cancel Booking and Restore Availability"]
        UC_Itin["Create/Edit Itineraries, Day Activities and Linked Bookings"]
        UC_Msg["Send/Receive AJAX Messages with Read Status"]
        UC_AddList["Submit Hotel, Flight and Car Listings"]
        UC_ManageList["Edit Price/Availability and Delete Own Listings"]
        UC_Pkg["Create, Update, Toggle and Delete Travel Packages"]
        UC_AgentBook["Track and Confirm/Cancel Agent Service Bookings"]
        UC_Approve["Approve or Reject Pending Agent Listings"]
        UC_Users["Create, Edit, Role-Manage, Activate/Deactivate and Delete Users"]
        UC_AdminOps["Monitor Stats, Bookings, Packages and Activity"]
        UC_Settings["Manage Persistent System Settings"]
    end

    Traveler --> UC_Auth
    Traveler --> UC_Search
    Traveler --> UC_Book
    Traveler --> UC_Cancel
    Traveler --> UC_Itin
    Traveler --> UC_Msg

    Agent --> UC_Auth
    Agent --> UC_AddList
    Agent --> UC_ManageList
    Agent --> UC_Pkg
    Agent --> UC_AgentBook
    Agent --> UC_Msg

    Admin --> UC_Auth
    Admin --> UC_Approve
    Admin --> UC_Users
    Admin --> UC_AdminOps
    Admin --> UC_Settings
```

### 6.2 Entity-Relationship (ER) Diagram (`travel_db`)

```mermaid
erDiagram
    users {
        INT id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR password_hash
        ENUM role
        BOOLEAN active
    }
    settings {
        INT id PK
        VARCHAR setting_key UK
        VARCHAR setting_value
    }
    listings {
        INT id PK
        INT agent_id FK
        ENUM type
        VARCHAR title
        DECIMAL price
        INT available_count
        ENUM status
    }
    hotel_details {
        INT listing_id PK,FK
        VARCHAR city
    }
    flight_details {
        INT listing_id PK,FK
        VARCHAR airline_name
        VARCHAR flight_number
        VARCHAR origin
        VARCHAR destination
        DATETIME departure_time
        DATETIME arrival_time
    }
    car_details {
        INT listing_id PK,FK
        VARCHAR pickup_city
        VARCHAR car_type
    }
    bookings {
        INT id PK
        INT traveler_id FK
        INT listing_id FK
        ENUM status
        DATE start_date
        DATE end_date
        DECIMAL total_price
        DATETIME booked_at
    }
    itineraries {
        INT id PK
        INT traveler_id FK
        VARCHAR name
        VARCHAR destination
        DATE start_date
        DATE end_date
        DECIMAL estimated_budget
        DATETIME created_at
    }
    itinerary_items {
        INT itinerary_id PK,FK
        INT booking_id PK,FK
    }
    itinerary_activities {
        INT id PK
        INT itinerary_id FK
        INT day_number
        TIME activity_time
        VARCHAR location
        VARCHAR description
        DECIMAL estimated_expense
    }
    messages {
        INT id PK
        INT sender_id FK
        INT receiver_id FK
        TEXT content
        BOOLEAN is_read
        DATETIME sent_at
    }
    travel_packages {
        INT id PK
        INT agent_id FK
        VARCHAR name
        VARCHAR destination
        VARCHAR description
        INT duration_days
        DECIMAL price
        BOOLEAN active
        DATETIME created_at
    }
    travel_package_items {
        INT package_id PK,FK
        INT listing_id PK,FK
    }

    users ||--o{ listings : "owns (agent_id)"
    users ||--o{ bookings : "places (traveler_id)"
    users ||--o{ itineraries : "creates (traveler_id)"
    users ||--o{ messages : "sends (sender_id)"
    users ||--o{ messages : "receives (receiver_id)"
    users ||--o{ travel_packages : "creates (agent_id)"

    listings ||--o| hotel_details : "extends"
    listings ||--o| flight_details : "extends"
    listings ||--o| car_details : "extends"
    listings ||--o{ bookings : "reserved by"
    listings ||--o{ travel_package_items : "included in"

    travel_packages ||--o{ travel_package_items : "contains"
    itineraries ||--o{ itinerary_items : "links"
    bookings ||--o{ itinerary_items : "attached to"
    itineraries ||--o{ itinerary_activities : "schedules"
```

### 6.3 UML Class Diagram (Domain, Repository, Exception & Service Core)

```mermaid
classDiagram
    class User {
        <<abstract>>
        -int id
        -String name
        -String email
        -String passwordHash
        -Role role
        -boolean active
        +getRole() Role
        +isActive() boolean
    }
    class Admin
    class TravelAgent
    class Traveler
    User <|-- Admin
    User <|-- TravelAgent
    User <|-- Traveler

    class Bookable {
        <<interface>>
        +checkAvailability() boolean
        +book(int travelerId) boolean
    }
    class Listing {
        <<abstract>>
        #int id
        #int agentId
        #String title
        #double price
        #int availableCount
        #ListingStatus status
        +getTypeLabel() String
    }
    class HotelListing {
        -String city
        +checkAvailability() boolean
        +book(int travelerId) boolean
    }
    class FlightListing {
        -String airlineName
        -String flightNumber
        -String origin
        -String destination
        -LocalDateTime departureTime
        -LocalDateTime arrivalTime
        +checkAvailability() boolean
        +book(int travelerId) boolean
    }
    class CarListing {
        -String pickupCity
        -String carType
        +calculateRentalDays(LocalDate, LocalDate) long
        +calculateTotalPrice(LocalDate, LocalDate) double
        +checkAvailability() boolean
        +book(int travelerId) boolean
    }
    Bookable <|.. Listing
    Listing <|-- HotelListing
    Listing <|-- FlightListing
    Listing <|-- CarListing

    class Booking {
        -int id
        -int travelerId
        -int listingId
        -BookingStatus status
        -LocalDate startDate
        -LocalDate endDate
        -double totalPrice
        -LocalDateTime bookedAt
    }
    class Itinerary {
        -int id
        -int travelerId
        -String name
        -String destination
        -LocalDate startDate
        -LocalDate endDate
        -double estimatedBudget
        -List~ItineraryActivity~ activities
        -List~Booking~ linkedBookings
    }
    class ItineraryActivity {
        -int id
        -int itineraryId
        -int dayNumber
        -LocalTime activityTime
        -String location
        -double estimatedExpense
    }
    class TravelPackage {
        -int id
        -int agentId
        -String name
        -String destination
        -int durationDays
        -double price
        -boolean active
    }
    class Message {
        -int id
        -int senderId
        -int receiverId
        -String content
        -boolean read
        -LocalDateTime sentAt
    }
    class SystemSetting {
        -int id
        -String settingKey
        -String settingValue
    }

    Itinerary o-- ItineraryActivity : contains
    Itinerary o-- Booking : links
    TravelAgent --> Listing : owns
    TravelAgent --> TravelPackage : creates
    Traveler --> Booking : places
    Traveler --> Itinerary : owns
    Booking --> Listing : reserves

    class Repository~T~ {
        <<interface>>
        +save(T obj) void
        +findById(int id) T
        +findAll() List~T~
        +update(T obj) void
        +delete(int id) void
    }
    class UserDao
    class ListingDao
    class BookingDao
    class SettingsDao
    Repository~T~ <|.. UserDao : "T = User"
    Repository~T~ <|.. ListingDao : "T = Listing"
    Repository~T~ <|.. BookingDao : "T = Booking"

    class BookingService
    class AdminService
    BookingService --> BookingDao
    BookingService --> ListingDao
    BookingService --> SettingsDao
    AdminService --> UserDao
    AdminService --> ListingDao
    AdminService --> BookingDao
    AdminService --> TravelPackageDao
    AdminService --> SettingsDao

    class TravelException
    class InvalidBookingException
    class NoAvailabilityException
    class UnauthorizedActionException
    class DataAccessException
    TravelException <|-- InvalidBookingException
    TravelException <|-- NoAvailabilityException
    TravelException <|-- UnauthorizedActionException
```

---

## 7. Build & JUnit 5 Test Results

Executed `mvn package` against live MySQL (`travel_db`) after all code and test updates:

| Test Suite | Tests Run | Failures | Errors | Skipped | Time Elapsed |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `com.travel.dao.ListingDaoTest` | 4 | 0 | 0 | 0 | 1.591 s |
| `com.travel.model.CarListingTest` | 2 | 0 | 0 | 0 | 0.012 s |
| `com.travel.model.ItineraryTest` | 1 | 0 | 0 | 0 | 0.010 s |
| `com.travel.service.AdminServiceTest` | 4 | 0 | 0 | 0 | 2.574 s |
| `com.travel.service.AuthServiceTest` | 3 | 0 | 0 | 0 | 0.304 s |
| `com.travel.service.BookingServiceTest` | 10 | 0 | 0 | 0 | 2.322 s |
| `com.travel.service.ItineraryServiceTest` | 2 | 0 | 0 | 0 | 1.242 s |
| `com.travel.service.ListingServiceTest` | 1 | 0 | 0 | 0 | 0.334 s |
| `com.travel.service.MessageServiceTest` | 2 | 0 | 0 | 0 | 0.704 s |
| `com.travel.service.TravelPackageServiceTest` | 1 | 0 | 0 | 0 | 0.862 s |
| `com.travel.util.CsrfUtilTest` | 2 | 0 | 0 | 0 | 0.047 s |
| `com.travel.util.PasswordUtilTest` | 3 | 0 | 0 | 0 | 0.129 s |
| **Total** | **35** | **0** | **0** | **0** | **35.524 s (`BUILD SUCCESS`)** |

- Generated artifact: `target/travel-booking-platform.war`

---

## 8. Remaining Limitations & Operational Notes

1. **No Payment Gateway Integration:** Confirmed/pending bookings record calculated totals (`total_price`) in MySQL, but online payment processing (cards/UPI/webhooks) is out of scope for Review 2.
2. **Email Confirmation Simulation:** `BookingService` dispatches an asynchronous daemon worker that logs `"Async Task: Sending confirmation email for Booking ID ..."` to stdout rather than connecting to an external SMTP server.
3. **Travel Package Checkout:** Agents create/manage `travel_packages` and Admins govern package active status, while travelers book individual listings (Hotels, Flights, Cars) directly rather than purchasing multi-listing packages in one transaction.
4. **Inventory Model:** Rental cars check overlapping booking intervals in `BookingDao` alongside `available_count`, whereas Hotels and Flights track inventory via transactional `available_count` decrements/increments under `FOR UPDATE` locks rather than per-night room calendars.
5. **Seed Script Hash Placeholders:** `src/main/resources/db/seed.sql` intentionally contains `REPLACE_WITH_GENERATED_HASH` placeholders so production/demo credentials are not committed in source control (`GenerateHashMain` generates valid hashes).
6. **Hot Deployment While Cargo Runs:** When an existing `mvn cargo:run` server process is running on port `8080`, `mvn clean` cannot delete locked JARs under `target/cargo`; run `mvn package` for WAR builds and restart the Cargo/Tomcat process to load newly compiled classes into the live server.
