# Database Design

## Overview

The Online Travel Booking Platform uses MySQL
as its relational database management system.

Java Database Connectivity (JDBC) is used to
connect the Java application with MySQL.

## Main Database Tables

| Table | Purpose |
|---|---|
| users | Stores user accounts and roles |
| listings | Stores travel service listings |
| hotel_details | Stores hotel information |
| flight_details | Stores flight information |
| car_details | Stores rental car information |
| bookings | Stores reservation records |
| itineraries | Stores personalized travel plans |
| itinerary_items | Stores itinerary activities |
| messages | Stores communication records |
| settings | Stores system configuration |

## Database Operations

The application uses JDBC to perform CRUD operations:

- Create new records.
- Read existing information.
- Update booking and listing details.
- Delete records where permitted.

## Database Security

- Prepared statements help prevent SQL injection.
- Passwords are stored using password hashing.
- Database exceptions are handled by the application.
- Role-based access controls restrict operations.

## Application Architecture

JSP User Interface
       |
Java Servlets
       |
Service Layer
       |
DAO Layer
       |
JDBC
       |
MySQL Database

## Conclusion

The relational database provides structured
storage for users, travel listings, reservations
and other application information.
