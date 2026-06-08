package com.tanji.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

// ===== 审核任务提交 =====
@Data
public class ReviewSubmissionDTO {
    @NotNull
    private Long submissionId;

    @NotNull
    private Boolean approved;

    private String rejectReason;
}
