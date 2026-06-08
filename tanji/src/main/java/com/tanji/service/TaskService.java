package com.tanji.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tanji.dto.PublishTaskDTO;
import com.tanji.entity.Task;
import com.tanji.entity.TaskSubmission;
import com.tanji.entity.User;
import com.tanji.entity.UserTask;
import com.tanji.exception.BusinessException;
import com.tanji.mapper.TaskMapper;
import com.tanji.mapper.TaskSubmissionMapper;
import com.tanji.mapper.UserMapper;
import com.tanji.mapper.UserTaskMapper;
import com.tanji.util.PageResult;
import com.tanji.vo.SubmissionVO;
import com.tanji.vo.TaskStatusVO;
import com.tanji.vo.TaskVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskMapper taskMapper;
    private final UserTaskMapper userTaskMapper;
    private final TaskSubmissionMapper submissionMapper;
    private final UserMapper userMapper;

    /** 分页获取任务列表 */
    public PageResult<TaskVO> listTasks(String category, String city, int page, int pageSize) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
                .eq(Task::getStatus, 1)
                .eq(Task::getCity, city)
                .eq(!"all".equals(category), Task::getCategory, category)
                .orderByDesc(Task::getCreatedAt);

        Page<Task> pageRes = taskMapper.selectPage(new Page<>(page, pageSize), wrapper);

        List<TaskVO> list = pageRes.getRecords().stream().map(t -> {
            TaskVO vo = TaskVO.from(t);
            User publisher = userMapper.selectById(t.getPublisherId());
            if (publisher != null) vo.setPublisherNickname(publisher.getNickname());
            return vo;
        }).collect(Collectors.toList());

        PageResult<TaskVO> result = PageResult.of(list, pageRes.hasNext(), pageRes.getTotal());
        result.setTodayNewCount(taskMapper.countTodayNew(city));
        return result;
    }

    /** 获取任务详情 */
    public TaskVO getDetail(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null || task.getStatus() != 1) {
            throw new BusinessException("任务不存在或已下线");
        }
        TaskVO vo = TaskVO.from(task);
        User publisher = userMapper.selectById(task.getPublisherId());
        if (publisher != null) vo.setPublisherNickname(publisher.getNickname());
        return vo;
    }

    /** 发布任务（状态：待审核） */
    public void publishTask(PublishTaskDTO dto, User user) {
        Task task = new Task();
        task.setTitle(dto.getTitle());
        task.setDescription(dto.getDescription());
        task.setLocation(dto.getLocation());
        task.setAddress(dto.getAddress() != null ? dto.getAddress() : "");
        task.setLatitude(dto.getLatitude());
        task.setLongitude(dto.getLongitude());
        task.setDifficulty(dto.getDifficulty());
        task.setPoints(dto.getPoints());
        task.setPhysicalReward(dto.getPhysicalReward() != null ? dto.getPhysicalReward() : "");
        task.setCoverImage(dto.getCoverImage());
        task.setReferenceImages(dto.getReferenceImages());
        task.setPublisherId(user.getId());
        task.setStatus(0);   // 待审核
        task.setCategory(dto.getCategory());
        task.setCity(user.getCity());
        task.setDeadline(dto.getDeadline());
        task.setFinishCount(0);
        task.setMaxParticipants(0);
        task.setIsCommercial(0);
        task.setRejectReason("");
        taskMapper.insert(task);
    }

    /** 接受任务 */
    public void acceptTask(Long taskId, User user) {
        Task task = taskMapper.selectById(taskId);
        if (task == null || task.getStatus() != 1) {
            throw new BusinessException("任务不存在或已下线");
        }
        if (userTaskMapper.countByUserAndTask(user.getId(), taskId) > 0) {
            throw new BusinessException("你已接受过该任务");
        }
        UserTask ut = new UserTask();
        ut.setUserId(user.getId());
        ut.setTaskId(taskId);
        userTaskMapper.insert(ut);
    }

    /** 获取任务对当前用户的状态 */
    public TaskStatusVO getMyStatus(Long taskId, Long userId) {
        boolean accepted = userTaskMapper.countByUserAndTask(userId, taskId) > 0;
        TaskSubmission sub = submissionMapper.findByUserAndTask(userId, taskId);

        TaskStatusVO vo = new TaskStatusVO();
        vo.setAccepted(accepted);
        vo.setSubmission(sub != null ? SubmissionVO.from(sub) : null);
        return vo;
    }

    /** 我接受的任务列表 */
    public List<TaskVO> myAccepted(Long userId) {
        LambdaQueryWrapper<UserTask> wrapper = new LambdaQueryWrapper<UserTask>()
                .eq(UserTask::getUserId, userId)
                .orderByDesc(UserTask::getAcceptedAt);
        List<Long> taskIds = userTaskMapper.selectList(wrapper)
                .stream().map(UserTask::getTaskId).collect(Collectors.toList());
        if (taskIds.isEmpty()) return List.of();
        return taskMapper.selectBatchIds(taskIds).stream()
                .map(TaskVO::from).collect(Collectors.toList());
    }

    /** 我发布的任务列表 */
    public List<TaskVO> myPublished(Long userId) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
                .eq(Task::getPublisherId, userId)
                .orderByDesc(Task::getCreatedAt);
        return taskMapper.selectList(wrapper).stream()
                .map(TaskVO::from).collect(Collectors.toList());
    }
}
