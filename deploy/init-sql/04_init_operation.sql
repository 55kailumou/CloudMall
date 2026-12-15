SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS `cloudmall_operation` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `cloudmall_operation`;

CREATE TABLE IF NOT EXISTS `t_coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
    `name` VARCHAR(80) NOT NULL COMMENT '优惠券名称',
    `threshold_amount` DECIMAL(10,2) NOT NULL COMMENT '满减门槛金额',
    `discount_amount` DECIMAL(10,2) NOT NULL COMMENT '优惠金额',
    `total_count` INT NOT NULL COMMENT '发行总量',
    `remaining_count` INT NOT NULL COMMENT '剩余可领数量',
    `start_time` DATETIME NOT NULL COMMENT '生效开始时间',
    `end_time` DATETIME NOT NULL COMMENT '生效结束时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1有效 0停用',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='营销优惠券表';

CREATE TABLE IF NOT EXISTS `t_coupon_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '领取记录ID',
    `coupon_id` BIGINT NOT NULL COMMENT '优惠券ID',
    `user_id` BIGINT NOT NULL COMMENT '领取用户ID',
    `order_no` VARCHAR(32) DEFAULT NULL COMMENT '核销订单号',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0未使用 1已使用 2已过期',
    `receive_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
    `use_time` DATETIME DEFAULT NULL COMMENT '核销时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_status` (`user_id`, `status`),
    KEY `idx_coupon_id` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券领取与核销记录表';

CREATE TABLE IF NOT EXISTS `t_daily_stats` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '统计ID',
    `stat_date` DATE NOT NULL COMMENT '统计日期',
    `order_count` INT NOT NULL DEFAULT 0 COMMENT '当日订单数',
    `paid_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '当日实付销售额',
    `new_user_count` INT NOT NULL DEFAULT 0 COMMENT '当日新增用户数',
    `canceled_count` INT NOT NULL DEFAULT 0 COMMENT '当日取消订单数',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '汇总更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日经营统计快照表';

INSERT INTO `t_coupon` (`id`, `name`, `threshold_amount`, `discount_amount`, `total_count`, `remaining_count`, `start_time`, `end_time`, `status`) VALUES
(1, '新人满199减20券', 199.00, 20.00, 500, 498, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), 1),
(2, '数码大促满500减60券', 500.00, 60.00, 200, 199, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), 1);

INSERT INTO `t_coupon_record` (`id`, `coupon_id`, `user_id`, `order_no`, `status`, `receive_time`, `use_time`) VALUES
(1, 1, 2, 'CM202612140001', 1, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW()),
(2, 2, 2, NULL, 0, NOW(), NULL),
(3, 1, 3, NULL, 0, NOW(), NULL);

INSERT INTO `t_daily_stats` (`stat_date`, `order_count`, `paid_amount`, `new_user_count`, `canceled_count`) VALUES
(DATE_SUB(CURDATE(), INTERVAL 6 DAY), 12, 2380.00, 5, 1),
(DATE_SUB(CURDATE(), INTERVAL 5 DAY), 15, 3120.50, 7, 2),
(DATE_SUB(CURDATE(), INTERVAL 4 DAY), 18, 4290.00, 6, 1),
(DATE_SUB(CURDATE(), INTERVAL 3 DAY), 22, 5180.00, 9, 0),
(DATE_SUB(CURDATE(), INTERVAL 2 DAY), 19, 3890.00, 4, 2),
(DATE_SUB(CURDATE(), INTERVAL 1 DAY), 26, 6420.00, 11, 1),
(CURDATE(), 8, 1980.00, 3, 0);
