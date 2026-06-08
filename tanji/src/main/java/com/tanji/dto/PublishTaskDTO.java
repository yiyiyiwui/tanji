package com.tanji.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PublishTaskDTO {
    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题最多100字")
    private String title;

    @NotBlank(message = "描述不能为空")
    @Size(max = 2000, message = "描述最多2000字")
    private String description;

    @NotBlank(message = "地点名称不能为空")
    private String location;

    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @Min(value = 1, message = "难度最小1")
    @Max(value = 3, message = "难度最大3")
    private Integer difficulty = 1;

    @Min(value = 10, message = "积分最少10")
    @Max(value = 500, message = "积分最多500")
    private Integer points = 100;

    private String physicalReward;

    @NotBlank(message = "封面图不能为空")
    private String coverImage;

    @NotEmpty(message = "至少上传一张参考图")
    @Size(max = 5, message = "参考图最多5张")
    private List<String> referenceImages;

    @NotBlank(message = "分类不能为空")
    private String category;

    private LocalDateTime deadline;
}