SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS `cloudmall_product` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `cloudmall_product`;

CREATE TABLE IF NOT EXISTS `t_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID（0为顶级）',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重（越小越靠前）',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    PRIMARY KEY (`id`),
    KEY `idx_parent_sort` (`parent_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品分类表';

CREATE TABLE IF NOT EXISTS `t_product` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `creator_id` BIGINT NOT NULL DEFAULT 1 COMMENT '创建/操作人用户ID（用于Feign回显昵称）',
    `name` VARCHAR(100) NOT NULL COMMENT '商品名称',
    `subtitle` VARCHAR(200) DEFAULT NULL COMMENT '商品副标题/卖点',
    `price` DECIMAL(10,2) NOT NULL COMMENT '销售价格',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '可用库存',
    `sales` INT NOT NULL DEFAULT 0 COMMENT '累计销量',
    `image_url` VARCHAR(255) DEFAULT NULL COMMENT '商品主图URL',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0下架 1上架',
    `description` TEXT DEFAULT NULL COMMENT '商品详情描述',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category_status` (`category_id`, `status`),
    KEY `idx_sales` (`sales`),
    CONSTRAINT `chk_product_stock_non_negative` CHECK (`stock` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品表';

INSERT INTO `t_category` (`id`, `name`, `parent_id`, `sort_order`, `status`) VALUES
(1, '数码外设', 0, 1, 1),
(2, '办公家居', 0, 2, 1),
(3, '潮流服饰', 0, 3, 1),
(4, '精选图书', 0, 4, 1);

INSERT INTO `t_product` (`id`, `category_id`, `creator_id`, `name`, `subtitle`, `price`, `stock`, `sales`, `image_url`, `status`, `description`) VALUES
(1, 1, 1, 'CloudKey 87键热插拔机械键盘', 'Gasket结构 三模无线 RGB背光', 299.00, 100, 42, 'https://picsum.photos/seed/kb87/400/400', 1, '全键无冲，支持蓝牙/2.4G/有线三模切换，长续航4000mAh电池。'),
(2, 1, 1, 'ProMouse 轻量化无线游戏鼠标', '58g超轻量化 PAW3395传感器', 199.00, 80, 65, 'https://picsum.photos/seed/mouse1/400/400', 1, '旗舰级光学传感器，微动清脆耐用，适配办公与电竞场景。'),
(3, 1, 1, 'UltraView 27英寸4K显示器', 'IPS面板 99% sRGB Type-C反向充电', 1699.00, 35, 18, 'https://picsum.photos/seed/monitor27/400/400', 1, '4K超高清分辨率，支持旋转升降支架与一线连笔记本供电。'),
(4, 2, 1, 'ErgoChair 人体工学办公椅', '自适应腰托 透气网布 4D扶手', 899.00, 40, 29, 'https://picsum.photos/seed/chair1/400/400', 1, '久坐护腰设计，支持多档后仰锁定，适合程序员与居家办公。'),
(5, 2, 1, 'LumiDesk 智能护眼台灯', '国AA级照度 自动调光 无频闪', 159.00, 120, 51, 'https://picsum.photos/seed/lamp1/400/400', 1, '高显色指数Ra97，柔和漫反射光线保护夜间用眼健康。'),
(6, 3, 1, 'CloudWear 纯棉重磅连帽卫衣', '380g新疆棉 宽松落肩版型', 149.00, 150, 33, 'https://picsum.photos/seed/hoodie1/400/400', 1, '精梳重磅纯棉面料，亲肤透气不易起球。'),
(7, 4, 1, 'Spring Boot 微服务设计与工程实践', '高校微服务实训配套教材', 69.00, 200, 96, 'https://picsum.photos/seed/book1/400/400', 1, '系统讲解Spring Boot 3、Spring Cloud Alibaba、Gateway与OpenFeign实战。'),
(8, 4, 1, 'MySQL 8.0 高性能索引与调优指南', '数据库核心原理与实战解析', 79.00, 90, 24, 'https://picsum.photos/seed/book2/400/400', 1, '深入InnoDB索引结构、事务隔离级别与并发锁优化。');
