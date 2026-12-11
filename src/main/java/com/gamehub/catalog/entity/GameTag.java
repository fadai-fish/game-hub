/*
 * 游戏-标签关联实体 GameTag
 * 职责：映射 game_tags 表（游戏与标签的多对多关联，联合唯一键防重）。
 */
package com.gamehub.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("game_tags")
public class GameTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long gameId;

    private Long tagId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public Long getTagId() {
        return tagId;
    }

    public void setTagId(Long tagId) {
        this.tagId = tagId;
    }
}
