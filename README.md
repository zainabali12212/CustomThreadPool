# Custom Java Thread Pool Implementation

## Project Overview

This project implements a **custom Thread Pool** in Java, focusing on fundamental concurrency mechanisms without relying on the built-in `java.util.concurrent` package (such as `ThreadPoolExecutor` or `LinkedBlockingQueue`). The primary goal is to demonstrate a deep understanding of thread synchronization primitives, specifically using the **`wait()` and `notifyAll()`** methods, to manage resource access and thread lifecycle.

### Core Requirements Fulfilled:

* **Manual Synchronization:** The core blocking queue mechanism is built manually using Java synchronization constructs.
* **Thread Pool Structure:** Includes the main `ThreadPool` class, a `PoolThreadRunnable` worker thread, and a custom `BlockingQueue`.
* **Execution & Lifecycle Management:** Implements methods for submitting tasks (`execute`), waiting for completion (`waitUntilAllTaskFinished`), and controlled shutdown (`stop`).

---

## Project Structure and Components

The project is organized within the `com.custom.threadpool` package and consists of three main synchronized classes and one driver class:

| File Name | Description | Key Synchronization Mechanisms |
| :--- | :--- | :--- |
| **`BlockingQueue.java`** | **The Core Buffer:** A custom, bounded, and synchronized queue that holds `Runnable` tasks. | Uses `synchronized` methods, `wait()` when the queue is **full** (for the submitting thread), and `wait()` when the queue is **empty** (for the worker thread). |
| **`PoolThreadRunnable.java`** | **The Worker Thread:** Implements the `Runnable` interface. Contains an infinite loop to continuously `dequeue` and execute tasks. | Uses a `volatile boolean isStopped` flag for safe thread termination and handles `InterruptedException` during waiting. |
| **`ThreadPool.java`** | **The Manager:** Creates and manages the `BlockingQueue` and a fixed set of `PoolThreadRunnable` instances. | Implements `execute`, `stop`, and the `waitUntilAllTaskFinished` method, which uses `wait()` and `notifyAll()` to block the main thread until all submitted tasks are done. |
| **`Main.java`** | **Driver Class:** Used for testing. Initializes the pool, submits 50 test tasks, waits for completion, and initiates the final shutdown. | Demonstrates the usage and verifies the concurrent behavior of the pool. |

---

## Key Methods and Synchronization Logic

### BlockingQueue.java

* **`enqueue(E item)`:**
    * If the queue is **full**, the **submitting thread** calls **`wait()`**.
    * Calls **`notifyAll()`** to wake up **worker threads** when adding to an empty queue.
* **`dequeue()`:**
    * If the queue is **empty**, the **worker thread** calls **`wait()`**.
    * Calls **`notifyAll()`** to wake up **submitting threads** when space becomes available after removing an item.

### PoolThreadRunnable.java (The Worker)

* **Role in Concurrency:** Acts as the dedicated **Consumer** thread for the `BlockingQueue`.
* **Key Logic:**
    * Runs an infinite loop (`while (!isStopped())`) to continuously reuse the thread.
    * Calls **`taskQueue.dequeue()`**: This is the **blocking point** where the worker thread enters a **`wait()`** state (managed internally by `BlockingQueue`) if the queue is empty.
    * Uses the **`volatile isStopped`** flag to ensure the shutdown command from `ThreadPool.stop()` is immediately visible, allowing the thread to exit the execution loop safely.

### ThreadPool.java

* **`execute(Runnable runnable)`:** Wraps the submitted task to ensure `completedTasks` is incremented after execution, and then safely enqueues it.
* **`waitUntilAllTaskFinished(long timeoutNs)`:** Uses a synchronized `while` loop that checks the completion condition (`completedTasks < submittedTasks`) and calls **`wait(timeoutMs)`** to block the main thread until all tasks complete.
* **`stop()`:** Performs a **graceful shutdown** by:
    1. Setting `isStopped = true`.
    2. Calling `doStop()` on all worker runnables.
    3. Calling `thread.interrupt()` on all threads to break them out of any waiting state.
    4. Calling **`thread.join()`** on every actual `Thread` object to ensure the calling thread waits until all worker threads are completely terminated.

---

## Execution Instructions

1.  **Clone the Repository:** Clone this project to your local machine.
2.  **Open in IDE:** Open the `CustomThreadPool` project in IntelliJ IDEA.
3.  **Run Main:** Navigate to **`Main.java`** within the `com.custom.threadpool` package.
4.  **Execute:** Run the `main` method (e.g., by clicking the green run icon next to the method signature).

### Expected Output Behavior:

The console output should show **50 tasks** being executed concurrently by only **4 worker threads**. The program should successfully print the **`SUCCESS`** message after all tasks complete, followed by the safe shutdown messages from the `stop()` method.
