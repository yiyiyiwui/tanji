package com.tanji.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String openId;
    private String nickname;
    private String avatarUrl;
    private String city;
    private Integer totalPoints;
    private Integer availablePoints;
    private Integer finishedTasks;
    private String level;

    /** 0=封禁 1=正常 */
    private Integer status;

    @Version
    private Integer version;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}