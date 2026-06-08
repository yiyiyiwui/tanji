-- ============================================================
-- 探迹 TanJi 建表脚本
-- 数据库：MySQL 8.0+
-- 字符集：utf8mb4 / utf8mb4_unicode_ci（支持 emoji）
-- 使用：
--   CREATE DATABASE tanji DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   USE tanji;
--   SOURCE schema.sql;
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 用户
-- ============================================================
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `open_id`           VARCHAR(64)  NOT NULL                COMMENT '微信 openId',
  `nickname`          VARCHAR(64)  NOT NULL DEFAULT '探迹用户',
  `avatar_url`        VARCHAR(512)          DEFAULT ''     COMMENT '头像',
  `city`              VARCHAR(32)  NOT NULL DEFAULT '北京',
  `total_points`      INT          NOT NULL DEFAULT 0      COMMENT '累计积分',
  `available_points`  INT          NOT NULL DEFAULT 0      COMMENT '可用积分',
  `finished_tasks`    INT          NOT NULL DEFAULT 0      COMMENT '完成任务数',
  `level`             VARCHAR(16)  NOT NULL DEFAULT '新手',
  `version`           INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本',
  `status`            TINYINT      NOT NULL DEFAULT 1      COMMENT '0封禁 1正常',
  `deleted`           TINYINT      NOT NULL DEFAULT 0,
  `created_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_open_id` (`open_id`),
  KEY `idx_city_points` (`city`, `total_points`),
  KEY `idx_total_points` (`total_points`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户';

-- ============================================================
-- 任务
-- ============================================================
DROP TABLE IF EXISTS `task`;
CREATE TABLE `task` (
  `id`                BIGINT        NOT NULL AUTO_INCREMENT,
  `title`             VARCHAR(128)  NOT NULL,
  `description`       TEXT,
  `location`          VARCHAR(128)  NOT NULL                COMMENT '地点名称',
  `address`           VARCHAR(256)           DEFAULT ''     COMMENT '详细地址',
  `latitude`          DECIMAL(10,6),
  `longitude`         DECIMAL(10,6),
  `difficulty`        TINYINT       NOT NULL DEFAULT 1      COMMENT '1简单 2中等 3困难',
  `points`            INT           NOT NULL DEFAULT 0      COMMENT '完成奖励积分',
  `physical_reward`   VARCHAR(256)           DEFAULT ''     COMMENT '实物奖励描述',
  `cover_image`       VARCHAR(512)  NOT NULL                COMMENT '封面图',
  `reference_images`  JSON                                  COMMENT '参考图列表 JSON',
  `publisher_id`      BIGINT        NOT NULL                COMMENT '发布者用户 id',
  `status`            TINYINT       NOT NULL DEFAULT 1      COMMENT '0待审核 1上线 2下线 3拒绝',
  `category`          VARCHAR(32)   NOT NULL DEFAULT 'other',
  `city`              VARCHAR(32)   NOT NULL DEFAULT '北京',
  `deadline`          DATETIME,
  `finish_count`      INT           NOT NULL DEFAULT 0      COMMENT '完成人数',
  `max_participants`  INT           NOT NULL DEFAULT 0      COMMENT '0=不限',
  `is_commercial`     TINYINT       NOT NULL DEFAULT 0      COMMENT '商业任务',
  `reject_reason`     VARCHAR(256)           DEFAULT '',
  `deleted`           TINYINT       NOT NULL DEFAULT 0,
  `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_city_status_created` (`city`, `status`, `created_at`),
  KEY `idx_publisher` (`publisher_id`),
  KEY `idx_category` (`category`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务';

-- ============================================================
-- 用户接受任务关系
-- ============================================================
DROP TABLE IF EXISTS `user_task`;
CREATE TABLE `user_task` (
  `id`           BIGINT   NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT   NOT NULL,
  `task_id`      BIGINT   NOT NULL,
  `accepted_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_task` (`user_id`, `task_id`),
  KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户接受的任务';

-- ============================================================
-- 任务提交
-- ============================================================
DROP TABLE IF EXISTS `task_submission`;
CREATE TABLE `task_submission` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `task_id`         BIGINT        NOT NULL,
  `user_id`         BIGINT        NOT NULL                COMMENT '提交者',
  `photos`          JSON          NOT NULL                COMMENT '提交照片 JSON 数组',
  `note`            VARCHAR(512)           DEFAULT ''     COMMENT '提交备注',
  `latitude`        DECIMAL(10,6),
  `longitude`       DECIMAL(10,6),
  `status`          TINYINT       NOT NULL DEFAULT 0      COMMENT '0待审核 1通过 2拒绝',
  `points_awarded`  INT           NOT NULL DEFAULT 0      COMMENT '通过时实际发放积分',
  `reject_reason`   VARCHAR(256)           DEFAULT '',
  `reviewed_by`     BIGINT,
  `submitted_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `reviewed_at`     DATETIME,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_task_submit` (`user_id`, `task_id`),
  KEY `idx_task_status` (`task_id`, `status`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_status_submitted` (`status`, `submitted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务提交';

-- ============================================================
-- 积分流水
-- ============================================================
DROP TABLE IF EXISTS `points_log`;
CREATE TABLE `points_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL,
  `points`      INT          NOT NULL                COMMENT '正数=收入 负数=支出',
  `type`        VARCHAR(32)  NOT NULL                COMMENT 'task_complete / exchange / admin_adjust ...',
  `related_id`  BIGINT,
  `remark`      VARCHAR(256)         DEFAULT '',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分流水';

-- ============================================================
-- 站内通知（一期 b）
-- ============================================================
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT        NOT NULL                COMMENT '接收者',
  `type`        VARCHAR(32)   NOT NULL                COMMENT 'submission_new / submission_approved / submission_rejected',
  `title`       VARCHAR(128)  NOT NULL,
  `content`     VARCHAR(512)           DEFAULT '',
  `related_id`  BIGINT                                COMMENT '关联业务 id（如 submission.id）',
  `is_read`     TINYINT       NOT NULL DEFAULT 0,
  `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_unread_created` (`user_id`, `is_read`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内通知';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 可选：种子数据（dev 环境）— 仅当表为空时插入
-- ============================================================
INSERT INTO `user` (`open_id`, `nickname`, `city`, `total_points`, `available_points`, `finished_tasks`, `level`)
SELECT * FROM (SELECT 'seed_admin', '探迹小助手', '北京', 9999, 9999, 99, '探险家') AS t
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `open_id` = 'seed_admin');
