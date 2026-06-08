package com.tanji.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.tanji.util.JsonListTypeHandler;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "task", autoResultMap = true)
public class Task {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String description;
    private String location;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;

    /** 1简单 2中等 3困难 */
    private Integer difficulty;

    private Integer points;
    private String physicalReward;
    private String coverImage;

    @TableField(typeHandler = JsonListTypeHandler.class)
    private List<String> referenceImages;

    private Long publisherId;

    /** 0待审核 1上线 2下线 3拒绝 */
    private Integer status;

    private String category;
    private String city;
    private LocalDateTime deadline;
    private Integer finishCount;
    private Integer maxParticipants;
    private Integer isCommercial;
    private String rejectReason;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}