package com.tanji.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.tanji.util.JsonListTypeHandler;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "task_submission", autoResultMap = true)
public class TaskSubmission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;
    private Long userId;

    @TableField(typeHandler = JsonListTypeHandler.class)
    private List<String> photos;

    private String note;
    private BigDecimal latitude;
    private BigDecimal longitude;

    /** 0待审核 1通过 2拒绝 */
    private Integer status;

    private Integer pointsAwarded;
    private String rejectReason;
    private Long reviewedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime submittedAt;

    private LocalDateTime reviewedAt;
}