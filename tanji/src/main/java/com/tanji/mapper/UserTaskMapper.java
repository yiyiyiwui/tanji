package com.tanji.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tanji.entity.UserTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserTaskMapper extends BaseMapper<UserTask> {

    @Select("SELECT COUNT(*) FROM user_task WHERE user_id = #{userId} AND task_id = #{taskId}")
    int countByUserAndTask(Long userId, Long taskId);
}