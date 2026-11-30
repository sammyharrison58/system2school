package com.spas.crss.ui;

import com.spas.crss.model.*;
import com.spas.crss.service.DatabaseManager;
import com.spas.crss.service.ScheduleGenerator;

import java.util.*;

public class ConsoleUI {
    private final Scanner scanner = new Scanner(System.in);
    private final DatabaseManager db = new DatabaseManager();
    private final ScheduleGenerator scheduleGenerator = new ScheduleGenerator(db);
    private Object currentUser = null;
    private final String CURRENT_SEMESTER = "2026/2027 Sem 1";

    public void start() {
        printBanner();
        while (true) {
            if (currentUser == null) {
                showLogin();
            } else if (currentUser instanceof Student) {
                studentMenu((Student) currentUser);
            } else if (currentUser instanceof Lecturer) {
                lecturerMenu((Lecturer) currentUser);
            } else if (currentUser instanceof CoD) {
                codMenu((CoD) currentUser);
            } else if (currentUser instanceof Timetabler) {
                timetablerMenu((Timetabler) currentUser);
            }
        }
    }

    private void printBanner() {
        System.out.println("\n============================================================");
        System.out.println("   SPAS Course Registration and Scheduling System (CRSS)");
        System.out.println("   CCS 3201 - Software Engineering Principles");
        System.out.println("============================================================");
        System.out.println("Demo accounts:");
        System.out.println("  Student : STU001 / stu123   (Sammy Libendi)");
        System.out.println("  Lecturer: LEC001 / lec123   (Prof. John Kamau)");
        System.out.println("  CoD     : COD001 / cod123   (Dr. Jane Wambui)");
        System.out.println("  Timetabler: TIM001 / tim123");
        System.out.println("============================================================\n");
    }

    private void showLogin() {
        System.out.println("--- LOGIN ---");
        System.out.print("ID: ");
        String id = scanner.nextLine().trim();
        System.out.print("Password: ");
        String pwd = scanner.nextLine().trim();

        Object user = db.login(id, pwd);
        if (user == null) {
            System.out.println("Invalid credentials. Please try again.\n");
        } else {
            currentUser = user;
            System.out.println("\nWelcome, " + getUserName(user) + "!\n");
        }
    }

    private String getUserName(Object user) {
        if (user instanceof Student) return ((Student) user).getName();
        if (user instanceof Lecturer) return ((Lecturer) user).getName();
        if (user instanceof CoD) return ((CoD) user).getName();
        if (user instanceof Timetabler) return ((Timetabler) user).getName();
        return "User";
    }

    private void logout() {
        currentUser = null;
        System.out.println("Logged out successfully.\n");
    }

    private void studentMenu(Student student) {
        while (currentUser != null) {
            System.out.println("===== STUDENT MENU (" + student.getName() + ") =====");
            System.out.println("1. View available courses");
            System.out.println("2. Register for courses");
            System.out.println("3. View my registered units & credits");
            System.out.println("4. View weekly timetable");
            System.out.println("5. View department timetable");
            System.out.println("6. Drop a course");
            System.out.println("7. Logout");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> viewAvailableCourses();
                case "2" -> registerForCourses(student);
                case "3" -> viewRegisteredUnits(student);
                case "4" -> viewStudentTimetable(student);
                case "5" -> viewDepartmentTimetable();
                case "6" -> dropCourse(student);
                case "7" -> { logout(); return; }
                default -> System.out.println("Invalid choice.\n");
            }
        }
    }

    private void viewAvailableCourses() {
        System.out.println("\n--- Available Courses (" + CURRENT_SEMESTER + ") ---");
        List<Course> courses = db.getCoursesForSemester(CURRENT_SEMESTER);
        if (courses.isEmpty()) {
            System.out.println("No courses found.");
        } else {
            for (Course c : courses) {
                System.out.println("  " + c);
                if (!c.getPrerequisites().isEmpty()) {
                    System.out.println("      Prerequisites: " + String.join(", ", c.getPrerequisites()));
                }
            }
        }
        System.out.println();
    }

    private void registerForCourses(Student student) {
        System.out.println("\n--- Register for Courses ---");
        viewAvailableCourses();
        System.out.print("Enter course codes separated by commas (e.g. CCS3201,CCS3202): ");
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) {
            System.out.println("No courses entered.\n");
            return;
        }
        List<String> codes = Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        String result = db.registerStudentForCourses(student, codes, CURRENT_SEMESTER);
        System.out.println(result + "\n");
    }

    private void viewRegisteredUnits(Student student) {
        System.out.println("\n--- My Registered Units ---");
        List<Course> registered = student.getRegisteredCourses();
        if (registered.isEmpty()) {
            System.out.println("You have no confirmed registrations.");
        } else {
            for (Course c : registered) {
                System.out.println("  " + c.getCourseCode() + " - " + c.getTitle() +
                        " (" + c.getCreditHours() + " credits)");
            }
            System.out.println("Total credits: " + student.getCurrentCredits() +
                    " (Min: " + student.getMinCredits() + ", Max: " + student.getMaxCredits() + ")");
        }
        System.out.println();
    }

    private void viewStudentTimetable(Student student) {
        System.out.println("\n--- Weekly Timetable ---");
        List<Course> registered = student.getRegisteredCourses();
        if (registered.isEmpty()) {
            System.out.println("No registered courses. Timetable is empty.\n");
            return;
        }

        Map<String, List<String>> byDay = new LinkedHashMap<>();
        for (String d : List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday")) {
            byDay.put(d, new ArrayList<>());
        }

        for (Course c : registered) {
            Schedule s = c.getSchedule();
            if (s != null) {
                String entry = String.format("%s-%s  %s  [%s]  Room: %s",
                        s.getStartTime(), s.getEndTime(), c.getCourseCode(), c.getTitle(), s.getRoom());
                byDay.get(s.getDay()).add(entry);
            } else {
                System.out.println("  " + c.getCourseCode() + " - No schedule assigned yet.");
            }
        }

        for (Map.Entry<String, List<String>> e : byDay.entrySet()) {
            System.out.println(e.getKey() + ":");
            if (e.getValue().isEmpty()) {
                System.out.println("  (free)");
            } else {
                e.getValue().sort(Comparator.naturalOrder());
                for (String line : e.getValue()) {
                    System.out.println("  " + line);
                }
            }
        }
        System.out.println();
    }

    private void dropCourse(Student student) {
        System.out.println("\n--- Drop a Course ---");
        viewRegisteredUnits(student);
        System.out.print("Enter course code to drop: ");
        String code = scanner.nextLine().trim().toUpperCase();
        String result = db.dropCourse(student, code);
        System.out.println(result + "\n");
    }

    private void lecturerMenu(Lecturer lecturer) {
        while (currentUser != null) {
            System.out.println("===== LECTURER MENU (" + lecturer.getName() + ") =====");
            System.out.println("1. View assigned courses");
            System.out.println("2. View student list for a course");
            System.out.println("3. View my teaching timetable");
            System.out.println("4. View department timetable");
            System.out.println("5. Confirm assignment acceptance");
            System.out.println("6. Logout");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> viewAssignedCourses(lecturer);
                case "2" -> viewStudentList(lecturer);
                case "3" -> viewLecturerTimetable(lecturer);
                case "4" -> viewDepartmentTimetable();
                case "5" -> {
                    db.confirmLecturerAssignment(lecturer);
                    System.out.println("Assignment confirmed. Thank you.\n");
                }
                case "6" -> { logout(); return; }
                default -> System.out.println("Invalid choice.\n");
            }
        }
    }

    private void viewAssignedCourses(Lecturer lecturer) {
        System.out.println("\n--- Assigned Courses ---");
        List<Course> courses = lecturer.viewAssignedCourses();
        if (courses.isEmpty()) {
            System.out.println("No courses assigned yet.");
        } else {
            for (Course c : courses) {
                System.out.println("  " + c);
                if (c.getSchedule() != null) {
                    System.out.println("      Schedule: " + c.getSchedule().getTimeSlot() +
                            " @ " + c.getSchedule().getRoom());
                }
            }
        }
        System.out.println();
    }

    private void viewStudentList(Lecturer lecturer) {
        System.out.println("\n--- Student List ---");
        List<Course> courses = lecturer.viewAssignedCourses();
        if (courses.isEmpty()) {
            System.out.println("No assigned courses.\n");
            return;
        }
        System.out.println("Your courses:");
        for (int i = 0; i < courses.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + courses.get(i).getCourseCode());
        }
        System.out.print("Select course number: ");
        try {
            int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
            if (idx < 0 || idx >= courses.size()) {
                System.out.println("Invalid selection.\n");
                return;
            }
            Course selected = courses.get(idx);
            List<Student> students = db.getStudentsForCourse(selected.getCourseCode());
            System.out.println("\nStudents registered for " + selected.getCourseCode() + ":");
            if (students.isEmpty()) {
                System.out.println("  (none yet)");
            } else {
                for (Student s : students) {
                    System.out.println("  " + s.getStudentId() + " - " + s.getName() + " (" + s.getEmail() + ")");
                }
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.\n");
        }
        System.out.println();
    }

    private void viewLecturerTimetable(Lecturer lecturer) {
        System.out.println("\n--- Teaching Timetable ---");
        Map<String, List<String>> byDay = new LinkedHashMap<>();
        for (String d : List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday")) {
            byDay.put(d, new ArrayList<>());
        }

        for (Course c : lecturer.getAssignedCourses()) {
            Schedule s = c.getSchedule();
            if (s != null) {
                String entry = String.format("%s-%s  %s  [%s]  Room: %s",
                        s.getStartTime(), s.getEndTime(), c.getCourseCode(), c.getTitle(), s.getRoom());
                byDay.get(s.getDay()).add(entry);
            }
        }

        for (Map.Entry<String, List<String>> e : byDay.entrySet()) {
            System.out.println(e.getKey() + ":");
            if (e.getValue().isEmpty()) {
                System.out.println("  (free)");
            } else {
                e.getValue().sort(Comparator.naturalOrder());
                for (String line : e.getValue()) {
                    System.out.println("  " + line);
                }
            }
        }
        System.out.println();
    }

    private void codMenu(CoD cod) {
        while (currentUser != null) {
            System.out.println("===== CoD MENU (" + cod.getName() + ") =====");
            System.out.println("1. View all courses");
            System.out.println("2. Add a new course");
            System.out.println("3. Edit a course");
            System.out.println("4. Assign lecturer to course");
            System.out.println("5. View / Manage enrolments");
            System.out.println("6. Set student credit limits");
            System.out.println("7. View conflict report");
            System.out.println("8. View department timetable");
            System.out.println("9. Logout");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> viewAllCourses();
                case "2" -> addCourse();
                case "3" -> editCourse();
                case "4" -> assignLecturer();
                case "5" -> manageEnrolments();
                case "6" -> setCreditLimits();
                case "7" -> System.out.println(scheduleGenerator.reportConflicts(CURRENT_SEMESTER) + "\n");
                case "8" -> viewDepartmentTimetable();
                case "9" -> { logout(); return; }
                default -> System.out.println("Invalid choice.\n");
            }
        }
    }

    private void timetablerMenu(Timetabler timetabler) {
        while (currentUser != null) {
            System.out.println("===== TIMETABLER MENU (" + timetabler.getName() + ") =====");
            System.out.println("1. View department timetable");
            System.out.println("2. Generate schedules for unscheduled courses");
            System.out.println("3. Logout");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> viewDepartmentTimetable();
                case "2" -> System.out.println(scheduleGenerator.generate(timetabler, CURRENT_SEMESTER) + "\n");
                case "3" -> { logout(); return; }
                default -> System.out.println("Invalid choice.\n");
            }
        }
    }

    private void viewDepartmentTimetable() {
        db.refreshSchedules();
        System.out.println("\n--- Department Timetable ---");
        for (Course course : db.getCoursesForSemester(CURRENT_SEMESTER)) {
            Schedule schedule = course.getSchedule();
            if (schedule != null) {
                System.out.println("  " + schedule.getDay() + " " + schedule.getStartTime() + "-"
                        + schedule.getEndTime() + " | " + course.getCourseCode() + " - "
                        + course.getTitle() + " | " + schedule.getRoom());
            }
        }
        System.out.println();
    }

    private void viewAllCourses() {
        System.out.println("\n--- All Courses ---");
        for (Course c : db.getAllCourses()) {
            System.out.println("  " + c);
            if (!c.getPrerequisites().isEmpty()) {
                System.out.println("      Prereqs: " + String.join(", ", c.getPrerequisites()));
            }
            if (c.getSchedule() != null) {
                System.out.println("      Schedule: " + c.getSchedule().getTimeSlot() + " @ " + c.getSchedule().getRoom());
            }
        }
        System.out.println();
    }

    private void addCourse() {
        System.out.println("\n--- Add New Course ---");
        System.out.print("Course code: ");
        String code = scanner.nextLine().trim().toUpperCase();
        if (db.getCourse(code) != null) {
            System.out.println("Course already exists.\n");
            return;
        }
        System.out.print("Title: ");
        String title = scanner.nextLine().trim();
        System.out.print("Credit hours: ");
        int credits = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Capacity: ");
        int capacity = Integer.parseInt(scanner.nextLine().trim());

        Course c = new Course(code, title, credits, capacity, CURRENT_SEMESTER);
        System.out.print("Prerequisites (comma-separated codes, or leave blank): ");
        String pre = scanner.nextLine().trim();
        if (!pre.isEmpty()) {
            for (String p : pre.split(",")) {
                c.addPrerequisite(p.trim().toUpperCase());
            }
        }
        db.addCourse(c);
        System.out.println("Course " + code + " added successfully.\n");
    }

    private void editCourse() {
        System.out.println("\n--- Edit Course ---");
        System.out.print("Course code: ");
        String code = scanner.nextLine().trim().toUpperCase();
        Course c = db.getCourse(code);
        if (c == null) {
            System.out.println("Course not found.\n");
            return;
        }
        System.out.println("Current: " + c);
        System.out.print("New title (or Enter to keep): ");
        String title = scanner.nextLine().trim();
        System.out.print("New credits (or Enter to keep): ");
        String credStr = scanner.nextLine().trim();
        System.out.print("New capacity (or Enter to keep): ");
        String capStr = scanner.nextLine().trim();

        Integer credits = credStr.isEmpty() ? null : Integer.parseInt(credStr);
        Integer capacity = capStr.isEmpty() ? null : Integer.parseInt(capStr);
        db.editCourse(code, title.isEmpty() ? null : title, credits, capacity);
        System.out.println("Course updated.\n");
    }

    private void assignLecturer() {
        System.out.println("\n--- Assign Lecturer ---");
        System.out.println("Courses:");
        for (Course c : db.getAllCourses()) {
            String lec = c.getLecturer() != null ? c.getLecturer().getName() : "UNASSIGNED";
            System.out.println("  " + c.getCourseCode() + " -> " + lec);
        }
        System.out.println("\nLecturers:");
        for (Lecturer l : db.getAllLecturers()) {
            System.out.println("  " + l);
        }
        System.out.print("\nCourse code: ");
        String code = scanner.nextLine().trim().toUpperCase();
        System.out.print("Lecturer ID: ");
        String lecId = scanner.nextLine().trim().toUpperCase();
        String result = db.assignLecturer(code, lecId);
        System.out.println(result + "\n");
    }

    private void manageEnrolments() {
        System.out.println("\n--- Manage Enrolments ---");
        List<Registration> all = db.getAllRegistrations();
        if (all.isEmpty()) {
            System.out.println("No registrations yet.\n");
            return;
        }
        for (Registration r : all) {
            System.out.println("  " + r);
        }
        System.out.print("\nEnter Registration ID to approve/reject (or blank to skip): ");
        String regId = scanner.nextLine().trim().toUpperCase();
        if (regId.isEmpty()) return;
        System.out.print("Approve (A) or Reject (R)? ");
        String action = scanner.nextLine().trim().toUpperCase();
        boolean approve = action.startsWith("A");
        System.out.println(db.manageEnrolment(regId, approve) + "\n");
    }

    private void setCreditLimits() {
        System.out.println("\n--- Set Credit Limits ---");
        System.out.println("Students:");
        for (Student s : db.getAllStudents()) {
            System.out.println("  " + s + " (min=" + s.getMinCredits() + ", max=" + s.getMaxCredits() + ")");
        }
        System.out.print("Student ID: ");
        String id = scanner.nextLine().trim().toUpperCase();
        Student s = null;
        for (Student st : db.getAllStudents()) {
            if (st.getStudentId().equals(id)) { s = st; break; }
        }
        if (s == null) {
            System.out.println("Student not found.\n");
            return;
        }
        System.out.print("Min credits: ");
        int min = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Max credits: ");
        int max = Integer.parseInt(scanner.nextLine().trim());
        db.setCreditLimits(s, min, max);
        System.out.println("Limits updated for " + s.getName() + ".\n");
    }
}
