package com.ctpb.service;

import com.ctpb.model.Task;
import com.ctpb.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final Logger logger = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;

    @Qualifier("taskExecutor")
    private final Executor executor;

    private final Lock lock = new ReentrantLock();
    private final Random random = new Random();
    private final Semaphore resourceSemaphore = new Semaphore(3);

    // ----------------------------
    // Metrics counters
    // ----------------------------
    private final AtomicInteger runningTasks = new AtomicInteger(0);
    private final AtomicInteger completedTasks = new AtomicInteger(0);
    private final AtomicInteger failedTasks = new AtomicInteger(0);

    // ----------------------------
    // Submit a single task
    // ----------------------------
    @Async("taskExecutor")
    public CompletableFuture<Task> submitTask(Task task) {
        runningTasks.incrementAndGet();
        logger.info("Submitting task {} of type {} on thread {}. Running tasks: {}",
                task.getId(), task.getType(), Thread.currentThread().getName(), runningTasks.get());

        task.setStatus("RUNNING");
        taskRepository.save(task);

        return CompletableFuture.supplyAsync(() -> {
            try {
                int workTime = 1000 + random.nextInt(2000);
                logger.info("Task {} started processing for {} ms", task.getId(), workTime);
                Thread.sleep(workTime);

                lock.lock();
                try {
                    task.setStatus("COMPLETED");
                    task.setResult("Task processed in " + workTime + "ms");
                    taskRepository.save(task);
                    completedTasks.incrementAndGet();
                    logger.info("Task {} completed. Completed tasks: {}", task.getId(), completedTasks.get());
                } finally {
                    lock.unlock();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                lock.lock();
                try {
                    task.setStatus("FAILED");
                    task.setResult(e.getMessage());
                    taskRepository.save(task);
                    failedTasks.incrementAndGet();
                    logger.error("Task {} failed. Failed tasks: {}", task.getId(), failedTasks.get());
                } finally {
                    lock.unlock();
                }
            } finally {
                runningTasks.decrementAndGet();
            }
            return task;
        }, executor);
    }

    // ----------------------------
    // Batch submission with CountDownLatch
    // ----------------------------
    public CompletableFuture<List<Task>> submitTaskBatch(List<String> types) {
        logger.info("Submitting batch tasks: {}", types);
        CountDownLatch latch = new CountDownLatch(types.size());

        List<CompletableFuture<Task>> futures = types.stream()
                .map(type -> {
                    Task task = Task.create(type);
                    CompletableFuture<Task> future = submitTask(task)
                            .whenComplete((t, ex) -> {
                                latch.countDown();
                                logger.info("Latch decreased for task {}. Remaining: {}", t.getId(), latch.getCount());
                            });
                    return future;
                })
                .collect(Collectors.toList());

        return CompletableFuture.supplyAsync(() -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Batch waiting interrupted: {}", e.getMessage());
            }
            return futures.stream().map(CompletableFuture::join).collect(Collectors.toList());
        }, executor);
    }

    // ----------------------------
    // Dependent task (CompletableFuture chaining)
    // ----------------------------
    public CompletableFuture<Task> submitDependentTask(Task task, String dependencyResult) {
        logger.info("Submitting dependent task {} with dependency {}", task.getId(), dependencyResult);
        return submitTask(task)
                .thenApplyAsync(t -> {
                    lock.lock();
                    try {
                        t.setResult(t.getResult() + " | Dependent on: " + dependencyResult);
                        t.setStatus("COMPLETED");
                        taskRepository.save(t);
                        logger.info("Dependent task {} updated with dependency result", t.getId());
                    } finally {
                        lock.unlock();
                    }
                    return t;
                }, executor);
    }

    // ----------------------------
    // Task with limited resource (Semaphore)
    // ----------------------------
    @Async("taskExecutor")
    public CompletableFuture<Task> submitTaskWithResource(Task task) {
        logger.info("Submitting task {} requiring limited resource", task.getId());
        return CompletableFuture.supplyAsync(() -> {
            try {
                resourceSemaphore.acquire();
                logger.info("Task {} acquired resource", task.getId());

                task.setStatus("RUNNING");
                taskRepository.save(task);

                int workTime = 1000 + random.nextInt(2000);
                Thread.sleep(workTime);

                lock.lock();
                try {
                    task.setStatus("COMPLETED");
                    task.setResult("Processed using limited resource in " + workTime + "ms");
                    taskRepository.save(task);
                    completedTasks.incrementAndGet();
                    logger.info("Task {} completed using limited resource", task.getId());
                } finally {
                    lock.unlock();
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                lock.lock();
                try {
                    task.setStatus("FAILED");
                    task.setResult(e.getMessage());
                    taskRepository.save(task);
                    failedTasks.incrementAndGet();
                    logger.error("Task {} failed while using limited resource: {}", task.getId(), e.getMessage());
                } finally {
                    lock.unlock();
                }
            } finally {
                resourceSemaphore.release();
                logger.info("Task {} released resource", task.getId());
            }
            return task;
        }, executor);
    }

    // ----------------------------
    // Get a task by ID
    // ----------------------------
    public Task getTask(String id) {
        return taskRepository.findById(id);
    }

    // ----------------------------
    // Metrics getters
    // ----------------------------
    public int getRunningTasks() { return runningTasks.get(); }
    public int getCompletedTasks() { return completedTasks.get(); }
    public int getFailedTasks() { return failedTasks.get(); }
}
