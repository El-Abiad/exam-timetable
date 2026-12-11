package core;

import java.util.*;
import model.*;

public class DataGenerator {
    private static final String[] coursePref = {"CS", "AI", "IS", "IT"};
    private static final Random random = new Random();



    public List<Course> generateCourses(int numberOfCourses){
        List<Course> courses = new ArrayList<>();
        Set<String> usedIDs = new HashSet<>();
        while(courses.size() < numberOfCourses){
            String prefix = coursePref[random.nextInt(coursePref.length)];
            String ID = prefix + String.format("%03d", random.nextInt(1000));

            if(usedIDs.add(ID)){
                courses.add(new Course(ID));
            }
        }
        return courses;

    }

    public List<Student> generateStudents(int numberOfStudents, List<Course> courses){
        List<Student> students = new ArrayList<>();
        
        for(int i = 1; i <= numberOfStudents; i++){
            Student student = new Student(i);

            if(!courses.isEmpty()){
                int numberOfRegistrations = random.nextInt(courses.size()) + 1;

                Set<Integer> registered = new HashSet<>();

                while(registered.size() < numberOfRegistrations){
                    int idx = random.nextInt(courses.size());

                    if(registered.add(idx)){
                        student.addCourse(courses.get(idx));
                    }
                }
            }
            students.add(student);
        }

        return students;
    }
}