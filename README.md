# FixFlow Campus Repair Clinic - Project 2

FixFlow is a Java 17 Swing application for accepting, triaging, assigning,
repairing, collecting and reporting on portable-item repairs at a campus
repair clinic. Project 2 extends the Project 1 console application with a
GUI, an embedded Apache Derby database, a transactional repository, DAO
classes, an event-driven dashboard and JUnit 4 tests.

## Build and run

The application requires JDK 17 or later. Maven downloads the embedded Derby
dependency and creates the database automatically.

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd exec:java
```

On macOS or Linux:

```bash
./mvnw clean test
./mvnw exec:java
```

The database is stored in `data/fixflow`. No separate database server,
schema script, JAR setup or manual connection configuration is required.

## First-use walkthrough

1. Add one or more visitors from the Visitors screen.
2. Add repairers and select their skills.
3. Create an open repair session with a future date and capacity.
4. Register a repair job from the Jobs screen.
5. Select a queued job, assign a matching repairer, and advance its status.
6. Return to the Dashboard to see live totals and the impact report.

## Architecture

- `ui`: Swing views, navigation, dialogs and dashboard observers.
- `service`: business rules, matching, queueing and status transitions.
- `repository`: transactional persistence facade.
- `dao`: focused JDBC data-access interfaces and Derby implementations.
- `database`: embedded Derby lifecycle and schema creation.
- `domain`: encapsulated domain model and polymorphism.

The application uses the Singleton pattern for the database lifecycle, the
DAO pattern for persistence, a Factory for creating DAO objects, and an
Observer event bus for refreshing dependent screens.
