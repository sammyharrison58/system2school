package com.spas.crss.model;

import com.spas.crss.security.PasswordHasher;

import java.util.ArrayList;
import java.util.List;

public class Lecturer {
    private String lecturerId;
    private String name;
    private String email;
    private String passwordHash;
    private String department;
    private List<Course> assignedCourses;
    private boolean confirmedAssignment;
    private boolean passwordChanged;

    public Lecturer(String lecturerId, String name, String email, String password, String department) {
        this(lecturerId, name, email, PasswordHasher.hash(password), department, false, false);
    }

    private Lecturer(String lecturerId, String name, String email, String passwordHash,
                     String department, boolean confirmedAssignment, boolean passwordChanged) {
        this.lecturerId = lecturerId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.department = department;
        this.assignedCourses = new ArrayList<>();
        this.confirmedAssignment = confirmedAssignment;
        this.passwordChanged = passwordChanged;
    }

    public static Lecturer fromStoredPasswordHash(String lecturerId, String name, String email,
                                                  String passwordHash, String department,
                                                  boolean confirmedAssignment, boolean passwordChanged) {
        return new Lecturer(lecturerId, name, email, passwordHash, department,
                confirmedAssignment, passwordChanged);
    }

    public String getLecturerId() { return lecturerId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getDepartment() { return department; }
    public List<Course> getAssignedCourses() { return assignedCourses; }
    public boolean isConfirmedAssignment() { return confirmedAssignment; }
    public boolean isPasswordChanged() { return passwordChanged; }

    public boolean matchesPassword(String password) { return PasswordHasher.matches(password, passwordHash); }
    public void restorePasswordHash(String passwordHash, boolean passwordChanged) {
        this.passwordHash = passwordHash;
        this.passwordChanged = passwordChanged;
    }
    public void setConfirmedAssignment(boolean confirmed) { this.confirmedAssignment = confirmed; }

    public void addCourse(Course course) {
        if (!assignedCourses.contains(course)) {
            assignedCourses.add(course);
        }
    }

    public void removeCourse(Course course) {
        assignedCourses.remove(course);
    }

    public List<Course> viewAssignedCourses() {
        return new ArrayList<>(assignedCourses);
    }

    @Override
    public String toString() {
        return lecturerId + " - " + name + " (" + department + ")";
    }
}
