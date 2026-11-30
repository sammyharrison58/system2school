package com.spas.crss.model;

import com.spas.crss.security.PasswordHasher;

import java.util.ArrayList;
import java.util.List;

public class Student {
    private String studentId;
    private String name;
    private String email;
    private String passwordHash;
    private int maxCredits;
    private int minCredits;
    private List<Registration> registrations;
    private boolean passwordChanged;

    public Student(String studentId, String name, String email, String password) {
        this(studentId, name, email, PasswordHasher.hash(password), 12, 24, false);
    }

    private Student(String studentId, String name, String email, String passwordHash,
                    int minCredits, int maxCredits, boolean passwordChanged) {
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.maxCredits = maxCredits;
        this.minCredits = minCredits;
        this.registrations = new ArrayList<>();
        this.passwordChanged = passwordChanged;
    }

    public static Student fromStoredPasswordHash(String studentId, String name, String email,
                                                 String passwordHash, int minCredits, int maxCredits,
                                                 boolean passwordChanged) {
        return new Student(studentId, name, email, passwordHash, minCredits, maxCredits, passwordChanged);
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public int getMaxCredits() { return maxCredits; }
    public int getMinCredits() { return minCredits; }
    public List<Registration> getRegistrations() { return registrations; }
    public boolean isPasswordChanged() { return passwordChanged; }

    public void setMaxCredits(int maxCredits) { this.maxCredits = maxCredits; }
    public void setMinCredits(int minCredits) { this.minCredits = minCredits; }
    public boolean matchesPassword(String password) { return PasswordHasher.matches(password, passwordHash); }
    public void restorePasswordHash(String passwordHash, boolean passwordChanged) {
        this.passwordHash = passwordHash;
        this.passwordChanged = passwordChanged;
    }

    public void addRegistration(Registration reg) {
        registrations.add(reg);
    }

    public void removeRegistration(Registration reg) {
        registrations.remove(reg);
    }

    public int getCurrentCredits() {
        return registrations.stream()
                .filter(r -> r.getStatus() == Registration.Status.CONFIRMED)
                .mapToInt(r -> r.getCourse().getCreditHours())
                .sum();
    }

    public List<Course> getRegisteredCourses() {
        List<Course> courses = new ArrayList<>();
        for (Registration r : registrations) {
            if (r.getStatus() == Registration.Status.CONFIRMED) {
                courses.add(r.getCourse());
            }
        }
        return courses;
    }

    @Override
    public String toString() {
        return studentId + " - " + name;
    }
}
