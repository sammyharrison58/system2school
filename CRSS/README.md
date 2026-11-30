# SPAS Course Registration and Scheduling System (CRSS)

**CCS 3201 Software Engineering Principles**  
Version 0.2 – Lab 1 Requirements + Lab 2 Models

## Group Members
| Name | Registration |
|------|--------------|
| Sammy Harrison Libendi | CT204/124346/25 |
| Joseph Omondi Ougo | CT204/125695/25 |
| Jackson Gitahi | CT204/124271/25 |
| Derick Abade Okeyo | CT204/124348/25 |
| Linus Ayieko Omwoyo | CT204/124352/25 |

## Overview
A desktop Java implementation of the departmental Course Registration and Scheduling System described in the SRS.  
It covers core use cases for **Student**, **Lecturer**, **Chairman of Department (CoD)** and **Timetabler**.

See [SYSTEM_GUIDE.md](SYSTEM_GUIDE.md) for the project file map, account workflows, launch
instructions, MySQL/SQLTools setup, and troubleshooting.

### Implemented Features
- Login with role-based access
- CoD: create student, lecturer, and Timetabler accounts with generated IDs and one-time temporary passwords; appoint the Timetabler who manages schedules
- Student, lecturer, and Timetabler: change passwords; the CoD account list shows password status without revealing passwords
- Student: view courses, register (with capacity / prerequisite / clash / credit-limit checks), view timetable, drop courses
- Lecturer: view assigned courses, view student lists, view teaching timetable, confirm assignments, and view the department timetable
- CoD: add/edit courses, assign lecturers, manage enrolments, set credit limits, and view the department timetable
- Appointed Timetabler: create/edit the shared timetable and generate clash-free schedules for unscheduled courses
- All roles: view the shared department timetable; connected sessions refresh published schedules from MySQL

### Domain Rules Enforced
- No student double-booking (DR-01)
- No lecturer double-booking (DR-02)
- Room capacity respected during generation
- Prerequisites must be satisfied (DR-04)
- Credit load within CoD-defined min/max (DR-05)

## Requirements
- **Java 17** or later
- A desktop environment capable of displaying Swing windows
- **Optional:** MySQL Server with an existing database named `crss` for persistent storage
- Maven 3.6+ (for building the executable JAR)
- MySQL Connector/J for MySQL-backed storage (resolved by Maven from `pom.xml`)

## MySQL Setup

When MySQL credentials are configured and the server is reachable, the application
connects directly to MySQL; SQLTools is a database client and does not provide a JDBC
connection to the Java application. The workspace
SQLTools profile is configured for `localhost:3306`, database `crss`, and username `root`. Update its username
if your MySQL account uses a different one. The database must already exist, and that
account needs permission to create and modify tables.

For MySQL-backed storage outside the VS Code launch configuration, set these environment
variables outside the source code and restart the terminal after setting them:

| Variable | Required for MySQL mode | Default |
|----------|----------|---------|
| `CRSS_DB_USER` | Yes | None |
| `CRSS_DB_PASSWORD` | Yes | None |
| `CRSS_DB_URL` | No | `jdbc:mysql://localhost:3306/crss?serverTimezone=UTC` |

The VS Code launch configuration uses `root` and requests the database password through a
masked prompt each run; the password is not saved. Change `CRSS_DB_USER` in `launch.json`
if you use a different MySQL account.

On first startup, CRSS creates its tables and inserts the demonstration accounts and
courses only when the application tables are empty. Subsequent startups load the saved
database content. Account passwords are stored as salted PBKDF2 hashes.

If MySQL is unavailable or the credentials are not configured, CRSS starts in temporary
in-memory mode with the demo data. If the connection drops while CRSS is running, it
continues in memory for the rest of that session. The GUI displays the current storage
mode. Restart CRSS after restoring MySQL to reconnect.

## How to Run

### Option A – IntelliJ IDEA
1. File → Open → select the `CRSS` folder
2. Wait for Maven to import and resolve MySQL Connector/J (or right-click `pom.xml` → Maven → Reload)
3. Open `src/main/java/com/spas/crss/Main.java`
4. Click the green Run button next to `main`

### Option B – VS Code
1. Open the project workspace in VS Code
2. Install the **Extension Pack for Java** (Microsoft) if not already installed
3. Open the Run and Debug panel, select **Run CRSS (offline)**, then press `F5`

The offline launch compiles with the local JDK and uses the generated classes directly,
so Maven and the JDBC driver are not needed to start the GUI. To use MySQL, set
`CRSS_JDBC_JAR` to an existing Connector/J jar path, then select **Run CRSS (MySQL)**;
that launch prompts for the database password.

### Option C – Command Line (Maven, PowerShell)
```powershell
Set-Location .\CRSS
mvn package
java -jar .\target\crss-1.0-SNAPSHOT.jar
```

### Option D – Plain javac (no Maven, PowerShell)
To use MySQL-backed storage, set `CRSS_JDBC_JAR` to the path of a downloaded MySQL
Connector/J jar, and set `CRSS_DB_USER` and `CRSS_DB_PASSWORD` as described above. For
offline mode, neither the jar nor the database environment variables are required.

```powershell
Set-Location .\CRSS
New-Item -ItemType Directory -Force .\out | Out-Null
$sources = Get-ChildItem -Recurse .\src\main\java -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -d .\out $sources
$classpath = ".\out"
if ($env:CRSS_JDBC_JAR) { $classpath += ";$env:CRSS_JDBC_JAR" }
java -cp $classpath com.spas.crss.Main
```

## Demo Accounts
| Role | ID | Password |
|------|----|----------|
| Student | STU001 | stu123 |
| Student | STU002 | stu123 |
| Lecturer | LEC001 | lec123 |
| Lecturer | LEC002 | lec123 |
| CoD | COD001 | cod123 |
| Timetabler | TIM001 | tim123 |

These are available in local sessions and when the app initializes an empty database.
When an existing MySQL database without a Timetabler account is loaded, CRSS adds the
default Timetabler account. If no appointment exists, the first registered Timetabler is
appointed automatically. The CoD can change the appointee from **Accounts**.

## Sample Workflow
1. Login as **COD001** → Assign lecturers → Register a Timetabler if needed → Appoint the Timetabler
2. Login as the appointed Timetabler → Generate and manage the shared timetable
3. Login as **STU001** → View courses → Register for several units → View timetable
4. Login as **LEC001** → View assigned courses and student lists

## Project Structure
```
CRSS/
├── pom.xml
├── README.md
└── src/main/java/com/spas/crss/
    ├── Main.java
    ├── model/
    │   ├── Student.java
    │   ├── Course.java
    │   ├── Lecturer.java
    │   ├── CoD.java
    │   ├── Timetabler.java
    │   ├── Registration.java
    │   └── Schedule.java
    ├── service/
    │   ├── DatabaseManager.java
    │   └── ScheduleGenerator.java
    └── ui/
        ├── DesktopUI.java
        └── ConsoleUI.java
```

## Notes
- In MySQL mode, account, course, registration and schedule changes are saved in the database.
- The schedule generator uses a simple greedy algorithm that respects room and lecturer availability.
- This is a teaching prototype that realises the class diagram, use cases and sequence diagrams from Lab 2.
