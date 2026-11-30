package com.spas.crss.service;

import com.spas.crss.model.Course;
import com.spas.crss.model.Lecturer;
import com.spas.crss.model.Schedule;
import com.spas.crss.model.Timetabler;

import java.util.*;

public class ScheduleGenerator {
    private final DatabaseManager db;

    public ScheduleGenerator(DatabaseManager db) {
        this.db = db;
    }

    public String generate(Timetabler timetabler, String semester) {
        db.requireTimetabler(timetabler);
        List<Course> toSchedule = new ArrayList<>();
        for (Course c : db.getAllCourses()) {
            if (c.getSemester().equals(semester) && c.getSchedule() == null) {
                if (c.getLecturer() == null) {
                    return "Error: Course " + c.getCourseCode() + " has no lecturer assigned. " +
                            "Please assign lecturers first.";
                }
                toSchedule.add(c);
            }
        }

        if (toSchedule.isEmpty()) {
            return "All courses for " + semester + " already have schedules assigned.";
        }

        Set<String> roomBusy = new HashSet<>();
        Set<String> lecturerBusy = new HashSet<>();

        for (Schedule s : db.getAllSchedules()) {
            if (s.getCourse() != null) {
                String roomKey = s.getDay() + "|" + s.getStartTime() + "|" + s.getRoom();
                roomBusy.add(roomKey);
                if (s.getCourse().getLecturer() != null) {
                    String lecKey = s.getCourse().getLecturer().getLecturerId() + "|" + s.getDay() + "|" + s.getStartTime();
                    lecturerBusy.add(lecKey);
                }
            }
        }

        List<String> conflicts = new ArrayList<>();
        List<Schedule> generated = new ArrayList<>();

        for (Course course : toSchedule) {
            boolean assigned = false;
            Lecturer lec = course.getLecturer();

            outer:
            for (String day : db.getDays()) {
                for (String[] slot : db.getTimeSlots()) {
                    String start = slot[0];
                    String end = slot[1];
                    for (String room : db.getRooms()) {
                        String roomKey = day + "|" + start + "|" + room;
                        String lecKey = lec.getLecturerId() + "|" + day + "|" + start;

                        if (!roomBusy.contains(roomKey) && !lecturerBusy.contains(lecKey)) {
                            Schedule sch = new Schedule(db.nextScheduleId(), day, start, end, room);
                            sch.setCourse(course);
                            db.saveSchedule(timetabler, sch);

                            roomBusy.add(roomKey);
                            lecturerBusy.add(lecKey);
                            generated.add(sch);
                            assigned = true;
                            break outer;
                        }
                    }
                }
            }

            if (!assigned) {
                conflicts.add("Could not find free slot for " + course.getCourseCode() +
                        " (Lecturer: " + lec.getName() + "). Too many constraints.");
            }
        }

        if (!conflicts.isEmpty()) {
            StringBuilder sb = new StringBuilder("Partial schedule generated. Conflicts:\n");
            for (String c : conflicts) sb.append("  - ").append(c).append("\n");
            sb.append("Successfully scheduled: ").append(generated.size()).append(" courses.");
            return sb.toString();
        }

        StringBuilder sb = new StringBuilder("Successfully generated clash-free schedule for ")
                .append(generated.size()).append(" courses:\n");
        for (Schedule s : generated) {
            sb.append("  ").append(s).append("\n");
        }
        return sb.toString();
    }

    public String reportConflicts(String semester) {
        StringBuilder sb = new StringBuilder("Conflict Report for " + semester + ":\n");
        Map<String, List<Course>> byLecturer = new HashMap<>();
        for (Course c : db.getAllCourses()) {
            if (c.getSemester().equals(semester) && c.getLecturer() != null) {
                byLecturer.computeIfAbsent(c.getLecturer().getLecturerId(), k -> new ArrayList<>()).add(c);
            }
        }
        for (Map.Entry<String, List<Course>> e : byLecturer.entrySet()) {
            if (e.getValue().size() > 5) {
                sb.append("  Lecturer ").append(e.getKey()).append(" has ").append(e.getValue().size())
                        .append(" courses (possible overload).\n");
            }
        }
        long unassigned = db.getAllCourses().stream()
                .filter(c -> c.getSemester().equals(semester) && c.getLecturer() == null)
                .count();
        if (unassigned > 0) {
            sb.append("  ").append(unassigned).append(" course(s) have no lecturer assigned.\n");
        }
        long noSchedule = db.getAllCourses().stream()
                .filter(c -> c.getSemester().equals(semester) && c.getSchedule() == null)
                .count();
        sb.append("  ").append(noSchedule).append(" course(s) still need scheduling.\n");
        return sb.toString();
    }
}
