package com.systemdesign.lld.taskscheduler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

class TaskSchedulerService {

    private static volatile TaskSchedulerService instance;
    private static final Object instanceLock = new Object();

    private final PriorityQueue<ScheduledTask> taskQueue;
    private final Object queueLock;
    private final List<TaskExecutionObserver> observers;
    private Thread[] workers;
    private volatile boolean running;
    private final AtomicLong sequenceCounter;

    private TaskSchedulerService() {
        this.taskQueue = new PriorityQueue<>();
        this.queueLock = new Object();

        this.observers = new CopyOnWriteArrayList<>();
        this.running = false;
        this.sequenceCounter = new AtomicLong(0);
    }

    public static TaskSchedulerService getInstance() {

        if (instance == null) {
            synchronized (instanceLock) {

                if (instance == null) {
                    instance = new TaskSchedulerService();
                }
            }
        }
        return instance;
    }

    public void initialize(int workerCount) {
        if (workerCount <= 0) {
            throw new IllegalArgumentException("Worker count must be positive");
        }
        if (running) {
            throw new TaskSchedulerException("Scheduler is already running");
        }

        this.running = true;
        this.workers = new Thread[workerCount];
        for (int i = 0; i < workerCount; i++) {
            workers[i] = new Thread(this::runWorker, "Scheduler-Worker-" + i);

            workers[i].setDaemon(true);
            workers[i].start();
        }
        System.out.printf("Started %d worker threads%n", workerCount);
    }

    public String schedule(Task task, SchedulingStrategy strategy) {
        if (task == null || strategy == null) {
            throw new IllegalArgumentException("Task and strategy must not be null");
        }
        if (!running) {
            throw new TaskSchedulerException("Scheduler is not running");
        }

        ScheduledTask scheduledTask = new ScheduledTask(
            task, strategy, sequenceCounter.getAndIncrement());

        synchronized (queueLock) {
            taskQueue.add(scheduledTask);

            queueLock.notifyAll();
        }
        return scheduledTask.getId();
    }

    public boolean cancel(String taskId) {
        synchronized (queueLock) {

            Iterator<ScheduledTask> iterator = taskQueue.iterator();
            while (iterator.hasNext()) {
                ScheduledTask task = iterator.next();
                if (task.getId().equals(taskId)) {
                    task.setStatus(TaskStatus.CANCELLED);
                    iterator.remove();
                    return true;
                }
            }
        }

        return false;
    }

    public void addObserver(TaskExecutionObserver observer) {

        observers.add(observer);
    }

    public void shutdown() {
        running = false;

        synchronized (queueLock) {
            queueLock.notifyAll();
        }

        for (Thread worker : workers) {
            if (worker != null) {
                worker.interrupt();
            }
        }
        System.out.println("Scheduler shut down.");
    }

    private void runWorker() {
        while (running) {
            ScheduledTask task = null;

            synchronized (queueLock) {
                while (running) {

                    if (taskQueue.isEmpty()) {
                        try {

                            queueLock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        continue;
                    }

                    ScheduledTask next = taskQueue.peek();
                    long delayMs = Duration.between(LocalDateTime.now(),
                        next.getNextExecutionTime()).toMillis();

                    if (delayMs <= 0) {

                        task = taskQueue.poll();
                        break;
                    } else {

                        try {
                            queueLock.wait(delayMs);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }

                    }
                }
            }

            if (task != null && task.getStatus() != TaskStatus.CANCELLED) {
                executeTask(task);
            }
        }
    }

    private void executeTask(ScheduledTask scheduledTask) {
        scheduledTask.setStatus(TaskStatus.RUNNING);
        notifyObservers(scheduledTask, "started");

        try {
            scheduledTask.getTask().execute();
            scheduledTask.setStatus(TaskStatus.COMPLETED);
            notifyObservers(scheduledTask, "completed");
        } catch (Exception e) {

            scheduledTask.setStatus(TaskStatus.FAILED);
            notifyObserversFailed(scheduledTask, e);
        }

        scheduledTask.updateForNextExecution();
        if (scheduledTask.getNextExecutionTime() != null) {
            scheduledTask.setStatus(TaskStatus.SCHEDULED);
            synchronized (queueLock) {
                taskQueue.add(scheduledTask);

                queueLock.notifyAll();
            }
        }
    }

    private void notifyObservers(ScheduledTask task, String event) {
        for (TaskExecutionObserver observer : observers) {
            try {
                if ("started".equals(event)) observer.onTaskStarted(task);
                else if ("completed".equals(event)) observer.onTaskCompleted(task);
            } catch (Exception e) {

            }
        }
    }

    private void notifyObserversFailed(ScheduledTask task, Exception exception) {
        for (TaskExecutionObserver observer : observers) {
            try {
                observer.onTaskFailed(task, exception);
            } catch (Exception e) {

            }
        }
    }

    public static void resetInstance() {
        synchronized (instanceLock) {
            instance = null;
        }
    }
}
