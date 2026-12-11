/*
 * 用户 Mapper UserMapper
 * 职责：MyBatis-Plus BaseMapper，提供 users 表的基础增删改查。
 */
package com.gamehub.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gamehub.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
