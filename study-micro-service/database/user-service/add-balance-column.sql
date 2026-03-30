-- ============================================
-- 用户表添加余额字段
-- 用于分布式事务演示场景
-- ============================================

USE `user_service`;

-- 添加 balance 字段（账户余额）
ALTER TABLE `t_user` 
ADD COLUMN `balance` DECIMAL(10,2) UNSIGNED NOT NULL DEFAULT '0.00' COMMENT '账户余额' AFTER `avatar`;

-- 为已有用户设置默认余额（可选，根据实际需求调整）
UPDATE `t_user` SET `balance` = '100000.00' WHERE `balance` IS NULL OR `balance` = '0.00';

-- 查看表结构
DESC `t_user`;
