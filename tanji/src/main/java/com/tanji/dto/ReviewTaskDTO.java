package com.tanji.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

// ===== 审核任务发布 =====
@Data
public class ReviewTaskDTO {
    @NotNull
    private Long taskId;

    @NotNull
    private Boolean approved;

    private String rejectReason;
}
