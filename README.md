# Library Management System

A menu-driven **Java** console application backed by **MySQL** (via **JDBC**) to manage books,
members, issuing/returning and late fines.

## Features
- **Admin:** add, view, search, update and delete books; add members
- **Member:** search books, issue a book, return a book, view own issued books
- 14-day loan period with **automatic fine calculation** (Rs. 2 per late day)
- Issue/return run as database **transactions** (rollback on error)
- Input validation and custom `LibraryException` handling

## OOP concepts used
| Concept | Where |
|---|---|
| Inheritance & abstraction | `Person` (abstract) -> `Member`, `Admin` |
| Polymorphism | `getRole()` overridden in each subclass |
| Interface | `LibraryOperations` implemented by `LibraryDAO` |
| Encapsulation | private fields + getters in `Book`, `Person` |
| Exception handling | custom `LibraryException`, try-with-resources |

## Tech
Java 17+ · MySQL 8 · JDBC (MySQL Connector/J)

## Setup
1. Install JDK 17+ and MySQL. Download **MySQL Connector/J** (`mysql-connector-j-x.x.x.jar`) from the MySQL website.
2. Run `schema.sql` in MySQL to create the database, tables and sample data.
3. Copy `db.properties.example` to `db.properties` and enter your MySQL password.
4. Compile and run from the project folder:
   ```bash
   # Windows: use ; instead of : in the classpath
   javac -cp mysql-connector-j-x.x.x.jar -d out src/*.java
   java -cp "out:mysql-connector-j-x.x.x.jar" Main
   ```

Sample member IDs after running `schema.sql`: 1 and 2.

## Database design
`books` (id, title, author, total_copies, available_copies) ·
`members` (id, name) ·
`issues` (id, book_id, member_id, issue_date, due_date, return_date, fine)

## Possible improvements
Passwords/login, a GUI (Swing/JavaFX), reports of overdue books.
