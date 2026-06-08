package com.tanji.vo;

import com.tanji.entity.Task;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class TaskVO {
    private Long id;
    private String title;
    private String description;
    private String location;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Integer difficulty;
    private String difficultyLabel;
    private Integer points;
    private String physicalReward;
    private Boolean hasPhysicalReward;
    private String coverImage;
    private List<String> referenceImages;
    private Long publisherId;
    private String publisherNickname;
    private Integer status;
    private String category;
    private String city;
    private LocalDateTime deadline;
    private Integer finishCount;
    private Integer isCommercial;

    public static TaskVO from(Task t) {
        TaskVO vo = new TaskVO();
        vo.setId(t.getId());
        vo.setTitle(t.getTitle());
        vo.setDescription(t.getDescription());
        vo.setLocation(t.getLocation());
        vo.setAddress(t.getAddress());
        vo.setLatitude(t.getLatitude());
        vo.setLongitude(t.getLongitude());
        vo.setDifficulty(t.getDifficulty());
        vo.setDifficultyLabel(switch (t.getDifficulty()) {
            case 1  -> "简单";
            case 2  -> "中等";
            case 3  -> "困难";
            default -> "未知";
        });
        vo.setPoints(t.getPoints());
        vo.setPhysicalReward(t.getPhysicalReward());
        vo.setHasPhysicalReward(t.getPhysicalReward() != null && !t.getPhysicalReward().isBlank());
        vo.setCoverImage(t.getCoverImage());
        vo.setReferenceImages(t.getReferenceImages());
        vo.setPublisherId(t.getPublisherId());
        vo.setStatus(t.getStatus());
        vo.setCategory(t.getCategory());
        vo.setCity(t.getCity());
        vo.setDeadline(t.getDeadline());
        vo.setFinishCount(t.getFinishCount());
        vo.setIsCommercial(t.getIsCommercial());
        return vo;
    }
}
