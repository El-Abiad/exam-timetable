package core;

import java.util.*;
import model.*;


public class ConflictMatrix {
    private int[][] matrix;
    private Map<String, Integer> courseIdx;

    public ConflictMatrix(List<Course> courses, List<Student> students){
        int n = courses.size();
        this.matrix = new int[n][n];
        this.courseIdx = new HashMap<>();

        for(int i = 0; i < n; i++){
            courseIdx.put(courses.get(i).getID(), i);
        }

        for(Student student : students){
            List<Course> registered = student.getCourses();

            for(int i = 0; i < registered.size(); i++){
                Integer idx1 = courseIdx.get(registered.get(i).getID());

                if(idx1 == null)continue;

                matrix[idx1][idx1]++;

                for(int j = i+1; j < registered.size(); j++){
                    Integer idx2 = courseIdx.get(registered.get(j).getID());

                    if(idx2 == null) continue;

                    matrix[idx1][idx2]++;
                    matrix[idx2][idx1]++;
                }
            }
        }
    }

    public int[][] getMatrix() {
        return this.matrix;
    }

    public boolean hasConflict(int i, int j){
        return this.matrix[i][j] > 0;
    }

    public int getConflictCount(int i, int j){
        return this.matrix[i][j];
    }

    public int getIndex(String courseID){
        return this.courseIdx.get(courseID);
    }
}
