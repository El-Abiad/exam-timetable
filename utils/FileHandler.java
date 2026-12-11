package utils;

import java.util.*;
import model.*;
import java.io.*;

public class FileHandler {
    public static void saveCourses(List<Course> courses, String path){
        try(BufferedWriter writer = new BufferedWriter(new FileWriter(path))){
            for(Course course : courses){
                writer.write(course.getID());
                writer.newLine();
            }
        }catch (IOException e){
            System.out.println("Error saving courses: " + e);
        }
    }

    public static void saveStudents(List<Student> students, String path){
        try(BufferedWriter writer = new BufferedWriter(new FileWriter(path))){
            for(Student student : students){
                writer.write(student.getID() + ":");

                List<Course> courses = student.getCourses();

                for(int i = 0; i < courses.size(); i++){
                    writer.write(courses.get(i).getID());
                    if(i < courses.size()-1){
                        writer.write(",");
                    }
                }
                writer.newLine();
            }
        }catch(IOException e){
             System.out.println("Error saving students: " + e);
        }
    }

    public static List<Course> loadCourses(String path){
        List<Course> courses = new ArrayList<>();

        try(BufferedReader reader = new BufferedReader(new FileReader(path))){
            String line;
            while((line = reader.readLine()) != null){
                if(!line.trim().isEmpty()){
                    courses.add(new Course(line.trim()));
                }
            }
        }catch(IOException e){
            System.out.println("Error loading courses: " + e);
        }

        return courses;
    }

    public static List<Student> loadStudents(String path, List<Course> courses){
        List<Student> students = new ArrayList<>();

        Map<String, Course> courseMap = new HashMap<>();

        for(Course course : courses){
            courseMap.put(course.getID(), course);
        }

        try(BufferedReader reader = new BufferedReader(new FileReader(path))){
            String line;

            while((line = reader.readLine()) != null){
                if(!line.trim().isEmpty()){
                    String[] parts = line.split(":", 2);

                    int studentID = Integer.parseInt(parts[0]);
                    Student student = new Student(studentID);

                    if(parts.length > 1 && !parts[1].trim().isEmpty()){
                        String[] courseIDs = parts[1].split(",");

                        for(String ID : courseIDs){
                            Course course = courseMap.get(ID.trim());

                            if(course != null){
                                student.addCourse(course);
                            }
                        }
                    }
                    students.add(student);
                }
            }
        }catch(IOException e){
            System.out.println("Error loading students: " + e);
        }
        return students;
    }
}