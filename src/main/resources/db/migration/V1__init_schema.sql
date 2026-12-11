-- GameHub 第一阶段：基础业务表（用户、游戏、标签）
-- 用户行为表（user_ratings / user_favorites / user_play_records）随第二阶段迁移新增

CREATE TABLE users (
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username         VARCHAR(32)     NOT NULL,
    password_hash    VARCHAR(100)    NOT NULL,
    behavior_version BIGINT          NOT NULL DEFAULT 0,
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户';

CREATE TABLE games (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name           VARCHAR(128)    NOT NULL,
    description    TEXT            NOT NULL,
    platform       VARCHAR(32)     NOT NULL,
    price          DECIMAL(10, 2)  NOT NULL DEFAULT 0.00,
    rating_sum     BIGINT          NOT NULL DEFAULT 0,
    rating_count   INT             NOT NULL DEFAULT 0,
    favorite_count INT             NOT NULL DEFAULT 0,
    data_version   BIGINT          NOT NULL DEFAULT 1,
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_games_name (name),
    KEY idx_games_platform (platform),
    KEY idx_games_price (price)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '游戏';

CREATE TABLE tags (
    id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(32)     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tags_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '标签';

CREATE TABLE game_tags (
    id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    game_id BIGINT UNSIGNED NOT NULL,
    tag_id  BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_game_tags_game_tag (game_id, tag_id),
    KEY idx_game_tags_tag_id (tag_id),
    CONSTRAINT fk_game_tags_game FOREIGN KEY (game_id) REFERENCES games (id),
    CONSTRAINT fk_game_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT = '游戏-标签关联';
