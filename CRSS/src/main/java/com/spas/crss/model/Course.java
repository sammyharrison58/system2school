package com.spas.crss.model;

import java.util.ArrayList;
import java.util.List;

public class Course {
    private String courseCode;
    private String title;
    private int creditHours;
    private int capacity;
    private int remainingSeats;
    private String semester;
    private List<String> prerequisites;
    private Lecturer lecturer;
    private Schedule schedule;

    public Course(String courseCode, String title, int creditHours, int capacity, String semester) {
        this.courseCode = courseCode;
        this.title = title;
        this.creditHours = creditHours;
        this.capacity = capacity;
        this.remainingSeats = capacity;
        this.semester = semester;
        this.prerequisites = new ArrayList<>();
    }

    public String getCourseCode() { return courseCode; }
    public String getTitle() { return title; }
    public int getCreditHours() { return creditHours; }
    public int getCapacity() { return capacity; }
    public int getRemainingSeats() { return remainingSeats; }
    public String getSemester() { return semester; }
    public List<String> getPrerequisites() { return prerequisites; }
    public Lecturer getLecturer() { return lecturer; }
    public Schedule getSchedule() { return schedule; }

    public void setTitle(String title) { this.title = title; }
    public void setCreditHours(int creditHours) { this.creditHours = creditHours; }
    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
    public void setRemainingSeats(int remainingSeats) { this.remainingSeats = remainingSeats; }
    public void setSemester(String semester) { this.semester = semester; }
    public void setLecturer(Lecturer lecturer) { this.lecturer = lecturer; }
    public void setSchedule(Schedule schedule) { this.schedule = schedule; }

    public void addPrerequisite(String courseCode) {
        if (!prerequisites.contains(courseCode)) {
            prerequisites.add(courseCode);
        }
    }

    public boolean checkCapacity() {
        return remainingSeats > 0;
    }

    public void decreaseSeats() {
        if (remainingSeats > 0) {
            remainingSeats--;
        }
    }

    public void increaseSeats() {
        if (remainingSeats < capacity) {
            remainingSeats++;
        }
    }

    @Override
    public String toString() {
        String lec = lecturer != null ? lecturer.getName() : "Unassigned";
        return String.format("%s | %s | %d credits | Seats: %d/%d | Lecturer: %s",
                courseCode, title, creditHours, remainingSeats, capacity, lec);
    }
}
