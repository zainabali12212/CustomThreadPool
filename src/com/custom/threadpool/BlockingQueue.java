package com.custom.threadpool;

import java.util.LinkedList;
import java.util.List;

public class BlockingQueue<E> {

    // List to store elements in the queue (the buffer)
    private final List<E> queue = new LinkedList<>();

    // The maximum queue capacity
    private final int capacity;

    /**
     * Class constructor
     * @param capacity The maximum capacity of the queue
     */
    public BlockingQueue(int capacity) {
        this.capacity = capacity;
    }

    /**
     * Method to add an element to the end of the queue.
     * This method is synchronized and uses wait() if the queue is full.
     * @param item The element to be added (the Runnable task)
     */
    public synchronized void enqueue(E item) throws InterruptedException {
        // If the queue is full, make the current thread wait
        while (this.queue.size() == this.capacity) {
            wait(); // Wait until a space becomes available (released by the dequeue method)
        }

        // If the queue was empty before adding, any thread waiting for a task must be notified
        if (this.queue.size() == 0) {
            notifyAll(); // Notify PoolThreadRunnable threads that might be in a wait() state inside dequeue
        }

        this.queue.add(item);
    }

    /**
     * Method to pull an element from the beginning of the queue.
     * This method is synchronized and uses wait() if the queue is empty.
     * @return The pulled element
     */
    public synchronized E dequeue() throws InterruptedException {
        // If the queue is empty, make the current thread wait
        while (this.queue.size() == 0) {
            wait(); // Wait until a task is added (notified by the enqueue method)
        }

        // If the queue was full before pulling, any thread waiting for an empty space must be notified
        if (this.queue.size() == this.capacity) {
            notifyAll(); // Notify enqueue threads that might be in a wait() state
        }

        return this.queue.remove(0);
    }

    /**
     * Method to get the size of the queue
     */
    public synchronized int size() {
        return this.queue.size();
    }
}