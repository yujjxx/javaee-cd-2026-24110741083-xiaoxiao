-- ============================================================
-- 校园跑腿任务发布与接单系统 - 数据库脚本
-- 数据库: MySQL 8.x
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE campus;

-- ---------- 用户表 ----------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`          INT          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(100) NOT NULL COMMENT '密码',
  `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `role`        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色: STUDENT/PUBLISHER/TAKER',
  `balance`     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '账户余额',
  `rating`      DECIMAL(3,2)  NOT NULL DEFAULT 5.00 COMMENT '信用评分',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------- 任务表 ----------
DROP TABLE IF EXISTS `task`;
CREATE TABLE `task` (
  `id`          INT          NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `title`       VARCHAR(100) NOT NULL COMMENT '任务标题',
  `description` TEXT         COMMENT '任务详细描述',
  `task_type`   VARCHAR(30)  NOT NULL DEFAULT '代购' COMMENT '任务类型: 代购/代取/代送/其他',
  `location`    VARCHAR(200) COMMENT '任务地点',
  `reward`      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '跑腿费(元)',
  `publisher_id`INT          NOT NULL COMMENT '发布者ID',
  `status`      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING(待接单)/ACCEPTED(已接单)/COMPLETED(已完成)/CANCELLED(已取消)',
  `taker_id`    INT          DEFAULT NULL COMMENT '接单者ID',
  `accept_time` DATETIME     DEFAULT NULL COMMENT '接单时间',
  `finish_time` DATETIME     DEFAULT NULL COMMENT '完成时间',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (`id`),
  KEY `idx_publisher` (`publisher_id`),
  KEY `idx_taker` (`taker_id`),
  KEY `idx_status`   (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务表';

-- ---------- 结算/订单表 ----------
DROP TABLE IF EXISTS `order_info`;
CREATE TABLE `order_info` (
  `id`          INT           NOT NULL AUTO_INCREMENT COMMENT '结算ID',
  `task_id`     INT           NOT NULL COMMENT '任务ID',
  `publisher_id`INT           NOT NULL COMMENT '付款方(发布者)',
  `taker_id`    INT           NOT NULL COMMENT '收款方(接单者)',
  `amount`      DECIMAL(10,2) NOT NULL COMMENT '结算金额',
  `status`      VARCHAR(20)   NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID(未支付)/PAID(已支付)/REFUNDED(已退款)',
  `pay_time`    DATETIME      DEFAULT NULL COMMENT '支付时间',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结算表';

-- ---------- 评价表 ----------
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id`          INT          NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `task_id`     INT          NOT NULL COMMENT '任务ID',
  `reviewer_id` INT          NOT NULL COMMENT '评价人ID(发布者)',
  `reviewee_id` INT          NOT NULL COMMENT '被评价人ID(接单者)',
  `score`       TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 1-5',
  `content`     VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_task`   (`task_id`),
  KEY `idx_reviewee` (`reviewee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- ---------- 初始化测试数据 ----------
-- 7 个演示用户：前 4 个为原始基线账号（验收主路径使用 zhangsan/lisi，余额 300/100 保持不变）；
-- 后 3 个用于演示多状态任务与支付/评价数据，余额已与下方案例订单的 PAID 流水对齐。
INSERT INTO `user` (`username`, `password`, `nickname`, `phone`, `role`, `balance`, `rating`) VALUES
('admin',   '123456', '系统管理员', '13800000000', 'STUDENT',   500.00, 5.00),
('zhangsan','123456', '张三',       '13800000001', 'PUBLISHER', 300.00, 4.80),
('lisi',    '123456', '李四',       '13800000002', 'TAKER',     100.00, 4.60),
('wangwu',  '123456', '王五',       '13800000003', 'TAKER',     200.00, 4.90),
('zhaoliu', '123456', '赵六',       '13800000004', 'PUBLISHER', 205.00, 4.00),
('sunqi',   '123456', '孙七',       '13800000005', 'TAKER',     210.00, 5.00),
('zhouba',  '123456', '周八',       '13800000006', 'TAKER',     185.00, 4.50);

-- 10 条任务：PENDING 4 条、ACCEPTED 3 条、COMPLETED 3 条，覆盖完整状态机与演示主路径
INSERT INTO `task` (`title`, `description`, `task_type`, `location`, `reward`, `publisher_id`, `status`) VALUES
('帮我从食堂带一份午餐', '一食堂二楼黄焖鸡，微辣，加个荷包蛋', '代购', '一食堂', 6.00, 2, 'PENDING'),
('代取快递到宿舍楼', '菜鸟驿站，取件码 8-2-2023，送到 3 号楼 502', '代取', '菜鸟驿站', 4.00, 2, 'PENDING'),
('送文件到行政楼', '惟实楼教室取一份文件送到行政楼203', '代送', '惟实楼教室', 10.00, 2, 'PENDING'),
('帮买一杯奶茶', '西门蜜雪冰城，珍珠奶茶少冰少糖', '代购', '西门蜜雪冰城', 5.00, 2, 'PENDING');

INSERT INTO `task` (`title`, `description`, `task_type`, `location`, `reward`, `publisher_id`, `status`, `taker_id`, `accept_time`) VALUES
('代取教材到教室', '图书馆一楼借书处取《数据库原理》带到惟实楼 301', '代取', '图书馆', 7.00, 5, 'ACCEPTED', 6, '2026-12-28 09:20:00'),
('送伞到图书馆', '天气转雨，把黑色折叠伞送到图书馆东门', '代送', '3号楼下', 5.00, 6, 'ACCEPTED', 7, '2026-12-28 10:05:00'),
('帮买早餐豆浆', '北门早餐店，无糖豆浆两杯', '代购', '北门早餐店', 6.00, 7, 'ACCEPTED', 5, '2026-12-28 10:40:00');

INSERT INTO `task` (`title`, `description`, `task_type`, `location`, `reward`, `publisher_id`, `status`, `taker_id`, `accept_time`, `finish_time`) VALUES
('代拿快递大件到宿舍', '菜鸟驿站大件 window 3，送到 5 号楼 608', '代取', '菜鸟驿站', 10.00, 5, 'COMPLETED', 6, '2026-12-27 11:00:00', '2026-12-27 11:35:00'),
('送资料到实验楼', '把打印好的实验指导书送到信息楼 402', '代送', '惟实楼', 15.00, 7, 'COMPLETED', 5, '2026-12-27 14:10:00', '2026-12-27 14:45:00'),
('代买文具', '教育超市买黑色中性笔两盒、A4 笔记本一本', '代购', '教育超市', 6.00, 6, 'COMPLETED', 7, '2026-12-27 16:00:00', '2026-12-27 16:30:00');

-- 结算订单：与已接单/已完成任务一一对应（uk_task 唯一约束）
-- 前 3 条 ACCEPTED 对应 UNPAID；后 3 条 COMPLETED 中 2 条 PAID、1 条 UNPAID（便于演示支付）
INSERT INTO `order_info` (`task_id`, `publisher_id`, `taker_id`, `amount`, `status`, `pay_time`) VALUES
(5, 5, 6,  7.00, 'UNPAID', NULL),
(6, 6, 7,  5.00, 'UNPAID', NULL),
(7, 7, 5,  6.00, 'UNPAID', NULL),
(8, 5, 6, 10.00, 'PAID',   '2026-12-27 12:00:00'),
(9, 7, 5, 15.00, 'PAID',   '2026-12-27 15:10:00'),
(10, 6, 7, 6.00, 'UNPAID', NULL);

-- 已支付任务对应的评价；user.rating 与评价均值一致（sunqi 5.00，zhaoliu 4.00）
INSERT INTO `review` (`task_id`, `reviewer_id`, `reviewee_id`, `score`, `content`) VALUES
(8, 5, 6, 5, '准时送达，服务很好'),
(9, 7, 5, 4, '资料送到了，稍微晚了一点');

