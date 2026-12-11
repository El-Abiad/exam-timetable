package core;

import java.util.concurrent.Semaphore;

import model.*;

public class BestTimeTable {
    private Timetable best;
    private final Semaphore mutex = new Semaphore(1);

    public boolean updateIfBetter(Timetable candidate) throws InterruptedException{
        mutex.acquire();

        try{
            if(best == null || 
                candidate.getCoursesWithoutSlots() < best.getCoursesWithoutSlots() ||
                candidate.getCoursesWithoutSlots() == best.getCoursesWithoutSlots() &&
                candidate.getSlotsUsed() < best.getSlotsUsed()
                ){
                    best = candidate;
                    return  true;
            }
            return false;
        }finally{
            mutex.release();
        }
    }

    public Timetable getBest(){
        return best;
    }
}
