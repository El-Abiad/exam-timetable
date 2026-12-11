package core;

import java.util.*;
import model.*;

public class Scheduler {

    public Timetable generate(List<Course> courses, ConflictMatrix matrix, int days, int slotsPerDay){
        Timetable timetable = new Timetable(days, slotsPerDay);

        Map<String, Integer> courseIdx = new HashMap<>();

        for(int i = 0; i < courses.size(); i++){
            courseIdx.put(courses.get(i).getID(), i);
        }

        for(Course course : courses){
            boolean placed = false;

            for(int d = 0; d < days && !placed; d++){
                for(int slot = 0; slot < slotsPerDay && !placed; slot++){
                    List<Course> currentSlot = timetable.getCoursesInSlot(d, slot);

                    boolean canBePlaced = true;

                    for(Course otherCourse : currentSlot){
                        int i = courseIdx.get(course.getID());
                        int j = courseIdx.get(otherCourse.getID());

                        if(matrix.hasConflict(i, j)){
                            canBePlaced = false;
                            break;
                        }
                    }

                    if(canBePlaced){
                        timetable.addCourse(d, slot, course);
                        placed = true;
                    }
                }
            }
            if(!placed){
                timetable.incrementcoursesWithoutSlots();
            }
        }
        return timetable;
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