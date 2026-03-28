-- ============================================
-- 微服务系统数据库初始化脚本
-- 包含：用户服务、订单服务的表结构
-- ============================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS `user_service` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `order_service` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `nacos_config` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `seata_data` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `user_service`;

-- 2. 用户表
DROP TABLE IF EXISTS `t_user`;
CREATE TABLE `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '密码（加密存储）',
    `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除标识：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) USING BTREE,
    KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 插入测试数据
INSERT INTO `t_user` (`username`, `password`, `nickname`, `email`, `phone`, `avatar`, `status`) VALUES
('admin', 'e10adc3949ba59abbe56e057f20f883e', '管理员', 'admin@example.com', '13800138000', 'https://example.com/avatar/admin.jpg', 1),
('testuser', 'e10adc3949ba59abbe56e057f20f883e', '测试用户', 'test@example.com', '13900139000', 'https://example.com/avatar/test.jpg', 1);

-- ============================================

USE `order_service`;

-- 3. 订单表
DROP TABLE IF EXISTS `t_order`;
CREATE TABLE `t_order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `order_no` VARCHAR(50) NOT NULL COMMENT '订单编号（业务唯一）',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `product_name` VARCHAR(100) NOT NULL COMMENT '商品名称',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '订单金额',
    `status` TINYINT DEFAULT 0 COMMENT '订单状态：0-待支付，1-已支付，2-已发货，3-已完成，4-已取消',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注信息',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除标识：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`) USING BTREE,
    KEY `idx_user_id` (`user_id`) USING BTREE,
    KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- 4. Seata 分布式事务 undo_log 表（AT 事务模式必须）
DROP TABLE IF EXISTS `undo_log`;
CREATE TABLE `undo_log` (
    `branch_id` BIGINT NOT NULL COMMENT '分支事务 ID',
    `xid` VARCHAR(128) NOT NULL COMMENT '全局事务 ID',
    `context` VARCHAR(128) NOT NULL COMMENT 'undo_log 上下文，如序列化类型',
    `rollback_info` LONGBLOB NOT NULL COMMENT '回滚信息',
    `log_status` INT(11) NOT NULL COMMENT '日志状态：0-正常状态，1-防御状态',
    `log_created` DATETIME(6) NOT NULL COMMENT '创建时间',
    `log_modified` DATETIME(6) NOT NULL COMMENT '修改时间',
    UNIQUE KEY `ux_undo_log` (`xid`,`branch_id`) USING BTREE,
    KEY `ix_log_created` (`log_created`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Seata AT 事务模式回滚日志表';

-- ============================================
-- Nacos 配置数据库表结构
-- 注意：完整的 Nacos 表结构请参考 Nacos 官方提供的 mysql-schema.sql
-- 这里仅提供简化的核心表结构
-- ============================================

USE `nacos_config`;

-- 配置信息表
DROP TABLE IF EXISTS `config_info`;
CREATE TABLE `config_info` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `data_id` VARCHAR(255) NOT NULL COMMENT '配置 ID',
    `group_id` VARCHAR(128) DEFAULT 'DEFAULT_GROUP' COMMENT '配置组 ID',
    `content` LONGTEXT NOT NULL COMMENT '配置内容',
    `md5` VARCHAR(32) DEFAULT NULL COMMENT 'MD5 值',
    `gmt_create` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    `src_user` TEXT COMMENT '来源用户',
    `src_ip` VARCHAR(50) DEFAULT NULL COMMENT '来源 IP',
    `app_name` VARCHAR(128) DEFAULT NULL COMMENT '应用名',
    `tenant_id` VARCHAR(128) DEFAULT '' COMMENT '租户 ID',
    `c_desc` VARCHAR(256) DEFAULT NULL COMMENT '配置描述',
    `c_use` VARCHAR(64) DEFAULT NULL COMMENT '配置用途',
    `effect` VARCHAR(64) DEFAULT NULL COMMENT '配置效果',
    `type` VARCHAR(64) DEFAULT NULL COMMENT '配置类型',
    `c_schema` TEXT COMMENT '配置 Schema',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_configinfo_datagrouptenant` (`data_id`,`group_id`,`tenant_id`) USING BTREE,
    KEY `ix_tenant_id` (`tenant_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配置信息表';

-- 配置历史表
DROP TABLE IF EXISTS `his_config_info`;
CREATE TABLE `his_config_info` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `nid` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增 ID',
    `data_id` VARCHAR(255) NOT NULL COMMENT '配置 ID',
    `group_id` VARCHAR(128) NOT NULL COMMENT '配置组 ID',
    `app_name` VARCHAR(128) DEFAULT NULL COMMENT '应用名',
    `content` LONGTEXT NOT NULL COMMENT '配置内容',
    `md5` VARCHAR(32) DEFAULT NULL COMMENT 'MD5 值',
    `gmt_create` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    `src_user` TEXT COMMENT '来源用户',
    `src_ip` VARCHAR(50) DEFAULT NULL COMMENT '来源 IP',
    `op_type` CHAR(10) DEFAULT NULL COMMENT '操作类型：I-插入，U-更新，D-删除',
    `tenant_id` VARCHAR(128) DEFAULT '' COMMENT '租户 ID',
    PRIMARY KEY (`nid`),
    KEY `ix_gmt_modified` (`gmt_modified`) USING BTREE,
    KEY `ix_did_gid_tenant` (`data_id`,`group_id`,`tenant_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配置历史表';

-- ============================================
-- Seata 数据库表结构
-- ============================================

USE `seata_data`;

-- 全局锁表
DROP TABLE IF EXISTS `lock_table`;
CREATE TABLE `lock_table` (
    `row_key` VARCHAR(128) NOT NULL COMMENT '行锁键',
    `xid` VARCHAR(128) NOT NULL COMMENT '全局事务 ID',
    `transaction_id` BIGINT DEFAULT NULL COMMENT '事务 ID',
    `branch_id` BIGINT NOT NULL COMMENT '分支事务 ID',
    `resource_id` VARCHAR(256) DEFAULT NULL COMMENT '资源 ID',
    `table_name` VARCHAR(32) DEFAULT NULL COMMENT '表名',
    `pk` VARCHAR(36) NOT NULL COMMENT '主键',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-未锁定，1-已锁定',
    `gmt_create` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`row_key`) USING BTREE,
    KEY `ix_branch_id` (`branch_id`) USING BTREE,
    KEY `ix_xid_status` (`xid`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='全局锁表';

-- 全局分支表
DROP TABLE IF EXISTS `branch_table`;
CREATE TABLE `branch_table` (
    `branch_id` BIGINT NOT NULL COMMENT '分支事务 ID',
    `xid` VARCHAR(128) NOT NULL COMMENT '全局事务 ID',
    `transaction_id` BIGINT DEFAULT NULL COMMENT '事务 ID',
    `resource_group_id` VARCHAR(32) DEFAULT NULL COMMENT '资源组 ID',
    `resource_id` VARCHAR(256) DEFAULT NULL COMMENT '资源 ID',
    `branch_type` VARCHAR(8) DEFAULT NULL COMMENT '分支类型：AT/TCC/SAGA/XA',
    `status` TINYINT DEFAULT NULL COMMENT '状态：0-初始阶段，1-提交中，2-已提交，3-回滚中，4-已回滚，5-完成',
    `client_id` VARCHAR(64) DEFAULT NULL COMMENT '客户端 ID',
    `application_data` VARCHAR(2000) DEFAULT NULL COMMENT '应用数据',
    `gmt_create` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`branch_id`) USING BTREE,
    KEY `ix_xid` (`xid`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='全局分支表';

-- 全局事务表
DROP TABLE IF EXISTS `global_table`;
CREATE TABLE `global_table` (
    `xid` VARCHAR(128) NOT NULL COMMENT '全局事务 ID',
    `transaction_id` BIGINT DEFAULT NULL COMMENT '事务 ID',
    `status` TINYINT NOT NULL COMMENT '状态：0-初始状态，1-提交中，2-已提交，3-回滚中，4-已回滚，5-完成',
    `application_id` VARCHAR(32) DEFAULT NULL COMMENT '应用 ID',
    `transaction_service_group` VARCHAR(32) DEFAULT NULL COMMENT '事务服务组',
    `transaction_name` VARCHAR(128) DEFAULT NULL COMMENT '事务名称',
    `timeout` INT DEFAULT NULL COMMENT '超时时间（毫秒）',
    `begin_time` BIGINT DEFAULT NULL COMMENT '开始时间',
    `application_data` VARCHAR(2000) DEFAULT NULL COMMENT '应用数据',
    `gmt_create` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`xid`) USING BTREE,
    KEY `ix_status_gmt_modified` (`status`,`gmt_modified`) USING BTREE,
    KEY `ix_transaction_id` (`transaction_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='全局事务表';

-- ============================================
-- 测试数据说明
-- ============================================

-- 用户服务测试账号：
-- 用户名：admin / 密码：123456 (MD5: e10adc3949ba59abbe56e057f20f883e)
-- 用户名：testuser / 密码：123456 (MD5: e10adc3949ba59abbe56e057f20f883e)

-- 注意事项：
-- 1. 实际生产环境中请使用更安全的密码加密方式（如 BCrypt）
-- 2. Nacos 完整表结构请参考官方提供的 mysql-schema.sql 脚本
-- 3. Seata 表结构根据版本可能有所不同，请参考官方文档
