/*
 * 标签 Mapper TagMapper
 * 职责：MyBatis-Plus BaseMapper，提供 tags 表查询。
 */
package com.gamehub.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gamehub.catalog.entity.Tag;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {
}
