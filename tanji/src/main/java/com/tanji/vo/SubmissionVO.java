package com.tanji.vo;

import com.tanji.entity.TaskSubmission;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class SubmissionVO {
    private Long id;
    private Integer status;
    private String statusLabel;
    private List<String> photos;
    private String note;
    private String rejectReason;
    private Integer pointsAwarded;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;

    // ===== 提交者（审核页用） =====
    private Long   submitterId;
    private String submitterNickname;
    private String submitterAvatar;

    // ===== 任务信息（审核列表用） =====
    private Long   taskId;
    private String taskTitle;
    private String taskCover;
    private Integer taskPoints;

    public static SubmissionVO from(TaskSubmission s) {
        SubmissionVO vo = new SubmissionVO();
        vo.setId(s.getId());
        vo.setStatus(s.getStatus());
        vo.setStatusLabel(switch (s.getStatus() == null ? -1 : s.getStatus()) {
            case 0  -> "pending";
            case 1  -> "approved";
            case 2  -> "rejected";
            default -> "unknown";
        });
        vo.setPhotos(s.getPhotos());
        vo.setNote(s.getNote());
        vo.setRejectReason(s.getRejectReason());
        vo.setPointsAwarded(s.getPointsAwarded());
        vo.setLatitude(s.getLatitude());
        vo.setLongitude(s.getLongitude());
        vo.setSubmittedAt(s.getSubmittedAt());
        vo.setReviewedAt(s.getReviewedAt());
        vo.setTaskId(s.getTaskId());
        return vo;
    }
}
