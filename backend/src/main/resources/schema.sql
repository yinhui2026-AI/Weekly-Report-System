-- =============================================
-- 项目中心制员工周报系统 —— 数据库建表脚本
-- 对应技术实现指南 v1.0 / 设计文档 v8.0
-- =============================================

CREATE DATABASE IF NOT EXISTS weekly_report DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE weekly_report;

-- (1) 周报主单表
CREATE TABLE IF NOT EXISTS `weekly_report` (
  `report_id`   BIGINT      NOT NULL AUTO_INCREMENT                    COMMENT '主键',
  `employee_id` VARCHAR(64) NOT NULL                                   COMMENT '员工工号',
  `cycle_info`  VARCHAR(16) NOT NULL                                   COMMENT '报告周期，如 2026-W12',
  `status`      TINYINT     NOT NULL DEFAULT 0                         COMMENT '0-草稿 1-待审 2-已驳回 3-已通过',
  `submit_time` DATETIME             DEFAULT NULL                      COMMENT '提交锁定时间',
  `is_deleted`  TINYINT     NOT NULL DEFAULT 0                         COMMENT '逻辑删除',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP         COMMENT '创建时间',
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`report_id`),
  UNIQUE KEY `uk_emp_cycle` (`employee_id`, `cycle_info`),
  KEY `idx_employee_id` (`employee_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报主单表';

-- (2) 周报明细行表
CREATE TABLE IF NOT EXISTS `report_item` (
  `item_id`              BIGINT        NOT NULL AUTO_INCREMENT          COMMENT '主键',
  `report_id`            BIGINT        NOT NULL                         COMMENT '外键-周报主单',
  `opportunity_code`     VARCHAR(64)   NOT NULL                         COMMENT '商机编号，无商机传 NONE',
  `work_type`            VARCHAR(32)   NOT NULL                         COMMENT '工作类型枚举',
  `work_hours`           DECIMAL(5,1)  NOT NULL                         COMMENT '工时（0.5精度）',
  `progress_detail`      TEXT          NOT NULL                         COMMENT '本周进展',
  `next_plan`            TEXT                   DEFAULT NULL            COMMENT '下阶段计划',
  `opportunity_snapshot` JSON                   DEFAULT NULL            COMMENT 'CRM快照（后端写入）',
  `is_deleted`           TINYINT       NOT NULL DEFAULT 0               COMMENT '逻辑删除',
  `create_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`item_id`),
  KEY `idx_report_id` (`report_id`),
  KEY `idx_opp_code` (`opportunity_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报明细行表';

-- (3) 本地项目字典表（独立手工模式专用）
CREATE TABLE IF NOT EXISTS `local_project` (
  `opportunity_code` VARCHAR(64)  NOT NULL                             COMMENT '商机编号（主键）',
  `project_name`     VARCHAR(255) NOT NULL                             COMMENT '项目名称',
  `customer_name`    VARCHAR(255)          DEFAULT NULL                COMMENT '客户名称',
  `stage`            VARCHAR(64)           DEFAULT NULL                COMMENT '项目阶段',
  `first_creator_id` VARCHAR(64)           DEFAULT NULL                COMMENT '首建人工号',
  `status`           TINYINT      NOT NULL DEFAULT 0                   COMMENT '0-草稿挂档 1-正式挂档',
  `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`opportunity_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本地项目字典表（手工模式）';

-- (4) 审批记录流水表
CREATE TABLE IF NOT EXISTS `review_record` (
  `record_id`     BIGINT       NOT NULL AUTO_INCREMENT                  COMMENT '主键',
  `report_id`     BIGINT       NOT NULL                                 COMMENT '关联周报ID',
  `reviewer_id`   VARCHAR(64)  NOT NULL                                 COMMENT '审批人工号',
  `action`        VARCHAR(16)  NOT NULL                                 COMMENT 'PASS 或 REJECT',
  `reject_reason` VARCHAR(500)          DEFAULT NULL                    COMMENT '驳回原因',
  `review_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP       COMMENT '审批时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_report_id` (`report_id`),
  KEY `idx_reviewer_id` (`reviewer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批记录流水表';

-- (5) 用户角色表
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT          COMMENT '主键',
  `username`     VARCHAR(64)  NOT NULL                         COMMENT '登录名(姓名汉字)',
  `email`        VARCHAR(128)          DEFAULT NULL            COMMENT '邮箱',
  `password`     VARCHAR(255) NOT NULL                         COMMENT '加密密码',
  `role_type`    VARCHAR(32)  NOT NULL DEFAULT 'EMPLOYEE'      COMMENT '角色: EMPLOYEE, LEADER, ADMIN',
  `is_deleted`   TINYINT      NOT NULL DEFAULT 0               COMMENT '逻辑删除',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色表';

-- (6) 动态字段配置表
CREATE TABLE IF NOT EXISTS `sys_field_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT          COMMENT '主键',
  `page_path`    VARCHAR(64)  NOT NULL                         COMMENT '归属页面',
  `field_key`    VARCHAR(64)  NOT NULL                         COMMENT '字段编码',
  `field_label`  VARCHAR(64)  NOT NULL                         COMMENT '页面显示标签',
  `is_visible`   TINYINT      NOT NULL DEFAULT 1               COMMENT '是否显示(1显0隐)',
  `is_deleted`   TINYINT      NOT NULL DEFAULT 0               COMMENT '逻辑删除',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_page_field` (`page_path`, `field_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态字段配置表';
