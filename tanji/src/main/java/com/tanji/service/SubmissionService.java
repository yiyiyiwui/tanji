package com.tanji.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tanji.dto.ReviewSubmissionDTO;
import com.tanji.dto.SubmitTaskDTO;
import com.tanji.entity.PointsLog;
import com.tanji.entity.Task;
import com.tanji.entity.TaskSubmission;
import com.tanji.entity.User;
import com.tanji.exception.BusinessException;
import com.tanji.mapper.PointsLogMapper;
import com.tanji.mapper.TaskMapper;
import com.tanji.mapper.TaskSubmissionMapper;
import com.tanji.mapper.UserMapper;
import com.tanji.vo.SubmissionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final TaskSubmissionMapper submissionMapper;
    private final TaskMapper taskMapper;
    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;
    private final UserService userService;

    /** 提交任务完成凭证 */
    public void submit(SubmitTaskDTO dto, User user) {
        Task task = taskMapper.selectById(dto.getTaskId());
        if (task == null || task.getStatus() != 1) {
            throw new BusinessException("任务不存在或已下线");
        }
        if (task.getPublisherId().equals(user.getId())) {
            throw new BusinessException("不能提交自己发布的任务");
        }
        if (submissionMapper.findByUserAndTask(user.getId(), dto.getTaskId()) != null) {
            throw new BusinessException("你已提交过该任务，请勿重复提交");
        }
        if (dto.getLatitude() != null && task.getLatitude() != null) {
            double dist = distance(
                    dto.getLatitude().doubleValue(), dto.getLongitude().doubleValue(),
                    task.getLatitude().doubleValue(), task.getLongitude().doubleValue());
            if (dist > 10000) {
                throw new BusinessException(
                        String.format("当前位置距任务地点约 %.0f 公里，请确认你在任务地点附近", dist / 1000));
            }
        }

        TaskSubmission sub = new TaskSubmission();
        sub.setTaskId(dto.getTaskId());
        sub.setUserId(user.getId());
        sub.setPhotos(dto.getPhotos());
        sub.setNote(dto.getNote() != null ? dto.getNote() : "");
        sub.setLatitude(dto.getLatitude());
        sub.setLongitude(dto.getLongitude());
        sub.setStatus(0);
        sub.setPointsAwarded(0);
        sub.setRejectReason("");
        submissionMapper.insert(sub);
    }

    /**
     * 审核任务提交。仅任务发布者可审核自己任务下的提交。
     */
    @Transactional
    public void review(ReviewSubmissionDTO dto, Long reviewerId) {
        TaskSubmission sub = submissionMapper.selectById(dto.getSubmissionId());
        if (sub == null) throw new BusinessException("提交记录不存在");
        if (sub.getStatus() != 0) throw new BusinessException("该记录已审核，无需重复操作");

        Task task = taskMapper.selectById(sub.getTaskId());
        if (task == null) throw new BusinessException("任务不存在");
        if (!task.getPublisherId().equals(reviewerId)) {
            throw new BusinessException("无权限审核：只有任务发布者本人可以审核");
        }

        sub.setReviewedBy(reviewerId);
        sub.setReviewedAt(LocalDateTime.now());

        if (Boolean.TRUE.equals(dto.getApproved())) {
            int pts = task.getPoints();
            sub.setStatus(1);
            sub.setPointsAwarded(pts);
            submissionMapper.updateById(sub);

            // 原子结算（乐观锁内置）
            userService.awardCompletion(sub.getUserId(), pts);

            PointsLog plog = new PointsLog();
            plog.setUserId(sub.getUserId());
            plog.setPoints(pts);
            plog.setType("task_complete");
            plog.setRelatedId(task.getId());
            plog.setRemark("完成任务：" + task.getTitle());
            pointsLogMapper.insert(plog);

            taskMapper.incrementFinishCount(task.getId());

        } else {
            sub.setStatus(2);
            sub.setRejectReason(dto.getRejectReason() != null ? dto.getRejectReason() : "图片不清晰或与任务不符");
            submissionMapper.updateById(sub);
        }
    }

    /** 我（发布者）所有任务下的待审核列表，含提交者信息 */
    public List<SubmissionVO> myPendingList(Long publisherId) {
        // 先找出我发布的全部任务 id
        LambdaQueryWrapper<Task> tw = new LambdaQueryWrapper<Task>()
                .eq(Task::getPublisherId, publisherId)
                .select(Task::getId, Task::getTitle, Task::getCoverImage, Task::getPoints);
        List<Task> myTasks = taskMapper.selectList(tw);
        if (myTasks.isEmpty()) return List.of();
        Map<Long, Task> taskMap = myTasks.stream().collect(Collectors.toMap(Task::getId, t -> t));

        LambdaQueryWrapper<TaskSubmission> sw = new LambdaQueryWrapper<TaskSubmission>()
                .in(TaskSubmission::getTaskId, taskMap.keySet())
                .eq(TaskSubmission::getStatus, 0)
                .orderByAsc(TaskSubmission::getSubmittedAt);
        List<TaskSubmission> subs = submissionMapper.selectList(sw);
        return enrichSubmissions(subs, taskMap);
    }

    /** 某任务下所有提交（仅任务发布者可看） */
    public List<SubmissionVO> listByTask(Long taskId, Long currentUserId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException("任务不存在");
        if (!task.getPublisherId().equals(currentUserId)) {
            throw new BusinessException("无权限查看");
        }
        LambdaQueryWrapper<TaskSubmission> w = new LambdaQueryWrapper<TaskSubmission>()
                .eq(TaskSubmission::getTaskId, taskId)
                .orderByAsc(TaskSubmission::getStatus)
                .orderByDesc(TaskSubmission::getSubmittedAt);
        List<TaskSubmission> subs = submissionMapper.selectList(w);
        Map<Long, Task> taskMap = Map.of(task.getId(), task);
        return enrichSubmissions(subs, taskMap);
    }

    /** 待审核数量（角标） */
    public int countMyPending(Long publisherId) {
        return submissionMapper.countMyPending(publisherId);
    }

    private List<SubmissionVO> enrichSubmissions(List<TaskSubmission> subs, Map<Long, Task> taskMap) {
        if (subs.isEmpty()) return List.of();
        Set<Long> userIds = subs.stream().map(TaskSubmission::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds)
                .stream().collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Task> tm = new HashMap<>(taskMap);
        return subs.stream().map(s -> {
            SubmissionVO vo = SubmissionVO.from(s);
            User u = userMap.get(s.getUserId());
            if (u != null) {
                vo.setSubmitterId(u.getId());
                vo.setSubmitterNickname(u.getNickname());
                vo.setSubmitterAvatar(u.getAvatarUrl());
            }
            Task t = tm.get(s.getTaskId());
            if (t != null) {
                vo.setTaskId(t.getId());
                vo.setTaskTitle(t.getTitle());
                vo.setTaskCover(t.getCoverImage());
                vo.setTaskPoints(t.getPoints());
            }
            return vo;
        }).collect(Collectors.toList());
    }

    private double distance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
