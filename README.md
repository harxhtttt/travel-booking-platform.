# Online Travel Booking Platform

A full-stack Java web application built with Jakarta Servlets, JSP/JSTL, JDBC, and MySQL. It provides a multi-role travel reservation and management portal for **Travelers**, **Travel Agents**, and **Administrators**, supporting hotel, flight, and rental car bookings, custom trip itineraries, curated travel packages, and AJAX-based in-app messaging.

Submitted for **Java Programming (Review 2)** — School of Computer Science and Engineering, Galgotias University (Batch 2029).

## Team ThiccStack

| Member Name | Admission Number |
|---|---|
| Harshit Jha | 25SCSE1011116 |
| Anand Kumar | 25SCSE1010142 |
| Aryan Yadav | 25SCSE1010769 |
| Shibu Kumar Yadav | 25SCSE1011027 |

---

## Objectives

- Build a clean MVC web application in Java 17 using Jakarta Servlet API 6.0 and JDBC without heavyweight external frameworks.
- Ensure transactional consistency during bookings and cancellations using single-connection JDBC transactions (`FOR UPDATE` row locks and explicit rollbacks).
- Protect user data and workflows with salted PBKDF2 password hashing, per-session CSRF tokens, XSS output escaping, parameterized SQL queries, and strict role-based access control.
- Demonstrate end-to-end multi-role operations across Traveler, Travel Agent, and Administrator portals backed by a normalized MySQL schema.

---

## Technology Stack

- **Language & Runtime:** Java SE 17
- **Web Tier:** Jakarta Servlet API 6.0, JSP 3.0, Jakarta JSTL 3.0.1
- **Database:** MySQL + JDBC (`mysql-connector-j` 9.0.0)
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (AJAX Fetch polling & HTML5 Canvas 2D charts)
- **Security:** `PBKDF2WithHmacSHA256` salted hashing, synchronizer CSRF tokens, `<c:out>` XSS escaping, `HttpOnly` session cookies
- **Build, Server & Testing:** Apache Maven (`maven-war-plugin` 3.4.0), Embedded Apache Tomcat 10.1 (`cargo-maven3-plugin` 1.10.13), JUnit 5 (`junit-jupiter` 5.10.2)

---

## User Roles & Main Functionalities

### 1. Traveler
- Register a new Traveler account or sign in (session ID regenerated on login; deactivated accounts blocked).
- Search approved **Hotels** (by city or title), **Flights** (by origin, destination, and departure date), and **Rental Cars** (by pickup location and car type).
- Preview total INR stay/rental cost from selected dates and create bookings with availability checks and overlap prevention.
- View **My Bookings** and cancel active bookings with transactional restoration of rooms, seats, or cars.
- Create, edit, and delete **Custom Itineraries** with day-wise timed activities, planned expenses, budget tracking, and non-double-counted linked bookings.
- Message Travel Agents in real time using the AJAX-polled chat panel with unread count badges.

### 2. Travel Agent
- View overview KPIs (total, confirmed, and cancelled bookings; confirmed INR revenue) and Canvas 2D breakdown charts.
- Submit new **Hotel**, **Flight**, and **Rental Car** listings (created in `PENDING` status for Admin review).
- Filter, update prices/availability, or delete their own listings.
- Create, edit, filter, and delete **Travel Packages** bundling owned listings.
- Filter service bookings, confirm pending bookings or cancel bookings with stock restoration, and reply to Traveler enquiries via live chat.

### 3. Administrator
- Monitor platform-wide KPIs, revenue charts, pending approval counts, and recent activity feed.
- Create, edit, assign roles to, activate/deactivate, and delete user accounts (with safeguards preventing self-lockout or removing the last active Admin).
- Approve, reject, or delete Travel Agent listings, and oversee platform packages and bookings.
- Configure persistent platform settings in MySQL (such as `max_bookings_per_traveler` and `site_name`).

---

## System Architecture

```text
src/
├── main/
│   ├── java/com/travel/
│   │   ├── dao/          - JDBC DAOs & generic Repository<T> interface
│   │   ├── exception/    - Domain exception hierarchy (TravelException and subclasses)
│   │   ├── filter/       - AuthFilter (RBAC route guard, active-user check, CSRF check, security headers)
│   │   ├── model/        - Domain entities (User, Listing subclasses, Booking, Itinerary, Message, stats/views)
│   │   ├── service/      - Business validation, ownership rules, cost calculations, JDBC transactions
│   │   ├── servlet/      - 19 Jakarta HTTP controllers and JSON messaging endpoints
│   │   └── util/         - DBConnection, PasswordUtil, CsrfUtil, GenerateHashMain
│   ├── resources/
│   │   ├── db/           - schema.sql and seed.sql
│   │   └── db.properties.example
│   └── webapp/
│       ├── admin/        - Admin Control Center JSP
│       ├── agent/        - Travel Agent Dashboard JSP
│       ├── traveler/     - Traveler Dashboard JSP
│       ├── css/          - style.css and login.css
│       ├── images/       - Local travel hero and category images
│       ├── js/           - app.js (shared dashboard UI & Canvas charts) and chat.js (AJAX polling)
│       └── WEB-INF/      - web.xml, login/register JSPs, and chat-panel.jsp fragment
└── test/
    └── java/com/travel/  - JUnit 5 test suites (models, DAOs, services, utilities)

docs/
├── Online_Travel_Booking_Platform_Review_2_Report.pdf  - Final demonstration PDF with live screenshots
├── REVIEW2_REPORT.md                                   - Architecture, database, OOP, and test report
└── design.md                                           - System requirements and Mermaid design diagrams
```

---

## Database Setup

Schema tables inside `travel_db`:
`users`, `settings`, `listings`, `flight_details`, `hotel_details`, `car_details`, `bookings`, `itineraries`, `itinerary_items`, `itinerary_activities`, `messages`, `travel_packages`, `travel_package_items`.

1. Ensure MySQL is installed and running on `localhost:3306`.
2. Create a local configuration file by copying the sanitized example:
   - Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`.
   - Edit `src/main/resources/db.properties` and replace `PUT_PASSWORD_HERE` with your local MySQL password (`db.properties` is excluded by `.gitignore`).
3. To initialize a fresh database schema and sample records, run:
   - `src/main/resources/db/schema.sql`
   - `src/main/resources/db/seed.sql` (replace `REPLACE_WITH_GENERATED_HASH` entries with hashes generated by `GenerateHashMain`, or create new accounts via `/register`).

---

## Installation & Running Locally (Windows)

### Prerequisites
- JDK 17+
- MySQL Server
- Apache Maven 3.9+ (or use the local `apache-maven-3.9.6\bin\mvn.cmd` if Maven is not on your `PATH`)

### Steps
1. **Start MySQL** (if not already running as a Windows service):
   ```powershell
   Start-Service MySQL267
   ```
2. **Compile, run tests, and package the WAR:**
   ```powershell
   mvn clean package
   ```
3. **Run the embedded Apache Tomcat 10.1 server on port 8080:**
   ```powershell
   mvn cargo:run
   ```
4. **Open in a browser:**
   - Default entry (routes to login or active dashboard): `http://localhost:8080/travel-booking-platform/`
   - Login page: `http://localhost:8080/travel-booking-platform/login`
   - Traveler registration: `http://localhost:8080/travel-booking-platform/register`

### Helper Command (Password Hash Generator)
To generate a salted PBKDF2 hash locally for manual SQL inserts:
```powershell
mvn compile
java -cp target\classes com.travel.util.GenerateHashMain "<your-password>"
```

---

## Testing

All automated tests run with JUnit 5 (`maven-surefire-plugin`) against the configured database/test data:
```powershell
mvn test
```

---

## Visual Documentation

Live application screenshots across Login, Registration, Traveler, Travel Agent, and Admin modules—along with the architecture and ER diagrams—are included in [Online_Travel_Booking_Platform_Review_2_Report.pdf](docs/Online_Travel_Booking_Platform_Review_2_Report.pdf).

---

## Known Limitations

- **Simulated Payment & Email Notification:** Total booking costs in INR are calculated and saved in MySQL, and confirmation notifications execute asynchronously on a daemon thread log rather than integrating live payment gateways or an SMTP mail server.
- **Direct Package Checkout:** Travel Agents create and manage bundled `travel_packages` and Administrators monitor them, while Travelers book individual approved Hotels, Flights, and Rental Cars and organize them inside Custom Itineraries.
- **Database Credential Scope:** Local execution requires manually creating `src/main/resources/db.properties` from `src/main/resources/db.properties.example` so credentials are never committed to Git.
