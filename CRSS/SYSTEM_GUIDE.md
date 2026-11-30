# CRSS System Guide

This guide explains the CRSS application structure, account workflows, launch options,
database setup, and common startup errors.

## 1. Workspace and project folders

Open `F:\vscode projects\CRSS` as the VS Code workspace. It contains the `.vscode`
configuration folder and the `CRSS` Java project folder.

| Location                                                     | Purpose                                                                    |
| ------------------------------------------------------------ | -------------------------------------------------------------------------- |
| `../.vscode/launch.json`                                     | VS Code launch configurations for local and MySQL runs                     |
| `../.vscode/tasks.json`                                      | Java compile and desktop run tasks                                         |
| `../.vscode/settings.json`                                   | SQLTools MySQL connection profile and Java project settings                |
| `pom.xml`                                                    | Maven project definition and MySQL Connector/J dependency                  |
| `src/main/java/com/spas/crss/Main.java`                      | Application entry point                                                    |
| `src/main/java/com/spas/crss/ui/DesktopUI.java`              | Swing login, dashboard, and user workflows                                 |
| `src/main/java/com/spas/crss/ui/ConsoleUI.java`              | Console interface; the configured desktop launch uses `DesktopUI`          |
| `src/main/java/com/spas/crss/service/DatabaseManager.java`   | Accounts, courses, registrations, schedules, schema, and MySQL persistence |
| `src/main/java/com/spas/crss/service/ScheduleGenerator.java` | Course timetable generation and conflict reporting                         |
| `src/main/java/com/spas/crss/security/PasswordHasher.java`   | Salted PBKDF2 password hashing and verification                            |
| `src/main/java/com/spas/crss/model/` | Student, lecturer, CoD, Timetabler, course, registration, and schedule classes |
| `target/classes/`                                            | Compiled Java output created by the VS Code compile task                   |

`Main.main()` creates `DesktopUI`, then starts the Swing window on the event dispatch
thread. `DesktopUI` delegates application data and operations to `DatabaseManager`.
The manager uses MySQL when configured and available; otherwise it initializes the local
demo dataset. MySQL table definitions are in `DatabaseManager.initializeSchema()`.

The database schema contains `cods`, `timetablers`, `students`, `lecturers`, `courses`,
`timetabler_appointments`, `course_prerequisites`, `registrations`, and `schedules`.

## 2. Create and manage accounts

The demo coordinator account is `COD001` with password `cod123` when using the local demo
dataset or an initially empty database.
The demo Timetabler account is `TIM001` with password `tim123`.

1. Sign in as the CoD and open **Accounts** to register students, lecturers, or a
   Timetabler. CRSS generates the new account ID and temporary password and displays
   them once.
2. In **Accounts**, select **Appoint Timetabler** and choose the registered Timetabler.
   The Accounts list marks the appointee. Only the appointed Timetabler can create,
   edit, or generate schedules; appointing another transfers this permission.
3. Students, lecturers, and Timetablers can sign in with their credentials and use
   **Change password** to set a new password.

Passwords are stored as salted PBKDF2 hashes. The account list shows whether a password
has been changed; it does not display account passwords.

Students can browse courses, register or drop courses, and view their timetable.
Lecturers can review assigned courses, view student lists, confirm assignments, and view
the department timetable. Students and lecturers can use **Department timetable** to see
the shared schedule. The CoD can edit courses, assign lecturers, manage enrolments, set
credit limits, and view the department timetable. Only the appointed Timetabler can generate
schedules and use **Manage timetable** to create or edit an individual course's day,
time, and room. All roles can view the shared department timetable. Opening a timetable
refreshes it from MySQL, and **Refresh timetable** reloads it on demand, so changes saved
by the Timetabler appear in other connected app sessions. In local sessions, every role
in the same running app sees the shared in-memory schedule. Schedule saves reject
overlapping room bookings and lecturer assignments.

## 3. Run CRSS without MySQL

This is the recommended way to start the GUI when Maven artifacts or a MySQL server are
not available.

1. Install a JDK 17 or later and the VS Code **Extension Pack for Java**.
2. Open the workspace root, `F:\vscode projects\CRSS`.
3. In **Run and Debug**, select **Run CRSS (offline)** and press `F5`.
4. The `Compile CRSS (local JDK)` task compiles the source into `CRSS\target\classes`.

Equivalent PowerShell commands from the workspace root:

```powershell
Set-Location .\CRSS
$sources = Get-ChildItem .\src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force .\target\classes | Out-Null
javac --release 17 -d .\target\classes $sources
java -cp .\target\classes com.spas.crss.Main
```

The offline launch uses only compiled project classes and does not require the MySQL
Connector/J jar.

## 4. Connect CRSS to MySQL and SQLTools

SQLTools is a database client. It can inspect and administer MySQL, but the Java
application opens its own JDBC connection.

### Prepare MySQL

1. Start MySQL Server and confirm it is listening on the configured host and port.
2. In SQLTools, create or select a MySQL connection with host `localhost`, port `3306`,
   database `crss`, and a MySQL user with permission to create and modify tables.
3. If the database has not been created, run this once in a SQLTools query:

   ```sql
   CREATE DATABASE IF NOT EXISTS crss;
   ```

CRSS creates its application tables after connecting. It does not create the database
itself.

### Configure the JDBC driver

The **Run CRSS (MySQL)** launch configuration expects the MySQL Connector/J jar path in
the `CRSS_JDBC_JAR` environment variable. Set it in Windows user environment variables,
or set it in a PowerShell terminal and launch VS Code from that same terminal. For
example:

```powershell
$env:CRSS_JDBC_JAR = 'C:\path\to\mysql-connector-j-9.2.0.jar'
$env:CRSS_DB_USER = 'root'
```

The MySQL launch prompts for `CRSS_DB_PASSWORD`; the password is not stored in the
workspace. The default JDBC URL is
`jdbc:mysql://localhost:3306/crss?serverTimezone=UTC`. Set `CRSS_DB_URL` to override it.

For a launch outside VS Code, set all three database variables in the same terminal
before starting the Java process:

```powershell
$env:CRSS_DB_USER = 'root'
$env:CRSS_DB_PASSWORD = '<your MySQL password>'
$env:CRSS_DB_URL = 'jdbc:mysql://localhost:3306/crss?serverTimezone=UTC'
$env:CRSS_JDBC_JAR = 'C:\path\to\mysql-connector-j-9.2.0.jar'
```

Then compile and run with the jar on the classpath:

```powershell
Set-Location .\CRSS
$sources = Get-ChildItem .\src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force .\target\classes | Out-Null
javac --release 17 -d .\target\classes $sources
java -cp ".\target\classes;$env:CRSS_JDBC_JAR" com.spas.crss.Main
```

The SQLTools profile is in `../.vscode/settings.json`. The JDBC credentials used by CRSS
are separate from the SQLTools profile and should not be committed to project files.

## 5. Common errors and remedies

### Maven reports HTTP 403 or missing artifacts

The current workspace diagnostics reported HTTP 403 from Maven Central while resolving
`mysql-connector-j:9.2.0` and `maven-compiler-plugin:3.11.0`. This is a repository access
or dependency-resolution problem, not a Java source compilation error. The source files
can be compiled with the local JDK using the commands in section 3.

To use Maven packaging or the Maven classpath, install/configure Maven and use a
network-approved Maven repository or mirror. Do not place a database password in
`pom.xml`, `settings.json`, or `launch.json`.

### `mvn` is not recognized

Install Maven or add its `bin` folder to `PATH`, then open a new terminal. If only the
local GUI is needed, use the JDK-based launch in section 3.

### `No suitable driver` or JDBC driver not found

Confirm that `CRSS_JDBC_JAR` points to an existing MySQL Connector/J jar, that the jar is
included in the launch classpath, and that **Run CRSS (MySQL)** is selected.

### Connection refused or communications link failure

Check that MySQL Server is running, the JDBC URL host and port are correct, and port
`3306` is reachable. SQLTools being connected does not automatically connect the Java
application.

### Unknown database `crss`

Create the `crss` database in MySQL, then reconnect. CRSS creates tables but does not
create the database.

### Access denied

Check the MySQL username and password and ensure that the account has permission to
create and modify the CRSS tables. The Java launch prompt supplies the password for the
application connection.

### VS Code cannot find `com.spas.crss.Main`

Open the outer workspace folder `F:\vscode projects\CRSS`, not only its nested `CRSS`
folder. Run **Compile CRSS (local JDK)** and confirm
`CRSS\target\classes\com\spas\crss\Main.class` exists.

## 6. Build status in this workspace

The Java sources have been validated with `javac --release 17`. The remaining reported
IDE diagnostics concern Maven dependency and plugin downloads returning HTTP 403. The
JDK-based launch avoids those Maven downloads for local startup.
