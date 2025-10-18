package com.ctpb.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TaskSubmitResponse {
    private String message;
    private String taskId;
}
