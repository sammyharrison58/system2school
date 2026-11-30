package com.spas.crss.service;

import com.spas.crss.model.*;
import com.spas.crss.security.PasswordHasher;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientConnectionException;
import java.sql.Statement;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class DatabaseManager implements AutoCloseable {
    public record CreatedAccount(String userId, String temporaryPassword) {}

    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, Lecturer> lecturers = new HashMap<>();
    private final Map<String, CoD> cods = new HashMap<>();
    private final Map<String, Timetabler> timetablers = new HashMap<>();
    private final Map<String, Course> courses = new HashMap<>();
    private final Map<String, Registration> registrations = new HashMap<>();
    private final Map<String, Schedule> schedules = new HashMap<>();
    private String appointedTimetablerId;

    private final AtomicInteger regCounter = new AtomicInteger(1000);
    private final AtomicInteger schedCounter = new AtomicInteger(500);
    private final SecureRandom secureRandom = new SecureRandom();
    private Connection connection;
    private String offlineReason;
    private static final String TEMP_PASSWORD_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";

    private final List<String> rooms = Arrays.asList("Lab A", "Lab B", "Room 101", "Room 102", "Hall C", "Room 205");
    private final List<String> days = Arrays.asList("Monday", "Tuesday", "Wednesday", "Thursday", "Friday");
    private final List<String[]> timeSlots = Arrays.asList(
            new String[]{"08:00", "10:00"},
            new String[]{"10:00", "12:00"},
            new String[]{"12:00", "14:00"},
            new String[]{"14:00", "16:00"},
            new String[]{"16:00", "18:00"}
    );

    public DatabaseManager() {
        String databaseUser = System.getenv("CRSS_DB_USER");
        String databasePassword = System.getenv("CRSS_DB_PASSWORD");
        String databaseUrl = System.getenv().getOrDefault(
                "CRSS_DB_URL", "jdbc:mysql://localhost:3306/crss?serverTimezone=UTC");
        if (databaseUser == null || databaseUser.isBlank() || databasePassword == null) {
            switchToOfflineMode("MySQL credentials are not configured.", null);
            seedData();
            return;
        }

        try {
            connection = DriverManager.getConnection(databaseUrl, databaseUser, databasePassword);
            initializeSchema();
            if (isDatabaseEmpty()) {
                seedData();
                persistSeedData();
            } else {
                loadState();
                if (timetablers.isEmpty()) {
                    seedTimetablerAccount();
                    persistTimetablerAccounts();
                    persistTimetablerAppointment(timetablers.get(appointedTimetablerId));
                }
                if (appointedTimetablerId == null || !timetablers.containsKey(appointedTimetablerId)) {
                    Timetabler firstTimetabler = getAllTimetablers().get(0);
                    persistTimetablerAppointment(firstTimetabler);
                    appointedTimetablerId = firstTimetabler.getTimetablerId();
                }
            }
        } catch (SQLException exception) {
            switchToOfflineMode("Could not initialize MySQL database 'crss': " + exception.getMessage(), exception);
            resetState();
            seedData();
        } catch (DatabaseException exception) {
            switchToOfflineMode(exception.getMessage(), exception);
            resetState();
            seedData();
        }
    }

    public static final class DatabaseException extends RuntimeException {
        public DatabaseException(String message) {
            super(message);
        }

        public DatabaseException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private void insertTimetablerAppointment(Timetabler timetabler) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO timetabler_appointments (appointment_id, timetabler_id) VALUES (1, ?)")) {
            statement.setString(1, timetabler.getTimetablerId());
            statement.executeUpdate();
        }
    }

    private void persistTimetablerAppointment(Timetabler timetabler) {
        inTransaction("appoint the Timetabler", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO timetabler_appointments (appointment_id, timetabler_id) VALUES (1, ?) " +
                            "ON DUPLICATE KEY UPDATE timetabler_id = VALUES(timetabler_id)")) {
                statement.setString(1, timetabler.getTimetablerId());
                statement.executeUpdate();
            }
        });
    }

    @FunctionalInterface
    private interface SqlOperation {
        void run() throws SQLException;
    }

    private void initializeSchema() throws SQLException {
        List<String> statements = List.of(
                "CREATE TABLE IF NOT EXISTS cods (" +
                        "cod_id VARCHAR(16) PRIMARY KEY, name VARCHAR(120) NOT NULL, " +
                        "email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, " +
                        "department VARCHAR(120) NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS timetablers (" +
                        "timetabler_id VARCHAR(16) PRIMARY KEY, name VARCHAR(120) NOT NULL, " +
                        "email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, " +
                        "password_changed BOOLEAN NOT NULL DEFAULT FALSE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS timetabler_appointments (" +
                        "appointment_id TINYINT PRIMARY KEY, timetabler_id VARCHAR(16) NOT NULL, " +
                        "CONSTRAINT fk_appointment_timetabler FOREIGN KEY (timetabler_id) " +
                        "REFERENCES timetablers(timetabler_id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS students (" +
                        "student_id VARCHAR(16) PRIMARY KEY, name VARCHAR(120) NOT NULL, " +
                        "email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, " +
                        "min_credits INT NOT NULL, max_credits INT NOT NULL, " +
                        "password_changed BOOLEAN NOT NULL DEFAULT FALSE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS lecturers (" +
                        "lecturer_id VARCHAR(16) PRIMARY KEY, name VARCHAR(120) NOT NULL, " +
                        "email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, " +
                        "department VARCHAR(120) NOT NULL, confirmed_assignment BOOLEAN NOT NULL DEFAULT FALSE, " +
                        "password_changed BOOLEAN NOT NULL DEFAULT FALSE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS courses (" +
                        "course_code VARCHAR(24) PRIMARY KEY, title VARCHAR(180) NOT NULL, " +
                        "credit_hours INT NOT NULL, capacity INT NOT NULL, remaining_seats INT NOT NULL, " +
                        "semester VARCHAR(80) NOT NULL, lecturer_id VARCHAR(16) NULL, " +
                        "CONSTRAINT fk_courses_lecturer FOREIGN KEY (lecturer_id) " +
                        "REFERENCES lecturers(lecturer_id) ON DELETE SET NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS course_prerequisites (" +
                        "course_code VARCHAR(24) NOT NULL, prerequisite_code VARCHAR(24) NOT NULL, " +
                        "PRIMARY KEY (course_code, prerequisite_code), " +
                        "CONSTRAINT fk_prerequisites_course FOREIGN KEY (course_code) " +
                        "REFERENCES courses(course_code) ON DELETE CASCADE, " +
                        "CONSTRAINT fk_prerequisites_required FOREIGN KEY (prerequisite_code) " +
                        "REFERENCES courses(course_code) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS schedules (" +
                        "schedule_id VARCHAR(24) PRIMARY KEY, course_code VARCHAR(24) NOT NULL UNIQUE, " +
                        "class_day VARCHAR(16) NOT NULL, start_time VARCHAR(8) NOT NULL, " +
                        "end_time VARCHAR(8) NOT NULL, room VARCHAR(80) NOT NULL, " +
                        "CONSTRAINT fk_schedules_course FOREIGN KEY (course_code) " +
                        "REFERENCES courses(course_code) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
                "CREATE TABLE IF NOT EXISTS registrations (" +
                        "registration_id VARCHAR(24) PRIMARY KEY, student_id VARCHAR(16) NOT NULL, " +
                        "course_code VARCHAR(24) NOT NULL, semester VARCHAR(80) NOT NULL, status VARCHAR(16) NOT NULL, " +
                        "CONSTRAINT fk_registrations_student FOREIGN KEY (student_id) " +
                        "REFERENCES students(student_id), " +
                        "CONSTRAINT fk_registrations_course FOREIGN KEY (course_code) " +
                        "REFERENCES courses(course_code)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        );
        try (Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private boolean isDatabaseEmpty() throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM cods) + (SELECT COUNT(*) FROM timetablers) + " +
                "(SELECT COUNT(*) FROM students) + " +
                "(SELECT COUNT(*) FROM lecturers) + (SELECT COUNT(*) FROM courses) AS row_count";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            return result.next() && result.getLong("row_count") == 0;
        }
    }

    private void loadState() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT cod_id, name, email, password_hash, department FROM cods")) {
            while (result.next()) {
                CoD cod = CoD.fromStoredPasswordHash(
                        result.getString("cod_id"), result.getString("name"), result.getString("email"),
                        result.getString("password_hash"), result.getString("department"));
                cods.put(cod.getCodId(), cod);
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT timetabler_id, name, email, password_hash, password_changed FROM timetablers")) {
            while (result.next()) {
                Timetabler timetabler = Timetabler.fromStoredPasswordHash(
                        result.getString("timetabler_id"), result.getString("name"),
                        result.getString("email"), result.getString("password_hash"),
                        result.getBoolean("password_changed"));
                timetablers.put(timetabler.getTimetablerId(), timetabler);
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT timetabler_id FROM timetabler_appointments WHERE appointment_id = 1")) {
            if (result.next()) {
                appointedTimetablerId = result.getString("timetabler_id");
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT student_id, name, email, password_hash, min_credits, max_credits, password_changed " +
                             "FROM students")) {
            while (result.next()) {
                Student student = Student.fromStoredPasswordHash(
                        result.getString("student_id"), result.getString("name"), result.getString("email"),
                        result.getString("password_hash"), result.getInt("min_credits"),
                        result.getInt("max_credits"), result.getBoolean("password_changed"));
                students.put(student.getStudentId(), student);
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT lecturer_id, name, email, password_hash, department, confirmed_assignment, " +
                             "password_changed FROM lecturers")) {
            while (result.next()) {
                Lecturer lecturer = Lecturer.fromStoredPasswordHash(
                        result.getString("lecturer_id"), result.getString("name"), result.getString("email"),
                        result.getString("password_hash"), result.getString("department"),
                        result.getBoolean("confirmed_assignment"), result.getBoolean("password_changed"));
                lecturers.put(lecturer.getLecturerId(), lecturer);
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT course_code, title, credit_hours, capacity, remaining_seats, semester, lecturer_id " +
                             "FROM courses")) {
            while (result.next()) {
                Course course = new Course(
                        result.getString("course_code"), result.getString("title"),
                        result.getInt("credit_hours"), result.getInt("capacity"), result.getString("semester"));
                course.setRemainingSeats(result.getInt("remaining_seats"));
                String lecturerId = result.getString("lecturer_id");
                Lecturer lecturer = lecturers.get(lecturerId);
                if (lecturer != null) {
                    course.setLecturer(lecturer);
                    lecturer.addCourse(course);
                }
                courses.put(course.getCourseCode(), course);
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT course_code, prerequisite_code FROM course_prerequisites")) {
            while (result.next()) {
                Course course = courses.get(result.getString("course_code"));
                if (course != null) {
                    course.addPrerequisite(result.getString("prerequisite_code"));
                }
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT schedule_id, course_code, class_day, start_time, end_time, room FROM schedules")) {
            while (result.next()) {
                Course course = courses.get(result.getString("course_code"));
                if (course != null) {
                    Schedule schedule = new Schedule(
                            result.getString("schedule_id"), result.getString("class_day"),
                            result.getString("start_time"), result.getString("end_time"), result.getString("room"));
                    schedule.setCourse(course);
                    course.setSchedule(schedule);
                    schedules.put(schedule.getScheduleId(), schedule);
                }
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT registration_id, student_id, course_code, semester, status FROM registrations")) {
            while (result.next()) {
                Student student = students.get(result.getString("student_id"));
                Course course = courses.get(result.getString("course_code"));
                if (student != null && course != null) {
                    Registration registration = new Registration(
                            result.getString("registration_id"), student, course, result.getString("semester"));
                    registration.setStatus(Registration.Status.valueOf(result.getString("status")));
                    registrations.put(registration.getRegistrationId(), registration);
                    student.addRegistration(registration);
                }
            }
        }

        regCounter.set(Math.max(1000, nextSequence(registrations.keySet(), "REG")));
        schedCounter.set(Math.max(500, nextSequence(schedules.keySet(), "SCH")));
    }

    private int nextSequence(Collection<String> ids, String prefix) {
        return ids.stream()
                .filter(id -> id.startsWith(prefix))
                .map(id -> id.substring(prefix.length()))
                .mapToInt(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException exception) {
                        return 0;
                    }
                })
                .max()
                .orElse(0) + 1;
    }

    private void persistSeedData() {
        inTransaction("seed the database", () -> {
            for (CoD cod : cods.values()) {
                insertCod(cod);
            }
            for (Timetabler timetabler : timetablers.values()) {
                insertTimetabler(timetabler);
            }
            Timetabler appointed = timetablers.get(appointedTimetablerId);
            if (appointed != null) {
                insertTimetablerAppointment(appointed);
            }
            for (Student student : students.values()) {
                insertStudent(student);
            }
            for (Lecturer lecturer : lecturers.values()) {
                insertLecturer(lecturer);
            }
            for (Course course : courses.values()) {
                insertCourse(course);
            }
            for (Course course : courses.values()) {
                insertPrerequisites(course);
            }
            for (Schedule schedule : schedules.values()) {
                insertSchedule(schedule);
            }
        });
    }

    private void insertCod(CoD cod) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO cods (cod_id, name, email, password_hash, department) VALUES (?, ?, ?, ?, ?)")) {
            statement.setString(1, cod.getCodId());
            statement.setString(2, cod.getName());
            statement.setString(3, cod.getEmail());
            statement.setString(4, cod.getPasswordHash());
            statement.setString(5, cod.getDepartment());
            statement.executeUpdate();
        }
    }

    private void insertTimetabler(Timetabler timetabler) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO timetablers " +
                        "(timetabler_id, name, email, password_hash, password_changed) VALUES (?, ?, ?, ?, ?)")) {
            statement.setString(1, timetabler.getTimetablerId());
            statement.setString(2, timetabler.getName());
            statement.setString(3, timetabler.getEmail());
            statement.setString(4, timetabler.getPasswordHash());
            statement.setBoolean(5, timetabler.isPasswordChanged());
            statement.executeUpdate();
        }
    }

    private void persistTimetablerAccounts() {
        inTransaction("create the default timetabler account", () -> {
            for (Timetabler timetabler : timetablers.values()) {
                insertTimetabler(timetabler);
            }
        });
    }

    private void insertStudent(Student student) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO students (student_id, name, email, password_hash, min_credits, max_credits, password_changed) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, student.getStudentId());
            statement.setString(2, student.getName());
            statement.setString(3, student.getEmail());
            statement.setString(4, student.getPasswordHash());
            statement.setInt(5, student.getMinCredits());
            statement.setInt(6, student.getMaxCredits());
            statement.setBoolean(7, student.isPasswordChanged());
            statement.executeUpdate();
        }
    }

    private void insertLecturer(Lecturer lecturer) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO lecturers (lecturer_id, name, email, password_hash, department, " +
                        "confirmed_assignment, password_changed) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, lecturer.getLecturerId());
            statement.setString(2, lecturer.getName());
            statement.setString(3, lecturer.getEmail());
            statement.setString(4, lecturer.getPasswordHash());
            statement.setString(5, lecturer.getDepartment());
            statement.setBoolean(6, lecturer.isConfirmedAssignment());
            statement.setBoolean(7, lecturer.isPasswordChanged());
            statement.executeUpdate();
        }
    }

    private void insertCourse(Course course) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO courses (course_code, title, credit_hours, capacity, remaining_seats, semester, lecturer_id) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, course.getCourseCode());
            statement.setString(2, course.getTitle());
            statement.setInt(3, course.getCreditHours());
            statement.setInt(4, course.getCapacity());
            statement.setInt(5, course.getRemainingSeats());
            statement.setString(6, course.getSemester());
            if (course.getLecturer() == null) {
                statement.setNull(7, java.sql.Types.VARCHAR);
            } else {
                statement.setString(7, course.getLecturer().getLecturerId());
            }
            statement.executeUpdate();
        }
    }

    private void insertPrerequisites(Course course) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO course_prerequisites (course_code, prerequisite_code) VALUES (?, ?)")) {
            for (String prerequisite : course.getPrerequisites()) {
                statement.setString(1, course.getCourseCode());
                statement.setString(2, prerequisite);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertSchedule(Schedule schedule) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO schedules (schedule_id, course_code, class_day, start_time, end_time, room) " +
                        "VALUES (?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, schedule.getScheduleId());
            statement.setString(2, schedule.getCourse().getCourseCode());
            statement.setString(3, schedule.getDay());
            statement.setString(4, schedule.getStartTime());
            statement.setString(5, schedule.getEndTime());
            statement.setString(6, schedule.getRoom());
            statement.executeUpdate();
        }
    }

    private void insertRegistration(Registration registration) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO registrations (registration_id, student_id, course_code, semester, status) " +
                        "VALUES (?, ?, ?, ?, ?)")) {
            statement.setString(1, registration.getRegistrationId());
            statement.setString(2, registration.getStudent().getStudentId());
            statement.setString(3, registration.getCourse().getCourseCode());
            statement.setString(4, registration.getSemester());
            statement.setString(5, registration.getStatus().name());
            statement.executeUpdate();
        }
    }

    private void updateRegistrationStatus(String registrationId, Registration.Status status) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE registrations SET status = ? WHERE registration_id = ?")) {
            statement.setString(1, status.name());
            statement.setString(2, registrationId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Registration was not found in MySQL.");
            }
        }
    }

    private void updateCourseSeats(Course course, int remainingSeats) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE courses SET remaining_seats = ? WHERE course_code = ?")) {
            statement.setInt(1, remainingSeats);
            statement.setString(2, course.getCourseCode());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Course was not found in MySQL.");
            }
        }
    }

    private void inTransaction(String operation, SqlOperation sqlOperation) {
        Connection activeConnection = connection;
        if (activeConnection == null) {
            return;
        }

        boolean previousAutoCommit;
        try {
            previousAutoCommit = activeConnection.getAutoCommit();
            activeConnection.setAutoCommit(false);
        } catch (SQLException exception) {
            if (isConnectionFailure(exception)) {
                switchToOfflineMode("MySQL connection was lost while attempting to " + operation + ".", exception);
                return;
            }
            throw new DatabaseException("Could not " + operation + ". Check MySQL availability and permissions.",
                    exception);
        }

        SQLException failure = null;
        boolean connectionLost = false;
        try {
            sqlOperation.run();
            activeConnection.commit();
        } catch (SQLException exception) {
            failure = exception;
            connectionLost = isConnectionFailure(exception);
            try {
                activeConnection.rollback();
            } catch (SQLException rollbackException) {
                failure.addSuppressed(rollbackException);
                connectionLost |= isConnectionFailure(rollbackException);
            }
        }

        try {
            activeConnection.setAutoCommit(previousAutoCommit);
        } catch (SQLException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
            connectionLost |= isConnectionFailure(exception);
        }

        if (failure != null) {
            if (connectionLost) {
                switchToOfflineMode("MySQL connection was lost while attempting to " + operation + ".", failure);
                return;
            }
            throw new DatabaseException("Could not " + operation + ". Check MySQL availability and permissions.",
                    failure);
        }
    }

    private boolean isConnectionFailure(SQLException exception) {
        String sqlState = exception.getSQLState();
        return exception instanceof SQLNonTransientConnectionException
                || exception instanceof SQLTransientConnectionException
                || exception instanceof SQLRecoverableException
                || (sqlState != null && sqlState.startsWith("08"));
    }

    private void switchToOfflineMode(String reason, Throwable cause) {
        Connection activeConnection = connection;
        connection = null;
        offlineReason = reason;
        if (activeConnection != null) {
            try {
                activeConnection.close();
            } catch (SQLException closeException) {
                if (cause != null) {
                    cause.addSuppressed(closeException);
                }
            }
        }
        if (cause != null) {
            System.err.println("CRSS switched to temporary in-memory mode: " + reason);
            cause.printStackTrace(System.err);
        }
    }

    private void resetState() {
        students.clear();
        lecturers.clear();
        cods.clear();
        timetablers.clear();
        appointedTimetablerId = null;
        courses.clear();
        registrations.clear();
        schedules.clear();
        regCounter.set(1000);
        schedCounter.set(500);
    }

    public boolean isDatabaseConnected() {
        return connection != null;
    }

    public String getOfflineReason() {
        return offlineReason;
    }

    private void seedData() {
        CoD cod = new CoD("COD001", "Dr. Jane Wambui", "jane.wambui@uni.ac.ke", "cod123", "Computer Science");
        cods.put(cod.getCodId(), cod);
        seedTimetablerAccount();

        Lecturer l1 = new Lecturer("LEC001", "Prof. John Kamau", "john.kamau@uni.ac.ke", "lec123", "Computer Science");
        Lecturer l2 = new Lecturer("LEC002", "Dr. Mary Achieng", "mary.achieng@uni.ac.ke", "lec123", "Computer Science");
        Lecturer l3 = new Lecturer("LEC003", "Mr. Peter Ochieng", "peter.ochieng@uni.ac.ke", "lec123", "Computer Science");
        lecturers.put(l1.getLecturerId(), l1);
        lecturers.put(l2.getLecturerId(), l2);
        lecturers.put(l3.getLecturerId(), l3);

        Student s1 = new Student("STU001", "Sammy Harrison Libendi", "sammy@student.uni.ac.ke", "stu123");
        Student s2 = new Student("STU002", "Joseph Omondi Ougo", "joseph@student.uni.ac.ke", "stu123");
        Student s3 = new Student("STU003", "Jackson Gitahi", "jackson@student.uni.ac.ke", "stu123");
        Student s4 = new Student("STU004", "Derick Abade Okeyo", "derick@student.uni.ac.ke", "stu123");
        Student s5 = new Student("STU005", "Linus Ayieko Omwoyo", "linus@student.uni.ac.ke", "stu123");
        students.put(s1.getStudentId(), s1);
        students.put(s2.getStudentId(), s2);
        students.put(s3.getStudentId(), s3);
        students.put(s4.getStudentId(), s4);
        students.put(s5.getStudentId(), s5);

        String sem = "2026/2027 Sem 1";
        Course c1 = new Course("CCS3201", "Software Engineering Principles", 3, 40, sem);
        Course c2 = new Course("CCS3202", "Database Systems", 3, 35, sem);
        Course c3 = new Course("CCS3203", "Operating Systems", 3, 30, sem);
        Course c4 = new Course("CCS3101", "Data Structures & Algorithms", 3, 40, sem);
        Course c5 = new Course("CCS3102", "Object Oriented Programming", 3, 45, sem);
        Course c6 = new Course("CCS3301", "Computer Networks", 3, 30, sem);
        Course c7 = new Course("CCS3302", "Web Application Development", 3, 35, sem);
        Course c8 = new Course("MAT2101", "Discrete Mathematics", 3, 50, sem);

        c1.addPrerequisite("CCS3101");
        c2.addPrerequisite("CCS3101");
        c3.addPrerequisite("CCS3102");
        c6.addPrerequisite("CCS3101");
        c7.addPrerequisite("CCS3102");

        courses.put(c1.getCourseCode(), c1);
        courses.put(c2.getCourseCode(), c2);
        courses.put(c3.getCourseCode(), c3);
        courses.put(c4.getCourseCode(), c4);
        courses.put(c5.getCourseCode(), c5);
        courses.put(c6.getCourseCode(), c6);
        courses.put(c7.getCourseCode(), c7);
        courses.put(c8.getCourseCode(), c8);

        c1.setLecturer(l1); l1.addCourse(c1);
        c2.setLecturer(l2); l2.addCourse(c2);
        c3.setLecturer(l1); l1.addCourse(c3);
        c4.setLecturer(l3); l3.addCourse(c4);
        c5.setLecturer(l2); l2.addCourse(c5);
        c6.setLecturer(l3); l3.addCourse(c6);
        Schedule sch1 = new Schedule("SCH501", "Monday", "08:00", "10:00", "Lab A");
        sch1.setCourse(c1); c1.setSchedule(sch1); schedules.put(sch1.getScheduleId(), sch1);

        Schedule sch2 = new Schedule("SCH502", "Monday", "10:00", "12:00", "Room 101");
        sch2.setCourse(c2); c2.setSchedule(sch2); schedules.put(sch2.getScheduleId(), sch2);

        Schedule sch3 = new Schedule("SCH503", "Tuesday", "08:00", "10:00", "Lab B");
        sch3.setCourse(c3); c3.setSchedule(sch3); schedules.put(sch3.getScheduleId(), sch3);

        Schedule sch4 = new Schedule("SCH504", "Wednesday", "14:00", "16:00", "Hall C");
        sch4.setCourse(c4); c4.setSchedule(sch4); schedules.put(sch4.getScheduleId(), sch4);

        Schedule sch5 = new Schedule("SCH505", "Thursday", "10:00", "12:00", "Room 102");
        sch5.setCourse(c5); c5.setSchedule(sch5); schedules.put(sch5.getScheduleId(), sch5);

        Schedule sch6 = new Schedule("SCH506", "Friday", "08:00", "10:00", "Room 205");
        sch6.setCourse(c6); c6.setSchedule(sch6); schedules.put(sch6.getScheduleId(), sch6);
    }

    public Object login(String id, String password) {
        if (students.containsKey(id) && students.get(id).matchesPassword(password)) {
            return students.get(id);
        }
        if (lecturers.containsKey(id) && lecturers.get(id).matchesPassword(password)) {
            return lecturers.get(id);
        }
        if (cods.containsKey(id) && cods.get(id).matchesPassword(password)) {
            return cods.get(id);
        }
        if (timetablers.containsKey(id) && timetablers.get(id).matchesPassword(password)) {
            return timetablers.get(id);
        }
        return null;
    }

    private void seedTimetablerAccount() {
        Timetabler timetabler = new Timetabler(
                "TIM001", "CRSS Timetabler", "timetabler@uni.ac.ke", "tim123");
        timetablers.put(timetabler.getTimetablerId(), timetabler);
        appointedTimetablerId = timetabler.getTimetablerId();
    }

    public synchronized CreatedAccount createStudentAccount(String name, String email) {
        validateNewAccount(name, email);
        String id = nextAvailableId("STU", students.keySet());
        String password = generateTemporaryPassword();
        Student student = new Student(id, name.trim(), email.trim(), password);
        inTransaction("create student account", () -> insertStudent(student));
        students.put(id, student);
        return new CreatedAccount(id, password);
    }

    public synchronized void appointTimetabler(CoD cod, Timetabler timetabler) {
        if (cod == null || cods.get(cod.getCodId()) != cod) {
            throw new SecurityException("Only a signed-in CoD can appoint a Timetabler.");
        }
        if (timetabler == null || timetablers.get(timetabler.getTimetablerId()) != timetabler) {
            throw new IllegalArgumentException("Select a registered Timetabler to appoint.");
        }
        persistTimetablerAppointment(timetabler);
        appointedTimetablerId = timetabler.getTimetablerId();
    }

    public synchronized Timetabler getAppointedTimetabler() {
        refreshAppointedTimetablerId();
        return timetablers.get(appointedTimetablerId);
    }

    public synchronized boolean isAppointedTimetabler(Timetabler timetabler) {
        refreshAppointedTimetablerId();
        return timetabler != null
                && timetablers.get(timetabler.getTimetablerId()) == timetabler
                && timetabler.getTimetablerId().equals(appointedTimetablerId);
    }

    private void refreshAppointedTimetablerId() {
        Connection activeConnection = connection;
        if (activeConnection == null) {
            return;
        }
        try (Statement statement = activeConnection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT timetabler_id FROM timetabler_appointments WHERE appointment_id = 1")) {
            appointedTimetablerId = result.next() ? result.getString("timetabler_id") : null;
        } catch (SQLException exception) {
            if (isConnectionFailure(exception)) {
                switchToOfflineMode("MySQL connection was lost while checking the appointed Timetabler.", exception);
            }
            throw new DatabaseException("Could not check the appointed Timetabler.", exception);
        }
    }

    public synchronized CreatedAccount createLecturerAccount(String name, String email, String department) {
        validateNewAccount(name, email);
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department is required.");
        }
        String id = nextAvailableId("LEC", lecturers.keySet());
        String password = generateTemporaryPassword();
        Lecturer lecturer = new Lecturer(id, name.trim(), email.trim(), password, department.trim());
        inTransaction("create lecturer account", () -> insertLecturer(lecturer));
        lecturers.put(id, lecturer);
        return new CreatedAccount(id, password);
    }

    public synchronized CreatedAccount createTimetablerAccount(String name, String email) {
        validateNewAccount(name, email);
        String id = nextAvailableId("TIM", timetablers.keySet());
        String password = generateTemporaryPassword();
        Timetabler timetabler = new Timetabler(id, name.trim(), email.trim(), password);
        inTransaction("create timetabler account", () -> insertTimetabler(timetabler));
        timetablers.put(id, timetabler);
        return new CreatedAccount(id, password);
    }

    public String changePassword(Student student, String currentPassword, String newPassword) {
        if (student == null || students.get(student.getStudentId()) != student) {
            return "Error: Student account not found.";
        }
        String validationError = validatePasswordChange(
                student.matchesPassword(currentPassword), student.matchesPassword(newPassword), newPassword);
        if (validationError != null) {
            return validationError;
        }
        String passwordHash = PasswordHasher.hash(newPassword);
        inTransaction("update student password", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE students SET password_hash = ?, password_changed = TRUE WHERE student_id = ?")) {
                statement.setString(1, passwordHash);
                statement.setString(2, student.getStudentId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Student account was not found in MySQL.");
                }
            }
        });
        student.restorePasswordHash(passwordHash, true);
        return "Password updated successfully.";
    }

    public String changePassword(Lecturer lecturer, String currentPassword, String newPassword) {
        if (lecturer == null || lecturers.get(lecturer.getLecturerId()) != lecturer) {
            return "Error: Lecturer account not found.";
        }
        String validationError = validatePasswordChange(
                lecturer.matchesPassword(currentPassword), lecturer.matchesPassword(newPassword), newPassword);
        if (validationError != null) {
            return validationError;
        }
        String passwordHash = PasswordHasher.hash(newPassword);
        inTransaction("update lecturer password", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE lecturers SET password_hash = ?, password_changed = TRUE WHERE lecturer_id = ?")) {
                statement.setString(1, passwordHash);
                statement.setString(2, lecturer.getLecturerId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Lecturer account was not found in MySQL.");
                }
            }
        });
        lecturer.restorePasswordHash(passwordHash, true);
        return "Password updated successfully.";
    }

    public String changePassword(Timetabler timetabler, String currentPassword, String newPassword) {
        if (timetabler == null || timetablers.get(timetabler.getTimetablerId()) != timetabler) {
            return "Error: Timetabler account not found.";
        }
        String validationError = validatePasswordChange(
                timetabler.matchesPassword(currentPassword),
                timetabler.matchesPassword(newPassword), newPassword);
        if (validationError != null) {
            return validationError;
        }
        String passwordHash = PasswordHasher.hash(newPassword);
        inTransaction("update timetabler password", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE timetablers SET password_hash = ?, password_changed = TRUE WHERE timetabler_id = ?")) {
                statement.setString(1, passwordHash);
                statement.setString(2, timetabler.getTimetablerId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Timetabler account was not found in MySQL.");
                }
            }
        });
        timetabler.restorePasswordHash(passwordHash, true);
        return "Password updated successfully.";
    }

    private void validateNewAccount(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required.");
        }
        if (email == null || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        boolean emailInUse = students.values().stream()
                .anyMatch(student -> student.getEmail().equalsIgnoreCase(email.trim()))
                || lecturers.values().stream()
                .anyMatch(lecturer -> lecturer.getEmail().equalsIgnoreCase(email.trim()))
                || cods.values().stream()
                .anyMatch(cod -> cod.getEmail().equalsIgnoreCase(email.trim()))
                || timetablers.values().stream()
                .anyMatch(timetabler -> timetabler.getEmail().equalsIgnoreCase(email.trim()));
        if (emailInUse) {
            throw new IllegalArgumentException("That email address is already associated with an account.");
        }
    }

    private String nextAvailableId(String prefix, Collection<String> existingIds) {
        int sequence = 1;
        String candidate;
        do {
            candidate = prefix + String.format(Locale.ROOT, "%03d", sequence++);
        } while (existingIds.contains(candidate));
        return candidate;
    }

    private String generateTemporaryPassword() {
        StringBuilder password = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            password.append(TEMP_PASSWORD_CHARACTERS.charAt(
                    secureRandom.nextInt(TEMP_PASSWORD_CHARACTERS.length())));
        }
        return password.toString();
    }

    private String validatePasswordChange(boolean currentPasswordMatches,
                                          boolean newPasswordMatches, String newPassword) {
        if (!currentPasswordMatches) {
            return "Error: Current password is incorrect.";
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 8) {
            return "Error: New password must be at least 8 characters.";
        }
        if (newPasswordMatches) {
            return "Error: Choose a password different from your current password.";
        }
        return null;
    }

    public List<Course> getCoursesForSemester(String semester) {
        return courses.values().stream()
                .filter(c -> c.getSemester().equals(semester))
                .collect(Collectors.toList());
    }

    public List<Course> getAllCourses() {
        return new ArrayList<>(courses.values());
    }

    public Course getCourse(String code) {
        return courses.get(code);
    }

    public String registerStudentForCourses(Student student, List<String> courseCodes, String semester) {
        int newCredits = 0;
        List<Course> toRegister = new ArrayList<>();
        Set<String> selectedCodes = new HashSet<>();
        for (String code : courseCodes) {
            Course c = courses.get(code);
            if (c == null) return "Error: Course " + code + " not found.";
            if (!c.getSemester().equals(semester)) return "Error: Course " + code + " not offered this semester.";
            if (!selectedCodes.add(code)) return "Error: Course " + code + " was selected more than once.";
            toRegister.add(c);
            newCredits += c.getCreditHours();
        }

        int current = student.getCurrentCredits();
        if (current + newCredits > student.getMaxCredits()) {
            return "Error: Credit limit exceeded. Current: " + current + ", Attempting: +" + newCredits +
                    ", Max: " + student.getMaxCredits();
        }

        for (Course c : toRegister) {
            boolean already = student.getRegistrations().stream()
                    .anyMatch(r -> r.getCourse().getCourseCode().equals(c.getCourseCode())
                            && r.getStatus() == Registration.Status.CONFIRMED);
            if (already) return "Error: Already registered for " + c.getCourseCode();

            if (!c.checkCapacity()) return "Error: Course is full - " + c.getCourseCode();

            List<String> missing = new ArrayList<>();
            for (String pre : c.getPrerequisites()) {
                boolean hasPre = student.getRegistrations().stream()
                        .anyMatch(r -> r.getCourse().getCourseCode().equals(pre)
                                && r.getStatus() == Registration.Status.CONFIRMED);
                if (!hasPre) missing.add(pre);
            }
            if (!missing.isEmpty()) {
                return "Error: Missing prerequisites for " + c.getCourseCode() + ": " + String.join(", ", missing);
            }

            String clash = checkTimetableClash(student, c);
            if (clash != null) return clash;
        }

        List<Registration> newRegistrations = new ArrayList<>();
        for (Course course : toRegister) {
            Registration registration = new Registration(
                    "REG" + regCounter.getAndIncrement(), student, course, semester);
            registration.confirm();
            newRegistrations.add(registration);
        }
        inTransaction("register student for courses", () -> {
            for (Registration registration : newRegistrations) {
                insertRegistration(registration);
                updateCourseSeats(registration.getCourse(), registration.getCourse().getRemainingSeats() - 1);
            }
        });

        StringBuilder result = new StringBuilder("Successfully registered for:\n");
        for (Registration registration : newRegistrations) {
            registrations.put(registration.getRegistrationId(), registration);
            student.addRegistration(registration);
            registration.getCourse().decreaseSeats();
            result.append("  - ").append(registration.getCourse().getCourseCode())
                    .append(" (").append(registration.getCourse().getTitle()).append(")\n");
        }
        result.append("New total credits: ").append(student.getCurrentCredits());
        return result.toString();
    }

    private String checkTimetableClash(Student student, Course newCourse) {
        Schedule newSch = newCourse.getSchedule();
        if (newSch == null) return null;

        for (Registration r : student.getRegistrations()) {
            if (r.getStatus() != Registration.Status.CONFIRMED) continue;
            Schedule existing = r.getCourse().getSchedule();
            if (existing == null) continue;
            if (existing.getDay().equals(newSch.getDay()) &&
                    timesOverlap(existing.getStartTime(), existing.getEndTime(),
                            newSch.getStartTime(), newSch.getEndTime())) {
                return "Error: Timetable clash with " + r.getCourse().getCourseCode() +
                        " (" + existing.getTimeSlot() + ") and " + newCourse.getCourseCode() +
                        " (" + newSch.getTimeSlot() + ")";
            }
        }
        return null;
    }

    private boolean timesOverlap(String s1, String e1, String s2, String e2) {
        int start1 = toMinutes(s1);
        int end1 = toMinutes(e1);
        int start2 = toMinutes(s2);
        int end2 = toMinutes(e2);
        return start1 < end2 && start2 < end1;
    }

    private int toMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    public String dropCourse(Student student, String courseCode) {
        Registration found = null;
        for (Registration r : student.getRegistrations()) {
            if (r.getCourse().getCourseCode().equals(courseCode)
                    && r.getStatus() == Registration.Status.CONFIRMED) {
                found = r;
                break;
            }
        }
        if (found == null) return "Error: You are not registered for " + courseCode;

        Registration registrationToDrop = found;
        Course course = registrationToDrop.getCourse();
        int restoredSeats = Math.min(course.getCapacity(), course.getRemainingSeats() + 1);
        inTransaction("drop course registration", () -> {
            updateRegistrationStatus(registrationToDrop.getRegistrationId(), Registration.Status.DROPPED);
            updateCourseSeats(course, restoredSeats);
        });
        registrationToDrop.cancel();
        course.increaseSeats();
        return "Successfully dropped " + courseCode + ". Seat restored.";
    }

    public void addCourse(Course course) {
        inTransaction("add course", () -> {
            insertCourse(course);
            insertPrerequisites(course);
        });
        courses.put(course.getCourseCode(), course);
    }

    public boolean editCourse(String code, String newTitle, Integer credits, Integer capacity) {
        Course c = courses.get(code);
        if (c == null) return false;
        String updatedTitle = newTitle != null && !newTitle.isBlank() ? newTitle : c.getTitle();
        int updatedCredits = credits != null ? credits : c.getCreditHours();
        int updatedCapacity = capacity != null ? capacity : c.getCapacity();
        int updatedRemaining = Math.max(0,
                Math.min(updatedCapacity, c.getRemainingSeats() + updatedCapacity - c.getCapacity()));
        inTransaction("edit course", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE courses SET title = ?, credit_hours = ?, capacity = ?, remaining_seats = ? " +
                            "WHERE course_code = ?")) {
                statement.setString(1, updatedTitle);
                statement.setInt(2, updatedCredits);
                statement.setInt(3, updatedCapacity);
                statement.setInt(4, updatedRemaining);
                statement.setString(5, code);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Course was not found in MySQL.");
                }
            }
        });
        c.setTitle(updatedTitle);
        c.setCreditHours(updatedCredits);
        c.setCapacity(updatedCapacity);
        c.setRemainingSeats(updatedRemaining);
        return true;
    }

    public String assignLecturer(String courseCode, String lecturerId) {
        Course c = courses.get(courseCode);
        Lecturer l = lecturers.get(lecturerId);
        if (c == null) return "Error: Course not found.";
        if (l == null) return "Error: Lecturer not found.";

        inTransaction("assign lecturer to course", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE courses SET lecturer_id = ? WHERE course_code = ?")) {
                statement.setString(1, l.getLecturerId());
                statement.setString(2, courseCode);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Course was not found in MySQL.");
                }
            }
        });
        if (c.getLecturer() != null) {
            c.getLecturer().removeCourse(c);
        }
        c.setLecturer(l);
        l.addCourse(c);
        return "Assigned " + l.getName() + " to " + courseCode;
    }

    public List<Registration> getAllRegistrations() {
        return new ArrayList<>(registrations.values());
    }

    public List<Registration> getPendingRegistrations() {
        return registrations.values().stream()
                .filter(r -> r.getStatus() == Registration.Status.PENDING)
                .collect(Collectors.toList());
    }

    public String manageEnrolment(String regId, boolean approve) {
        Registration r = registrations.get(regId);
        if (r == null) return "Error: Registration not found.";
        if (approve) {
            if (r.getStatus() == Registration.Status.PENDING) {
                if (!r.getCourse().checkCapacity()) {
                    return "Error: Course is full - " + r.getCourse().getCourseCode();
                }
                inTransaction("approve registration", () -> {
                    updateRegistrationStatus(regId, Registration.Status.CONFIRMED);
                    updateCourseSeats(r.getCourse(), r.getCourse().getRemainingSeats() - 1);
                });
                r.confirm();
                r.getCourse().decreaseSeats();
                return "Approved registration " + regId;
            }
            return "Registration already processed.";
        } else {
            if (r.getStatus() != Registration.Status.PENDING) {
                return "Registration already processed.";
            }
            inTransaction("reject registration",
                    () -> updateRegistrationStatus(regId, Registration.Status.REJECTED));
            r.reject();
            return "Rejected registration " + regId;
        }
    }

    public void setCreditLimits(Student student, int min, int max) {
        inTransaction("update student credit limits", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE students SET min_credits = ?, max_credits = ? WHERE student_id = ?")) {
                statement.setInt(1, min);
                statement.setInt(2, max);
                statement.setString(3, student.getStudentId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Student account was not found in MySQL.");
                }
            }
        });
        student.setMinCredits(min);
        student.setMaxCredits(max);
    }

    public void confirmLecturerAssignment(Lecturer lecturer) {
        inTransaction("confirm lecturer assignment", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE lecturers SET confirmed_assignment = TRUE WHERE lecturer_id = ?")) {
                statement.setString(1, lecturer.getLecturerId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Lecturer account was not found in MySQL.");
                }
            }
        });
        lecturer.setConfirmedAssignment(true);
    }

    public List<Student> getStudentsForCourse(String courseCode) {
        return registrations.values().stream()
                .filter(r -> r.getCourse().getCourseCode().equals(courseCode)
                        && r.getStatus() == Registration.Status.CONFIRMED)
                .map(Registration::getStudent)
                .collect(Collectors.toList());
    }

    public List<Schedule> getAllSchedules() {
        return new ArrayList<>(schedules.values());
    }

    public synchronized void refreshSchedules() {
        Connection activeConnection = connection;
        if (activeConnection == null) {
            return;
        }

        List<Schedule> refreshedSchedules = new ArrayList<>();
        try (Statement statement = activeConnection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT schedule_id, course_code, class_day, start_time, end_time, room FROM schedules")) {
            while (result.next()) {
                Course course = courses.get(result.getString("course_code"));
                if (course != null) {
                    Schedule schedule = new Schedule(
                            result.getString("schedule_id"), result.getString("class_day"),
                            result.getString("start_time"), result.getString("end_time"), result.getString("room"));
                    schedule.setCourse(course);
                    refreshedSchedules.add(schedule);
                }
            }
        } catch (SQLException exception) {
            if (isConnectionFailure(exception)) {
                switchToOfflineMode("MySQL connection was lost while refreshing the shared timetable.", exception);
            }
            throw new DatabaseException("Could not refresh the shared timetable from MySQL.", exception);
        }

        schedules.clear();
        for (Course course : courses.values()) {
            course.setSchedule(null);
        }
        for (Schedule schedule : refreshedSchedules) {
            schedules.put(schedule.getScheduleId(), schedule);
            schedule.getCourse().setSchedule(schedule);
        }
    }

    public List<String> getRooms() { return rooms; }
    public List<String> getDays() { return days; }
    public List<String[]> getTimeSlots() { return timeSlots; }

    public void saveSchedule(Timetabler timetabler, Schedule s) {
        requireTimetabler(timetabler);
        validateSchedule(s);
        inTransaction("save course schedule", () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO schedules (schedule_id, course_code, class_day, start_time, end_time, room) " +
                            "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                            "schedule_id = VALUES(schedule_id), course_code = VALUES(course_code), " +
                            "class_day = VALUES(class_day), " +
                            "start_time = VALUES(start_time), end_time = VALUES(end_time), room = VALUES(room)")) {
                statement.setString(1, s.getScheduleId());
                statement.setString(2, s.getCourse().getCourseCode());
                statement.setString(3, s.getDay());
                statement.setString(4, s.getStartTime());
                statement.setString(5, s.getEndTime());
                statement.setString(6, s.getRoom());
                statement.executeUpdate();
            }
        });
        schedules.values().removeIf(existing ->
                existing.getCourse() != null
                        && existing.getCourse().getCourseCode().equals(s.getCourse().getCourseCode()));
        schedules.put(s.getScheduleId(), s);
        if (s.getCourse() != null) {
            s.getCourse().setSchedule(s);
        }
    }

    public void requireTimetabler(Timetabler timetabler) {
        if (!isAppointedTimetabler(timetabler)) {
            throw new SecurityException("Only the Timetabler appointed by the CoD can create or edit schedules.");
        }
    }

    private void validateSchedule(Schedule schedule) {
        if (schedule == null || schedule.getCourse() == null) {
            throw new IllegalArgumentException("Select a course before saving its schedule.");
        }
        Course course = schedule.getCourse();
        if (courses.get(course.getCourseCode()) != course) {
            throw new IllegalArgumentException("The selected course is not available.");
        }
        if (schedule.getScheduleId() == null || schedule.getScheduleId().isBlank()) {
            throw new IllegalArgumentException("A schedule ID is required.");
        }
        Schedule existingId = schedules.get(schedule.getScheduleId());
        if (existingId != null && !existingId.getCourse().getCourseCode().equals(course.getCourseCode())) {
            throw new IllegalArgumentException("That schedule ID is already assigned to another course.");
        }
        if (!days.contains(schedule.getDay())) {
            throw new IllegalArgumentException("Select a valid weekday.");
        }
        if (!rooms.contains(schedule.getRoom())) {
            throw new IllegalArgumentException("Select a valid room.");
        }

        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(schedule.getStartTime());
            end = LocalTime.parse(schedule.getEndTime());
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new IllegalArgumentException("Enter a valid start and end time in HH:mm format.", exception);
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("The schedule end time must be after its start time.");
        }

        for (Schedule existing : schedules.values()) {
            Course existingCourse = existing.getCourse();
            if (existingCourse == null
                    || existingCourse.getCourseCode().equals(course.getCourseCode())
                    || !Objects.equals(existingCourse.getSemester(), course.getSemester())
                    || !existing.getDay().equals(schedule.getDay())) {
                continue;
            }
            LocalTime existingStart = LocalTime.parse(existing.getStartTime());
            LocalTime existingEnd = LocalTime.parse(existing.getEndTime());
            boolean overlaps = start.isBefore(existingEnd) && existingStart.isBefore(end);
            if (!overlaps) {
                continue;
            }
            if (existing.getRoom().equals(schedule.getRoom())) {
                throw new IllegalArgumentException("Room " + schedule.getRoom() + " is already booked for "
                        + existingCourse.getCourseCode() + " at that time.");
            }
            Lecturer lecturer = course.getLecturer();
            Lecturer existingLecturer = existingCourse.getLecturer();
            if (lecturer != null && existingLecturer != null
                    && lecturer.getLecturerId().equals(existingLecturer.getLecturerId())) {
                throw new IllegalArgumentException(lecturer.getName() + " is already teaching "
                        + existingCourse.getCourseCode() + " at that time.");
            }
        }
    }

    public synchronized String nextScheduleId() {
        String scheduleId;
        do {
            scheduleId = "SCH" + schedCounter.getAndIncrement();
        } while (schedules.containsKey(scheduleId));
        return scheduleId;
    }

    public List<Timetabler> getAllTimetablers() {
        return timetablers.values().stream()
                .sorted(Comparator.comparing(Timetabler::getTimetablerId))
                .collect(Collectors.toList());
    }

    public Collection<Student> getAllStudents() { return students.values(); }
    public Collection<Lecturer> getAllLecturers() { return lecturers.values(); }
    public Collection<Course> getAllCoursesCollection() { return courses.values(); }

    @Override
    public void close() {
        Connection activeConnection = connection;
        if (activeConnection != null) {
            try {
                activeConnection.close();
                connection = null;
            } catch (SQLException exception) {
                throw new DatabaseException("Could not close the MySQL connection.", exception);
            }
        }
    }
}
