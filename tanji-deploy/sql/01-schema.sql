-- 这是 docker-compose 启动时自动执行的建表脚本（首次启动 mysql 容器时）
-- 内容和 ../../tanji/src/main/resources/sql/schema.sql 保持一致
-- 如改动后端表结构，请同时更新两边（或改用 Flyway/Liquibase）

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `open_id`           VARCHAR(64)  NOT NULL,
  `nickname`          VARCHAR(64)  NOT NULL DEFAULT '探迹用户',
  `avatar_url`        VARCHAR(512)          DEFAULT '',
  `city`              VARCHAR(32)  NOT NULL DEFAULT '北京',
  `total_points`      INT          NOT NULL DEFAULT 0,
  `available_points`  INT          NOT NULL DEFAULT 0,
  `finished_tasks`    INT          NOT NULL DEFAULT 0,
  `level`             VARCHAR(16)  NOT NULL DEFAULT '新手',
  `version`           INT          NOT NULL DEFAULT 0,
  `status`            TINYINT      NOT NULL DEFAULT 1,
  `deleted`           TINYINT      NOT NULL DEFAULT 0,
  `created_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_open_id` (`open_id`),
  KEY `idx_city_points` (`city`, `total_points`),
  KEY `idx_total_points` (`total_points`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `task`;
CREATE TABLE `task` (
  `id`                BIGINT        NOT NULL AUTO_INCREMENT,
  `title`             VARCHAR(128)  NOT NULL,
  `description`       TEXT,
  `location`          VARCHAR(128)  NOT NULL,
  `address`           VARCHAR(256)           DEFAULT '',
  `latitude`          DECIMAL(10,6),
  `longitude`         DECIMAL(10,6),
  `difficulty`        TINYINT       NOT NULL DEFAULT 1,
  `points`            INT           NOT NULL DEFAULT 0,
  `physical_reward`   VARCHAR(256)           DEFAULT '',
  `cover_image`       VARCHAR(512)  NOT NULL,
  `reference_images`  JSON,
  `publisher_id`      BIGINT        NOT NULL,
  `status`            TINYINT       NOT NULL DEFAULT 1,
  `category`          VARCHAR(32)   NOT NULL DEFAULT 'other',
  `city`              VARCHAR(32)   NOT NULL DEFAULT '北京',
  `deadline`          DATETIME,
  `finish_count`      INT           NOT NULL DEFAULT 0,
  `max_participants`  INT           NOT NULL DEFAULT 0,
  `is_commercial`     TINYINT       NOT NULL DEFAULT 0,
  `reject_reason`     VARCHAR(256)           DEFAULT '',
  `deleted`           TINYINT       NOT NULL DEFAULT 0,
  `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_city_status_created` (`city`, `status`, `created_at`),
  KEY `idx_publisher` (`publisher_id`),
  KEY `idx_category` (`category`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `user_task`;
CREATE TABLE `user_task` (
  `id`           BIGINT   NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT   NOT NULL,
  `task_id`      BIGINT   NOT NULL,
  `accepted_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_task` (`user_id`, `task_id`),
  KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `task_submission`;
CREATE TABLE `task_submission` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `task_id`         BIGINT        NOT NULL,
  `user_id`         BIGINT        NOT NULL,
  `photos`          JSON          NOT NULL,
  `note`            VARCHAR(512)           DEFAULT '',
  `latitude`        DECIMAL(10,6),
  `longitude`       DECIMAL(10,6),
  `status`          TINYINT       NOT NULL DEFAULT 0,
  `points_awarded`  INT           NOT NULL DEFAULT 0,
  `reject_reason`   VARCHAR(256)           DEFAULT '',
  `reviewed_by`     BIGINT,
  `submitted_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `reviewed_at`     DATETIME,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_task_submit` (`user_id`, `task_id`),
  KEY `idx_task_status` (`task_id`, `status`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_status_submitted` (`status`, `submitted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `points_log`;
CREATE TABLE `points_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL,
  `points`      INT          NOT NULL,
  `type`        VARCHAR(32)  NOT NULL,
  `related_id`  BIGINT,
  `remark`      VARCHAR(256)         DEFAULT '',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT        NOT NULL,
  `type`        VARCHAR(32)   NOT NULL,
  `title`       VARCHAR(128)  NOT NULL,
  `content`     VARCHAR(512)           DEFAULT '',
  `related_id`  BIGINT,
  `is_read`     TINYINT       NOT NULL DEFAULT 0,
  `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_unread_created` (`user_id`, `is_read`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
