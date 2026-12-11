/*
 * 游戏-标签关联 Mapper GameTagMapper
 * 职责：MyBatis-Plus BaseMapper，批量查询游戏对应的标签关联。
 */
package com.gamehub.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gamehub.catalog.entity.GameTag;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GameTagMapper extends BaseMapper<GameTag> {
}
