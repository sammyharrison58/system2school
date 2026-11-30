package com.spas.crss.model;

public class Registration {
    public enum Status {
        PENDING, CONFIRMED, DROPPED, REJECTED
    }

    private String registrationId;
    private Student student;
    private Course course;
    private String semester;
    private Status status;

    public Registration(String registrationId, Student student, Course course, String semester) {
        this.registrationId = registrationId;
        this.student = student;
        this.course = course;
        this.semester = semester;
        this.status = Status.PENDING;
    }

    public String getRegistrationId() { return registrationId; }
    public Student getStudent() { return student; }
    public Course getCourse() { return course; }
    public String getSemester() { return semester; }
    public Status getStatus() { return status; }

    public void setStatus(Status status) { this.status = status; }

    public void confirm() {
        this.status = Status.CONFIRMED;
    }

    public void cancel() {
        this.status = Status.DROPPED;
    }

    public void reject() {
        this.status = Status.REJECTED;
    }

    @Override
    public String toString() {
        return registrationId + " | " + student.getStudentId() + " | " + course.getCourseCode() +
                " | " + status + " | " + semester;
    }
}
