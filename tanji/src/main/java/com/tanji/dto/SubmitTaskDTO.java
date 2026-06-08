package com.tanji.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

// ===== 提交任务 =====
@Data
public class SubmitTaskDTO {
    @NotNull(message = "任务ID不能为空")
    private Long taskId;

    @NotEmpty(message = "至少上传一张凭证图片")
    @Size(max = 5, message = "最多上传5张图片")
    private List<String> photos;

    private String note;
    private BigDecimal latitude;
    private BigDecimal longitude;
}
