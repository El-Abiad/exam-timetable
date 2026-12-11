package core;

import java.util.*;
import model.*;

public class SchedulerWorker extends Thread {
    private List<Course> courses;
    private ConflictMatrix matrix;
    private int days;
    private int slotsPerDay;
    private BestTimeTable sharedBest;
    private Timetable result;

    public SchedulerWorker(int id, List<Course> courses, 
        ConflictMatrix matrix, int days, int slotsPerDay, BestTimeTable sharedBest){
            super("Worker: " + id);
            this.courses = new ArrayList<>(courses);
            this.matrix = matrix;
            this.days = days;
            this.slotsPerDay = slotsPerDay;
            this.sharedBest = sharedBest;
        }

    @Override
    public void run(){
        Scheduler scheduler = new Scheduler();

        result = scheduler.generate(courses, matrix, days, slotsPerDay);

        try{
            boolean updated = sharedBest.updateIfBetter(result);

            if(updated){
                System.out.println(getName() + " That is a better one!");
            }

            System.out.println(getName() + " just finished courses without slots " 
            + result.getCoursesWithoutSlots());
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
        }
    }

    public Timetable getResult(){
        return result;
    }
}
