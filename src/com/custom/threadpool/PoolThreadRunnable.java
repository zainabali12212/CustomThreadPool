package com.custom.threadpool;

// The Runnable interface must be imported
public class PoolThreadRunnable implements Runnable {

    // 1. Properties

    // The intermediate waiting queue from which this thread will pull tasks.
    private final BlockingQueue<Runnable> taskQueue;

    // A variable to determine if this thread should be stopped. Must be volatile to ensure visibility of changes by all threads.
    private volatile boolean isStopped    = false;

    // The actual thread that executes this code.
    private Thread thread = null;

    /**
     * Class constructor
     * @param queue The waiting queue containing the tasks
     */
    public PoolThreadRunnable(BlockingQueue<Runnable> queue) {
        this.taskQueue = queue;
    }

    // 2. The run() method

    @Override
    public void run() {
        // Store the current thread in the 'thread' variable
        this.thread = Thread.currentThread();

        // Continuous loop (Infinite Loop) as long as the thread is not stopped
        while (!isStopped()) {
            try {
                // Pull the task from the queue. This method will block the thread until a task is available (thanks to the wait() mechanism in BlockingQueue).
                Runnable runnable = (Runnable) taskQueue.dequeue();

                // Execute the pulled task
                runnable.run();

            } catch (InterruptedException e) {
                // This exception usually occurs when attempting to stop the thread (via Thread.interrupt())
                // If interrupted while waiting on the queue (wait), we check if a stop is requested
                if (isStopped()) {
                    System.out.println("Thread interrupted and stop requested. Shutting down thread: " + thread.getName());
                    // Exit the while loop, terminating the thread
                    return;
                }
            } catch (Exception e) {
                // Handle any other exceptions that might occur during task execution
                System.err.println("Unexpected error occurred while executing a task in thread: " + thread.getName() + " - Error: " + e.getMessage());
            }
        }

        System.out.println("Worker thread finished its work: " + thread.getName());
    }

    // 3. Stop and check methods

    // Method to safely stop the thread
    public synchronized void doStop() {
        isStopped = true;

        // The thread must be interrupted to stop it if it is currently blocked (Waiting) in the dequeue() method
        if (this.thread != null) {
            this.thread.interrupt();
        }
    }

    // Method to check the stop status
    public synchronized boolean isStopped() {
        return this.isStopped;
    }
}