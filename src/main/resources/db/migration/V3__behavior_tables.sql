-- GameHub 第二阶段：用户行为表（收藏、评分、累计游玩时长）
-- V3 是迁移版本号；Flyway 会在 V1、V2 执行成功后执行本文件。
-- 三张表均保存“当前状态”，不是每次操作的历史流水。
-- user_id / game_id 与 V1 的主键类型一致；联合唯一键防止同一用户对同一游戏重复建记录。
-- 外键使用 RESTRICT：存在行为记录时不允许直接删除用户或游戏，避免绕过业务事务造成统计失真。
-- 本迁移只建表；行为写入、游戏统计、users.behavior_version、games.data_version
-- 的一致性由后续 Service 事务保证，唯一约束本身不会自动维护计数或版本。

-- 收藏：有记录表示已收藏，取消收藏时删除记录，不额外保存收藏状态字段。
CREATE TABLE user_favorites (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏记录主键',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '收藏者，关联 users.id；由服务端认证上下文确定',
    game_id    BIGINT UNSIGNED NOT NULL COMMENT '被收藏的游戏，关联 games.id',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '本次收藏时间；取消后重新收藏会生成新记录',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_favorites_user_game (user_id, game_id),
    -- 联合唯一索引已支持按 user_id 查询；此索引用于游戏外键及按游戏查询。
    KEY idx_user_favorites_game_id (game_id),
    CONSTRAINT fk_user_favorites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_user_favorites_game FOREIGN KEY (game_id) REFERENCES games (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户当前收藏';

-- 评分：首次评分插入，改分更新原记录；游戏评分总和按新旧分数差更新，改分不增加评分人数。
CREATE TABLE user_ratings (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评分记录主键',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '评分者，关联 users.id',
    game_id    BIGINT UNSIGNED NOT NULL COMMENT '被评分的游戏，关联 games.id',
    score      TINYINT         NOT NULL COMMENT '当前评分，1–10 的整数',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '评分创建或实际变更时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_ratings_user_game (user_id, game_id),
    KEY idx_user_ratings_game_id (game_id),
    -- 数据库约束兜底；接口仍需校验分数，返回清晰的参数错误。
    CONSTRAINT chk_user_ratings_score CHECK (score BETWEEN 1 AND 10),
    CONSTRAINT fk_user_ratings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_user_ratings_game FOREIGN KEY (game_id) REFERENCES games (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户当前评分';

-- 游玩记录：保存累计分钟数；提交 120 表示设置为 120 分钟，不是再增加 120 分钟。
CREATE TABLE user_play_records (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '游玩记录主键',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '游玩者，关联 users.id',
    game_id      BIGINT UNSIGNED NOT NULL COMMENT '游玩的游戏，关联 games.id',
    play_minutes INT             NOT NULL COMMENT '累计游玩分钟数，非负整数；0 表示当前累计时长为零',
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录创建或累计时长实际变更时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_play_records_user_game (user_id, game_id),
    KEY idx_user_play_records_game_id (game_id),
    CONSTRAINT chk_user_play_records_minutes CHECK (play_minutes >= 0),
    CONSTRAINT fk_user_play_records_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_user_play_records_game FOREIGN KEY (game_id) REFERENCES games (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户累计游玩记录';

-- 相同目标状态重复提交时，Service 应直接返回，避免无意义更新及版本递增。
-- V2 的合成评分和收藏统计保留不变；本迁移不为它们伪造用户行为明细。
