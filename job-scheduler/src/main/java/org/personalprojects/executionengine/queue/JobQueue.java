package org.personalprojects.executionengine.queue;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class JobQueue {
    private static final int MAX_SIZE = 10;

    private static final BlockingQueue<Integer> runQueue = new ArrayBlockingQueue<>(MAX_SIZE);

    private JobQueue(){
    }

    public static void enqueue(int runId){
        runQueue.add(runId);
    }

    public static int dequeue() throws InterruptedException {
        return runQueue.take();
    }

    public static boolean isEmpty(){
        return runQueue.isEmpty();
    }

    public static int getSize(){
        return runQueue.size();
    }
    public static boolean isFull(){
        return getRemainingCapacity() == 0;
    }
    public static int getRemainingCapacity(){
        return runQueue.remainingCapacity();
    }
}
