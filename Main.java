import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import model.*;
import utils.FileHandler;
import core.*;

public class Main{
    public static void main(String[] args) throws Exception{
        
        // these are hardcoded values and should be replaced by the ui inputs (El-Abiad)
        int numberOfCourses = 10;
        int numberOfStudents = 20;
        int days = 5;
        int slotsPerDay = 3;

        DataGenerator gen = new DataGenerator();
        List<Course> courses;
        List<Student> students;

        Path coursesPath = Path.of("data/courses.txt");
        Path studentsPath = Path.of("data/students.txt");


        if(Files.exists(coursesPath) && Files.exists(studentsPath)){
            courses = FileHandler.loadCourses("data/courses.txt");
            students = FileHandler.loadStudents("data/students.txt", courses);
        }else{
            courses = gen.generateCourses(numberOfCourses);
            students = gen.generateStudents(numberOfStudents, courses);

            FileHandler.saveCourses(courses, "data/courses.txt");
            FileHandler.saveStudents(students, "data/students.txt");
        }
        

        ConflictMatrix matrix = new ConflictMatrix(courses, students);
        BestTimeTable sharedBest = new BestTimeTable();
        Scheduler scheduler = new Scheduler();

        int threadCount = Runtime.getRuntime().availableProcessors();


        List<SchedulerWorker> workers = new ArrayList<>();

        for(int i = 0; i < threadCount; i++){
            List<Course> orderedCourses;

            if(i == 0){
                orderedCourses = new ArrayList<>(courses);
            }else if(i % 2 == 0){
                orderedCourses = scheduler.randomOrder(courses);
            }else{
                orderedCourses = scheduler.mostConflictFirst(courses, matrix);
            }

            SchedulerWorker worker = new SchedulerWorker(i+1, orderedCourses, matrix, 
                days, slotsPerDay, sharedBest);
            
            workers.add(worker);
        }





        // these are for testing purposes only remove them once you are done with the ui (El-Abiad)
        long startTime = System.currentTimeMillis();
        for(SchedulerWorker worker : workers){
            worker.start();
        }
        for(SchedulerWorker worker : workers){
            try{
                worker.join();
            }catch(InterruptedException e){
                Thread.currentThread().interrupt();
                return;
            }
        }
        long endTime = System.currentTimeMillis();
        Timetable best = sharedBest.getBest();
        System.out.println("\n=== BEST TIMETABLE ===");
        for(int d = 0; d < best.getDays(); d++){
            for(int s = 0; s < best.getSlotsPerDay(); s++){
                System.out.println("Day: " + d+1);
                System.out.println("Slot: " + s+1 + ": ");

                for(Course course : best.getCoursesInSlot(d, s)){
                    System.out.println(course.getID());
                }

                System.out.println();
            }
        }
        System.out.println("Courses without slots: " + best.getCoursesWithoutSlots());
        System.out.println("Slots used: " + best.getSlotsUsed());
        System.out.println("Time: " + (endTime-startTime));
    }
}