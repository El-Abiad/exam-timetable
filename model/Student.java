package model;

import java.util.ArrayList;
import java.util.List;

public class Student {
    private int ID;
    private List<Course> courses;

    public Student(int ID){
        this.ID = ID;
        this.courses = new ArrayList<>();
    }

    public void addCourse(Course course){
        courses.add(course);
    }

    public int getID(){
        return this.ID;
    }

    public List<Course> getCourses(){
        return this.courses;
    }
}
