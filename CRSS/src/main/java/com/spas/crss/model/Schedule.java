package com.spas.crss.model;

public class Schedule {
    private String scheduleId;
    private String day;
    private String startTime;
    private String endTime;
    private String room;
    private Course course;

    public Schedule(String scheduleId, String day, String startTime, String endTime, String room) {
        this.scheduleId = scheduleId;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
    }

    public String getScheduleId() { return scheduleId; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getRoom() { return room; }
    public Course getCourse() { return course; }

    public void setCourse(Course course) { this.course = course; }
    public void setDay(String day) { this.day = day; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public void setRoom(String room) { this.room = room; }

    public String getTimeSlot() {
        return day + " " + startTime + "-" + endTime;
    }

    @Override
    public String toString() {
        String code = course != null ? course.getCourseCode() : "N/A";
        return String.format("%s | %s %s-%s | Room: %s | Course: %s",
                scheduleId, day, startTime, endTime, room, code);
    }
}
