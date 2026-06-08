package com.tanji.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tanji.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM user WHERE open_id = #{openId} AND deleted = 0 LIMIT 1")
    User findByOpenId(String openId);
}