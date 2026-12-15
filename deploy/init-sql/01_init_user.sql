SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS `cloudmall_user` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `cloudmall_user`;

CREATE TABLE IF NOT EXISTS `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '登录用户名',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt密码哈希',
    `nickname` VARCHAR(50) NOT NULL COMMENT '用户昵称',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色：USER/ADMIN',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `t_address` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `receiver_name` VARCHAR(50) NOT NULL COMMENT '收货人姓名',
    `receiver_phone` VARCHAR(20) NOT NULL COMMENT '收货人手机号',
    `province_city_area` VARCHAR(100) NOT NULL COMMENT '省市区',
    `detail_address` VARCHAR(200) NOT NULL COMMENT '详细地址',
    `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认：1是 0否',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收货地址表';

CREATE TABLE IF NOT EXISTS `t_service_ticket` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '工单ID',
    `ticket_no` VARCHAR(32) NOT NULL COMMENT '工单编号',
    `user_id` BIGINT NOT NULL COMMENT '提交用户ID',
    `order_no` VARCHAR(32) DEFAULT NULL COMMENT '关联订单编号',
    `type` VARCHAR(20) NOT NULL COMMENT '工单类型：咨询/退换货/投诉',
    `title` VARCHAR(100) NOT NULL COMMENT '工单标题',
    `content` TEXT NOT NULL COMMENT '问题描述',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1处理中 2已解决 3已关闭',
    `reply_content` TEXT DEFAULT NULL COMMENT '客服回复内容',
    `handler_id` BIGINT DEFAULT NULL COMMENT '受理管理员ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ticket_no` (`ticket_no`),
    KEY `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='客服与售后工单表';

-- 初始种子账号（明文密码均为 123456）
INSERT INTO `t_user` (`id`, `username`, `password_hash`, `nickname`, `phone`, `role`, `status`) VALUES
(1, 'admin', '$2a$10$5/M2UYcaJd4F3qmxJP.a1ulXzHQfw0rSZsDxQ6dqWMieCEDZyuVqK', '系统管理员', '13800000001', 'ADMIN', 1),
(2, 'alice', '$2a$10$5/M2UYcaJd4F3qmxJP.a1ulXzHQfw0rSZsDxQ6dqWMieCEDZyuVqK', '爱丽丝', '13800138001', 'USER', 1),
(3, 'bob',   '$2a$10$5/M2UYcaJd4F3qmxJP.a1ulXzHQfw0rSZsDxQ6dqWMieCEDZyuVqK', '鲍勃',   '13800138002', 'USER', 1);

INSERT INTO `t_address` (`id`, `user_id`, `receiver_name`, `receiver_phone`, `province_city_area`, `detail_address`, `is_default`) VALUES
(1, 2, '爱丽丝', '13800138001', '重庆市涪陵区', '聚贤大道16号长江师范学院', 1),
(2, 2, '爱丽丝(宿舍)', '13800138001', '重庆市涪陵区', '李渡街道南岸学府路88号', 0),
(3, 3, '鲍勃', '13800138002', '重庆市渝北区', '仙桃数据谷D区12栋', 1);

INSERT INTO `t_service_ticket` (`id`, `ticket_no`, `user_id`, `order_no`, `type`, `title`, `content`, `status`, `reply_content`, `handler_id`) VALUES
(1, 'TK202612140001', 2, 'CM202612140001', '咨询', '咨询订单发货时间', '请问机械键盘什么时候可以发出？', 2, '您好，已安排顺丰速运发出，请注意查收。', 1),
(2, 'TK202612140002', 3, NULL, '退换货', '发票抬头修改申请', '希望补开一张电子普通发票。', 0, NULL, NULL);
