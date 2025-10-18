package com.ctpb.model;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Task {

    private String id;
    private String type;
    private String status;
    private String result;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;

    // Factory method to create a new Task
    public static Task create(String type) {
        return Task.builder()
                .id(UUID.randomUUID().toString())
                .type(type)
                .status("PENDING")
                .submittedAt(LocalDateTime.now())
                .build();
    }
}
