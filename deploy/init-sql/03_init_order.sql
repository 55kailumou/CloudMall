SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS `cloudmall_order` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `cloudmall_order`;

CREATE TABLE IF NOT EXISTS `t_cart_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车项ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `checked` TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选：1是 0否',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_product` (`user_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车明细表';

CREATE TABLE IF NOT EXISTS `t_order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no` VARCHAR(32) NOT NULL COMMENT '订单编号',
    `user_id` BIGINT NOT NULL COMMENT '下单用户ID',
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总额',
    `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠券抵扣金额',
    `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    `coupon_record_id` BIGINT DEFAULT NULL COMMENT '优惠券领取记录ID',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待支付 1已支付待发货 2已发货 3已完成 4已取消',
    `receiver_snapshot_json` TEXT NOT NULL COMMENT '收货地址快照JSON',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `expire_time` DATETIME NOT NULL COMMENT '支付超时截止时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_status` (`user_id`, `status`),
    KEY `idx_status_expire` (`status`, `expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单主表';

CREATE TABLE IF NOT EXISTS `t_order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单明细ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `order_no` VARCHAR(32) NOT NULL COMMENT '订单编号',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(100) NOT NULL COMMENT '商品名称快照',
    `product_image` VARCHAR(255) DEFAULT NULL COMMENT '商品主图快照',
    `unit_price` DECIMAL(10,2) NOT NULL COMMENT '下单单价快照',
    `quantity` INT NOT NULL COMMENT '购买数量',
    `subtotal` DECIMAL(10,2) NOT NULL COMMENT '小计金额',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单商品明细表';

INSERT INTO `t_order` (`id`, `order_no`, `user_id`, `total_amount`, `discount_amount`, `pay_amount`, `coupon_record_id`, `status`, `receiver_snapshot_json`, `pay_time`, `expire_time`) VALUES
(1, 'CM202612140001', 2, 299.00, 20.00, 279.00, 1, 2, '{"receiverName":"爱丽丝","receiverPhone":"13800138001","provinceCityArea":"重庆市涪陵区","detailAddress":"聚贤大道16号长江师范学院"}', NOW(), DATE_ADD(NOW(), INTERVAL 15 MINUTE));

INSERT INTO `t_order_item` (`id`, `order_id`, `order_no`, `product_id`, `product_name`, `product_image`, `unit_price`, `quantity`, `subtotal`) VALUES
(1, 1, 'CM202612140001', 1, 'CloudKey 87键热插拔机械键盘', 'https://picsum.photos/seed/kb87/400/400', 299.00, 1, 299.00);
