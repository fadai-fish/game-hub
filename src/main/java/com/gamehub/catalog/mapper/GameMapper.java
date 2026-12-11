/*
 * 游戏 Mapper GameMapper
 * 职责：MyBatis-Plus BaseMapper，提供 games 表查询与分页。
 */
package com.gamehub.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gamehub.catalog.entity.Game;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GameMapper extends BaseMapper<Game> {
}
