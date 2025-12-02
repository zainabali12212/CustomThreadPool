package com.custom.threadpool;

import java.util.ArrayList;
import java.util.List;

public class ThreadPool {

    // 1. Properties

    // The intermediate waiting queue where tasks will be stored (which we created manually).
    private final BlockingQueue<Runnable> taskQueue;

    // The list of worker threads that execute the tasks.
    private final List<PoolThreadRunnable> runnables = new ArrayList<>();

    // The list of actual threads (Thread Objects) being run.
    private final List<Thread> threads = new ArrayList<>();

    // A flag to determine if the pool has been stopped (Shutdown).
    private volatile boolean isStopped = false;

    // A counter to store the number of tasks submitted to the pool. (For the waitUntilAllTaskFinished requirement)
    private volatile long submittedTasks = 0;

    // A counter to store the number of completed tasks. (For the waitUntilAllTaskFinished requirement)
    private volatile long completedTasks = 0;


    // 2. Constructor - To build the pool

    /**
     * ThreadPool constructor: Creates a specified number of worker threads.
     * @param noOfThreads The number of threads in the pool.
     * @param maxNoOfTasks The maximum capacity of the task queue.
     */
    public ThreadPool(int noOfThreads, int maxNoOfTasks) {

        // A. Initialize the waiting queue
        taskQueue = new BlockingQueue<>(maxNoOfTasks);

        // B. Create and initialize the worker runnables
        for (int i = 0; i < noOfThreads; i++) {
            PoolThreadRunnable poolThreadRunnable = new PoolThreadRunnable(taskQueue);
            runnables.add(poolThreadRunnable);
        }

        // C. Start the worker threads
        for (PoolThreadRunnable runnable : runnables) {
            Thread thread = new Thread(runnable, "WorkerThread-" + threads.size());
            threads.add(thread);
            thread.start(); // Start the thread, which calls run() in PoolThreadRunnable
        }
    }


    // 3. execute method - To submit a task for execution

    /**
     * Submits a Runnable task to the pool for execution.
     * @param runnable The task to be submitted.
     */
    public void execute(Runnable runnable) throws InterruptedException {

        // First, check the pool status.
        if (this.isStopped) {
            throw new IllegalStateException("ThreadPool is stopped");
        }

        // Increment the submitted tasks counter (must be a thread-safe operation).
        // (We use synchronized here to ensure that the completed tasks update does not happen concurrently)
        synchronized (this) {
            this.submittedTasks++;
        }

        // Add the task to the waiting queue.
        // This method will block the submitting thread if the queue is full.
        this.taskQueue.enqueue(wrapTask(runnable));
    }


    // Helper method: Wraps the original task by adding a completion counter.
    private Runnable wrapTask(Runnable task) {
        // This ensures that we increment the completed tasks counter after the end of each task.
        return () -> {
            try {
                task.run(); // Execute the original task
            } finally {
                // Increment the completed tasks counter
                incrementCompletedTasks();
            }
        };
    }

    private synchronized void incrementCompletedTasks() {
        this.completedTasks++;
        // If it's the last task, notify any thread waiting in waitUntilAllTaskFinished
        if (this.completedTasks == this.submittedTasks && this.submittedTasks > 0) {
            notifyAll();
        }
    }


    // 4. waitUntilAllTaskFinished method - Wait for tasks to finish

    /**
     * Waits until all submitted tasks are finished, or until a timeout expires.
     * @param timeoutNs The maximum waiting duration in nanoseconds.
     * @return true if all tasks finished, false if a timeout occurred.
     */
    public synchronized boolean waitUntilAllTaskFinished(long timeoutNs) {
        long startTime = System.nanoTime();
        long patience = timeoutNs;

        // The loop continues as long as the pool is not stopped and not all tasks are finished
        while (!this.isStopped && this.completedTasks < this.submittedTasks) {

            // Check the timeout in each iteration
            if (patience <= 0) {
                // Timeout occurred
                return false;
            }

            try {
                // Wait for a duration not exceeding the remaining patience. (Calculated in milliseconds)
                this.wait(patience / 1000000);

            } catch (InterruptedException e) {
                // If interrupted, re-check the completion status.
                // The interruption is ignored here, and conditions are checked again.
            }

            // Update the remaining time
            patience = timeoutNs - (System.nanoTime() - startTime);
        }

        // The loop finished: either all tasks are finished or the pool was stopped.
        return this.completedTasks >= this.submittedTasks;
    }


    // 5. stop method - Stop all threads

    /**
     * Stops all worker threads in the pool.
     */
    public synchronized void stop() {
        // 1. Set the stop flag to prevent accepting new tasks.
        this.isStopped = true;

        // 2. Stop every worker runnable.
        for (PoolThreadRunnable runnable : runnables) {
            runnable.doStop();
        }

        // 3. Interrupt all threads to ensure they exit the waiting state (wait/sleep).
        for (Thread thread : threads) {
            thread.interrupt();
        }

        // 4. Wait until all worker threads finish
        for (Thread thread : threads) {
            try {
                // Prevent the thread that called stop from proceeding until the worker thread terminates
                thread.join();
            } catch (InterruptedException e) {
                // Handle the InterruptedException during the join wait
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println("ThreadPool has been fully stopped and all workers have terminated.");
    }

    /**
     * Method to check if the pool is stopped.
     */
    public synchronized boolean isStopped() {
        return this.isStopped;
    }
}