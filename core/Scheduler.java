package core;

import java.util.*;
import model.*;

public class Scheduler {

    public Timetable generate(List<Course> courses, ConflictMatrix matrix, int days, int slotsPerDay){
        return generate(courses, matrix, days, slotsPerDay, -1, null, 0);
    }

    public Timetable generate(List<Course> courses, ConflictMatrix matrix, int days, int slotsPerDay,
                              int workerId, SchedulerListener listener, int delayMs){
        Timetable timetable = new Timetable(days, slotsPerDay);

        for(Course course : courses){
            boolean placed = false;
            int i = matrix.getIndex(course.getID());

            for(int d = 0; d < days && !placed; d++){
                for(int slot = 0; slot < slotsPerDay && !placed; slot++){
                    boolean canBePlaced = true;

                    for(Course otherCourse : timetable.getCoursesInSlot(d, slot)){
                        int j = matrix.getIndex(otherCourse.getID());

                        if(matrix.hasConflict(i, j)){
                            canBePlaced = false;
                            break;
                        }
                    }

                    if(canBePlaced){
                        timetable.addCourse(d, slot, course);
                        placed = true;

                        if(listener != null){
                            listener.coursePlaced(workerId, d, slot, course);
                            pause(delayMs);
                        }
                    }
                }
            }
            if(!placed){
                timetable.incrementcoursesWithoutSlots();
            }
        }
        return timetable;
    }

    private void pause(int delayMs){
        if(delayMs <= 0) return;

        try{
            Thread.sleep(delayMs);
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
        }
    }

    public List<Course> randomOrder(List<Course> courses){
        List<Course> ordered = new ArrayList<>(courses);

        Collections.shuffle(ordered);
        return ordered;
    }

    public List<Course> mostConflictFirst(List<Course> courses, ConflictMatrix matirx){
        List<Course> ordered = new ArrayList<>(courses);

        Map<String, Integer> degrees = new HashMap<>();

        for(int i = 0; i < courses.size(); i++){
            int degree = 0;

            for(int j = 0; j < courses.size(); j++){
                if(i != j && matirx.hasConflict(i, j)){
                    degree++;
                }
            }
            degrees.put(courses.get(i).getID(), degree);
        }
        ordered.sort((a, b) -> Integer.compare(degrees.get(b.getID()), degrees.get(a.getID())));

        return ordered;
    }
}