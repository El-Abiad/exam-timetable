package model;

import java.util.*;

public class Timetable {
    private List<List<Course>> slots;
    private int days;
    private int slotsPerDay;
    private int coursesWithoutSlots;
    private int slotsUsed;

    public Timetable(int days, int slotsPerDay){
        this.days = days;
        this.slotsPerDay = slotsPerDay;
        this.slots = new ArrayList<>();
        for(int i = 0; i < days * slotsPerDay; i++){
            slots.add(new ArrayList<>());
        }
        this.coursesWithoutSlots = 0;
        this.slotsUsed = 0;
    }
    
    public void addCourse(int day, int slot, Course course){
        List<Course> currentSlot = slots.get(day * slotsPerDay + slot);

        if(currentSlot.isEmpty()){
            slotsUsed++;
        }

        currentSlot.add(course);
    }

    public List<Course> getCoursesInSlot(int day, int slot){
        return slots.get(day * slotsPerDay + slot);
    }

    public int getDays(){
        return this.days;
    }

    public int getSlotsPerDay(){
        return this.slotsPerDay;
    }

    public int getCoursesWithoutSlots(){
        return this.coursesWithoutSlots;
    }

    public int getSlotsUsed(){
        return this.slotsUsed;
    }


    public void incrementcoursesWithoutSlots(){
        coursesWithoutSlots++;
    }
}