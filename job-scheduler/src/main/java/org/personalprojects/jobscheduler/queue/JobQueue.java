package org.personalprojects.jobscheduler.queue;

import java.util.ArrayDeque;
import java.util.Queue;

public class JobQueue {
    private static Queue<Integer> runQueue = new ArrayDeque<>();

    private JobQueue(){
    }

    synchronized public static void enqueue(int runId){
        runQueue.add(runId);
    }

    synchronized public static int dequeue(){
        return runQueue.poll();
    }

    public static boolean isEmpty(){
        return runQueue.isEmpty();
    }

    public static int getSize(){
        return runQueue.size();
    }
}
