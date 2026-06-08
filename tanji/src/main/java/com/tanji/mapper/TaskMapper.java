package com.tanji.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tanji.entity.Task;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TaskMapper extends BaseMapper<Task> {

    @Select("SELECT COUNT(*) FROM task WHERE status = 1 AND city = #{city} AND DATE(created_at) = CURDATE() AND deleted = 0")
    int countTodayNew(String city);

    @Update("UPDATE task SET finish_count = finish_count + 1 WHERE id = #{id}")
    void incrementFinishCount(Long id);
}