package com.ctpb.repository;

import com.ctpb.model.Task;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class TaskRepository {

    // Thread-safe in-memory storage
    private final Map<String, Task> taskStore = new ConcurrentHashMap<>();

    public Task save(Task task) {
        taskStore.put(task.getId(), task);
        return task;
    }

    public Task findById(String id) {
        return taskStore.get(id);
    }

    public Map<String, Task> findAll() {
        return taskStore;
    }

    public void delete(String id) {
        taskStore.remove(id);
    }
}
