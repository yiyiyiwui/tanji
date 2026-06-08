package com.tanji.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tanji.entity.TaskSubmission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TaskSubmissionMapper extends BaseMapper<TaskSubmission> {

    @Select("SELECT * FROM task_submission WHERE user_id = #{userId} AND task_id = #{taskId} LIMIT 1")
    TaskSubmission findByUserAndTask(Long userId, Long taskId);

    @Select("SELECT COUNT(*) FROM task_submission WHERE status = 0")
    int countPending();

    /** 我发布的任务下，待我审核的提交数 */
    @Select("SELECT COUNT(*) FROM task_submission s " +
            "JOIN task t ON t.id = s.task_id AND t.deleted = 0 " +
            "WHERE t.publisher_id = #{publisherId} AND s.status = 0")
    int countMyPending(Long publisherId);
}