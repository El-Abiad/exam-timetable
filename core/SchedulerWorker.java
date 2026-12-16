package core;

import java.util.*;
import model.*;

public class SchedulerWorker extends Thread {
    private int workerId;
    private List<Course> courses;
    private ConflictMatrix matrix;
    private int days;
    private int slotsPerDay;
    private BestTimeTable sharedBest;
    private SchedulerListener listener;
    private int delayMs;
    private Timetable result;

    public SchedulerWorker(int id, List<Course> courses,
        ConflictMatrix matrix, int days, int slotsPerDay, BestTimeTable sharedBest){
            this(id, courses, matrix, days, slotsPerDay, sharedBest, null, 0);
        }

    public SchedulerWorker(int id, List<Course> courses,
        ConflictMatrix matrix, int days, int slotsPerDay, BestTimeTable sharedBest,
        SchedulerListener listener, int delayMs){
            super("Worker: " + id);
            this.workerId = id;
            this.courses = new ArrayList<>(courses);
            this.matrix = matrix;
            this.days = days;
            this.slotsPerDay = slotsPerDay;
            this.sharedBest = sharedBest;
            this.listener = listener;
            this.delayMs = delayMs;
        }

    @Override
    public void run(){
        Scheduler scheduler = new Scheduler();

        result = scheduler.generate(courses, matrix, days, slotsPerDay, workerId, listener, delayMs);

        try{
            boolean updated = sharedBest.updateIfBetter(result);

            if(updated && listener != null){
                listener.bestUpdated(workerId, result);
            }
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
        }

        if(listener != null){
            listener.workerFinished(workerId, result);
        }
    }

    public Timetable getResult(){
        return result;
    }
}
