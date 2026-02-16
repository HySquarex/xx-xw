/*
 * 小红书风格文章笔记平台数据库DDL
 * 基于项目实体类设计的关系型数据库表结构
 * 适用于MySQL 8.0+
 */

-- 创建数据库
CREATE DATABASE IF NOT EXISTS `note_platform` 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE `note_platform`;

-- ----------------------------
-- Table structure for user (用户表)
-- ----------------------------
CREATE TABLE `user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户唯一标识符',
  `username` VARCHAR(50) NOT NULL COMMENT '用户名（登录账号）',
  `nickname` VARCHAR(100) NOT NULL COMMENT '昵称',
  `avatar` VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
  `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `gender` ENUM('MALE', 'FEMALE', 'UNKNOWN') DEFAULT 'UNKNOWN' COMMENT '性别：MALE(男)、FEMALE(女)、UNKNOWN(未知)',
  `birthday` DATE DEFAULT NULL COMMENT '生日',
  `bio` VARCHAR(500) DEFAULT NULL COMMENT '个人简介',
  `register_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
  `status` ENUM('ACTIVE', 'INACTIVE', 'BANNED') NOT NULL DEFAULT 'ACTIVE' COMMENT '用户状态：ACTIVE(活跃)、INACTIVE(不活跃)、BANNED(封禁)',
  `follow_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '关注数',
  `follower_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '粉丝数',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '获赞数',
  `level` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '用户等级',
  `points` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '用户积分',
  `is_verified` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否为认证用户',
  `verified_type` VARCHAR(50) DEFAULT NULL COMMENT '认证类型（个人认证、企业认证等）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_email` (`email`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_nickname` (`nickname`),
  KEY `idx_status` (`status`),
  KEY `idx_register_time` (`register_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- ----------------------------
-- Table structure for article (文章表)
-- ----------------------------
CREATE TABLE `article` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文章唯一标识符',
  `title` VARCHAR(200) NOT NULL COMMENT '文章标题',
  `content` LONGTEXT NOT NULL COMMENT '文章内容',
  `summary` VARCHAR(500) DEFAULT NULL COMMENT '文章摘要/简介',
  `cover_image` VARCHAR(500) DEFAULT NULL COMMENT '文章封面图片URL',
  `author_id` BIGINT UNSIGNED NOT NULL COMMENT '作者ID',
  `author_name` VARCHAR(100) NOT NULL COMMENT '作者昵称',
  `category` VARCHAR(50) DEFAULT NULL COMMENT '文章分类',
  `tags` JSON DEFAULT NULL COMMENT '文章标签列表',
  `status` ENUM('DRAFT', 'PUBLISHED', 'DELETED') NOT NULL DEFAULT 'DRAFT' COMMENT '文章状态：DRAFT(草稿)、PUBLISHED(已发布)、DELETED(已删除)',
  `visibility` ENUM('PUBLIC', 'PRIVATE', 'FRIENDS') NOT NULL DEFAULT 'PUBLIC' COMMENT '文章可见性：PUBLIC(公开)、PRIVATE(私密)、FRIENDS(好友可见)',
  `is_top` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶',
  `allow_comment` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许评论',
  `source_type` ENUM('ORIGINAL', 'REPRINT') NOT NULL DEFAULT 'ORIGINAL' COMMENT '文章来源：ORIGINAL(原创)、REPRINT(转载)',
  `product_links` JSON DEFAULT NULL COMMENT '关联的商品链接列表',
  `view_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '浏览数',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '点赞数',
  `collect_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '收藏数',
  `comment_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '评论数',
  `publish_time` DATETIME DEFAULT NULL COMMENT '发布时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_author_id` (`author_id`),
  KEY `idx_category` (`category`),
  KEY `idx_status` (`status`),
  KEY `idx_visibility` (`visibility`),
  KEY `idx_publish_time` (`publish_time`),
  KEY `idx_view_count` (`view_count`),
  KEY `idx_like_count` (`like_count`),
  FULLTEXT KEY `ft_title_content` (`title`, `content`),
  CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章信息表';

-- ----------------------------
-- Table structure for comment (评论表)
-- ----------------------------
CREATE TABLE `comment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评论唯一标识符',
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '关联的文章ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '评论者ID',
  `user_name` VARCHAR(100) NOT NULL COMMENT '评论者昵称',
  `user_avatar` VARCHAR(500) DEFAULT NULL COMMENT '评论者头像URL',
  `content` TEXT NOT NULL COMMENT '评论内容',
  `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父评论ID（用于多级评论）',
  `reply_to_user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '回复的目标用户ID',
  `reply_to_user_name` VARCHAR(100) DEFAULT NULL COMMENT '回复的目标用户昵称',
  `status` ENUM('NORMAL', 'DELETED') NOT NULL DEFAULT 'NORMAL' COMMENT '评论状态：NORMAL(正常)、DELETED(已删除)',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '点赞数',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_article_id` (`article_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_comment_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_reply_user` FOREIGN KEY (`reply_to_user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章评论表';

-- ----------------------------
-- Table structure for sensitive_word (敏感词表)
-- ----------------------------
CREATE TABLE `sensitive_word` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '敏感词唯一标识符',
  `word` VARCHAR(100) NOT NULL COMMENT '敏感词内容',
  `type` ENUM('POLITICAL', 'VIOLENCE', 'SEXUAL', 'ADVERTISING', 'OTHER') NOT NULL COMMENT '敏感词类型：POLITICAL(政治)、VIOLENCE(暴力)、SEXUAL(色情)、ADVERTISING(广告)、OTHER(其他)',
  `replacement` VARCHAR(50) NOT NULL DEFAULT '***' COMMENT '替换词（用于替换敏感词）',
  `level` ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'MEDIUM' COMMENT '敏感级别：LOW(低)、MEDIUM(中)、HIGH(高)',
  `status` ENUM('ENABLED', 'DISABLED') NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED(启用)、DISABLED(禁用)',
  `creator_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '创建者ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_word` (`word`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`),
  KEY `idx_level` (`level`),
  CONSTRAINT `fk_sensitive_word_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='敏感词库表';

-- ----------------------------
-- Table structure for collection_folder (收藏夹表)
-- ----------------------------
CREATE TABLE `collection_folder` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏夹唯一标识符',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `name` VARCHAR(100) NOT NULL COMMENT '收藏夹名称',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '收藏夹描述',
  `cover_image` VARCHAR(500) DEFAULT NULL COMMENT '封面图片URL',
  `article_ids` JSON DEFAULT NULL COMMENT '收藏夹内的文章ID列表',
  `article_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '收藏夹内文章数量',
  `is_public` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否公开',
  `status` ENUM('NORMAL', 'DELETED') NOT NULL DEFAULT 'NORMAL' COMMENT '收藏夹状态：NORMAL(正常)、DELETED(已删除)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_is_public` (`is_public`),
  CONSTRAINT `fk_collection_folder_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏夹表';

-- ----------------------------
-- Table structure for article_tag (文章标签关联表)
-- ----------------------------
CREATE TABLE `article_tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '文章ID',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_article_tag` (`article_id`, `tag_name`),
  KEY `idx_tag_name` (`tag_name`),
  CONSTRAINT `fk_article_tag_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章标签关联表';

-- ----------------------------
-- Table structure for user_follow (用户关注关系表)
-- ----------------------------
CREATE TABLE `user_follow` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `follower_id` BIGINT UNSIGNED NOT NULL COMMENT '关注者ID',
  `followed_id` BIGINT UNSIGNED NOT NULL COMMENT '被关注者ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关注时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follower_followed` (`follower_id`, `followed_id`),
  KEY `idx_follower_id` (`follower_id`),
  KEY `idx_followed_id` (`followed_id`),
  CONSTRAINT `fk_follow_follower` FOREIGN KEY (`follower_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_follow_followed` FOREIGN KEY (`followed_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户关注关系表';

-- ----------------------------
-- Table structure for article_like (文章点赞记录表)
-- ----------------------------
CREATE TABLE `article_like` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '文章ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_article_user` (`article_id`, `user_id`),
  KEY `idx_article_id` (`article_id`),
  KEY `idx_user_id` (`user_id`),
  CONSTRAINT `fk_article_like_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_article_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章点赞记录表';

-- ----------------------------
-- Table structure for comment_like (评论点赞记录表)
-- ----------------------------
CREATE TABLE `comment_like` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `comment_id` BIGINT UNSIGNED NOT NULL COMMENT '评论ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_user` (`comment_id`, `user_id`),
  KEY `idx_comment_id` (`comment_id`),
  KEY `idx_user_id` (`user_id`),
  CONSTRAINT `fk_comment_like_comment` FOREIGN KEY (`comment_id`) REFERENCES `comment` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论点赞记录表';

-- ----------------------------
-- 插入初始数据
-- ----------------------------

-- 插入示例敏感词数据
INSERT INTO `sensitive_word` (`word`, `type`, `replacement`, `level`, `status`) VALUES
('政治', 'POLITICAL', '***', 'HIGH', 'ENABLED'),
('暴力', 'VIOLENCE', '***', 'HIGH', 'ENABLED'),
('色情', 'SEXUAL', '***', 'HIGH', 'ENABLED'),
('垃圾广告', 'ADVERTISING', '***', 'MEDIUM', 'ENABLED'),
('诈骗', 'OTHER', '***', 'HIGH', 'ENABLED');

-- 插入示例用户数据
INSERT INTO `user` (`username`, `nickname`, `email`, `phone`, `gender`, `bio`, `status`, `level`, `points`, `is_verified`) VALUES
('admin', '管理员', 'admin@example.com', '13800138000', 'UNKNOWN', '平台管理员账号', 'ACTIVE', 10, 10000, 1),
('user1', '小红书用户1', 'user1@example.com', '13800138001', 'FEMALE', '热爱生活的博主', 'ACTIVE', 3, 500, 0),
('user2', '技术分享者', 'user2@example.com', '13800138002', 'MALE', '专注技术分享', 'ACTIVE', 5, 1200, 1);

-- 插入示例文章数据
INSERT INTO `article` (`title`, `content`, `summary`, `author_id`, `author_name`, `category`, `tags`, `status`, `visibility`, `view_count`, `like_count`, `collect_count`, `comment_count`, `publish_time`) VALUES
('我的第一篇笔记', '这是我在小红书平台发布的第一个笔记，分享一些生活感悟...', '生活分享的第一篇笔记', 2, '小红书用户1', '生活', '["生活", "分享", "感悟"]', 'PUBLISHED', 'PUBLIC', 156, 23, 8, 5, NOW()),
('Java开发经验分享', '作为一名Java开发者，我想分享一些实战经验和技巧...', 'Java开发的技术分享', 3, '技术分享者', '技术', '["Java", "编程", "技术"]', 'PUBLISHED', 'PUBLIC', 89, 15, 3, 2, NOW());

COMMIT;