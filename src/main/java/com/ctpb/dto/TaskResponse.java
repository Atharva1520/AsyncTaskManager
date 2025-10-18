package com.ctpb.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TaskResponse {
    private String id;
    private String type;
    private String status;
    private String result;
}
