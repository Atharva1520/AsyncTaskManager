package com.ctpb.controller;

import com.ctpb.dto.TaskResponse;
import com.ctpb.dto.TaskSubmitResponse;
import com.ctpb.model.Task;
import com.ctpb.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // ----------------------------
    // Submit single task
    // ----------------------------
    @PostMapping
    public ResponseEntity<TaskSubmitResponse> submitTask(@RequestParam String type) {
        Task task = Task.create(type);
        taskService.submitTask(task);

        TaskSubmitResponse response = TaskSubmitResponse.builder()
                .message("Task submitted successfully")
                .taskId(task.getId())
                .build();
        return ResponseEntity.ok(response);
    }

    // ----------------------------
    // Get task status
    // ----------------------------
    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskStatus(@PathVariable String id) {
        Task task = taskService.getTask(id);
        if (task == null) return ResponseEntity.notFound().build();

        TaskResponse response = TaskResponse.builder()
                .id(task.getId())
                .type(task.getType())
                .status(task.getStatus())
                .result(task.getResult())
                .build();

        return ResponseEntity.ok(response);
    }

    // ----------------------------
    // Submit batch tasks
    // ----------------------------
    @PostMapping("/batch")
    public ResponseEntity<List<TaskSubmitResponse>> submitTaskBatch(@RequestParam String types) {
        List<String> typeList = Arrays.asList(types.split(","));
        CompletableFuture<List<Task>> future = taskService.submitTaskBatch(typeList);

        // Return list of task IDs immediately
        List<TaskSubmitResponse> responses = typeList.stream()
                .map(type -> TaskSubmitResponse.builder()
                        .message("Task submitted in batch")
                        .taskId(Task.create(type).getId())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(responses);
    }

    // ----------------------------
    // Submit dependent task
    // ----------------------------
    @PostMapping("/dependent")
    public ResponseEntity<TaskSubmitResponse> submitDependentTask(
            @RequestParam String type,
            @RequestParam String dependencyResult
    ) {
        Task task = Task.create(type);
        taskService.submitDependentTask(task, dependencyResult);

        TaskSubmitResponse response = TaskSubmitResponse.builder()
                .message("Dependent task submitted")
                .taskId(task.getId())
                .build();

        return ResponseEntity.ok(response);
    }

    // ----------------------------
    // Submit task with limited resource
    // ----------------------------
    @PostMapping("/resource")
    public ResponseEntity<TaskSubmitResponse> submitTaskWithResource(@RequestParam String type) {
        Task task = Task.create(type);
        taskService.submitTaskWithResource(task);

        TaskSubmitResponse response = TaskSubmitResponse.builder()
                .message("Task with limited resource submitted")
                .taskId(task.getId())
                .build();

        return ResponseEntity.ok(response);
    }

    // ----------------------------
    // Get metrics
    // ----------------------------
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Integer>> getMetrics() {
        Map<String, Integer> metrics = Map.of(
                "runningTasks", taskService.getRunningTasks(),
                "completedTasks", taskService.getCompletedTasks(),
                "failedTasks", taskService.getFailedTasks()
        );
        return ResponseEntity.ok(metrics);
    }
}
