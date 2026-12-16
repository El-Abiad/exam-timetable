package core;

import model.Course;
import model.Timetable;

public interface SchedulerListener {
    void coursePlaced(int workerId, int day, int slot, Course course);

    void bestUpdated(int workerId, Timetable best);

    void workerFinished(int workerId, Timetable result);
}
