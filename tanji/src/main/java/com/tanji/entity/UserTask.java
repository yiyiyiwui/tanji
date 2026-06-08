package com.tanji.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user_task")
public class UserTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long taskId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime acceptedAt;
}