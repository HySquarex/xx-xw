-- ============================================
-- 用户表添加冻结余额字段
-- 用于 TCC 模式分布式事务演示
-- ============================================

USE `user_service`;

-- 添加 frozen_balance 字段（冻结余额）
ALTER TABLE `t_user`
ADD COLUMN `frozen_balance` DECIMAL(10,2) UNSIGNED NOT NULL DEFAULT '0.00' COMMENT '冻结余额（用于 TCC 模式）' AFTER `balance`;

-- 查看表结构
DESC `t_user`;
