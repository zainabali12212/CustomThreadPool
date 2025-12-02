package com.custom.threadpool;

public class Main {

    public static void main(String[] args) {

        // 1. Thread Pool settings

        // Number of worker threads (e.g., 4 threads)
        int numThreads = 4;
        // Maximum capacity of the task queue (e.g., 100 tasks)
        int maxQueueCapacity = 100;
        // Number of tasks to be submitted
        int numTasks = 50;

        // Create the thread pool
        ThreadPool threadPool = new ThreadPool(numThreads, maxQueueCapacity);
        System.out.println("ThreadPool created with " + numThreads + " workers and queue size " + maxQueueCapacity);


        // 2. Submitting tasks to the pool (execute)

        for (int i = 1; i <= numTasks; i++) {
            final int taskId = i;

            // Define the task (Runnable)
            Runnable task = () -> {
                // Simulate a long-running operation
                System.out.println("Task ID " + taskId + " started by thread: " + Thread.currentThread().getName());
                try {
                    // The thread sleeps for a short duration
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                System.out.println("Task ID " + taskId + " finished.");
            };

            try {
                // Submit the task
                threadPool.execute(task);
            } catch (InterruptedException e) {
                System.err.println("Error while executing task " + taskId + ": " + e.getMessage());
            }
        }

        System.out.println("\n--- All tasks submitted. Waiting for completion... ---");


        // 3. Wait until all tasks are finished (waitUntilAllTaskFinished)

        // A time limit of 5 seconds for waiting
        long timeoutNs = 5 * 1_000_000_000L;

        boolean finished = threadPool.waitUntilAllTaskFinished(timeoutNs);

        if (finished) {
            System.out.println("\n*** SUCCESS: All " + numTasks + " tasks finished successfully! ***");
        } else {
            System.out.println("\n*** TIMEOUT: Not all tasks finished within the timeout limit. ***");
        }


        // 4. Stop the pool (stop)

        System.out.println("\nShutting down ThreadPool...");
        threadPool.stop();

        // End point
        System.out.println("Main method finished.");
    }
}