-- =====================================================================
-- 连锁咖啡点单系统 · 初始化数据
-- 执行前请先执行 schema.sql
-- 所有测试账号初始密码均为：123456
-- =====================================================================

USE coffee_shop;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 清空（按依赖顺序）
TRUNCATE TABLE t_user_coupon;
TRUNCATE TABLE t_coupon;
TRUNCATE TABLE t_payment;
TRUNCATE TABLE t_order_item;
TRUNCATE TABLE t_order;
TRUNCATE TABLE t_cart;
TRUNCATE TABLE t_spec_option;
TRUNCATE TABLE t_spec_group;
TRUNCATE TABLE t_product;
TRUNCATE TABLE t_category;
TRUNCATE TABLE t_user;

-- ---------------------------------------------------------------------
-- 一、用户数据（密码 = 123456 的 BCrypt 密文，前缀 2a 兼容 Spring Security）
-- ---------------------------------------------------------------------
INSERT INTO t_user (id, username, password, real_name, phone, role, status) VALUES
(1, 'admin',     '$2a$10$OQuLbzoZQa5lhOwyKY1/9ePEHykqyVxvwrrPPoMS5qkU/RMNVVqdO', '系统管理员', '13800000001', 'ADMIN',    1),
(2, 'staff1',    '$2a$10$OQuLbzoZQa5lhOwyKY1/9ePEHykqyVxvwrrPPoMS5qkU/RMNVVqdO', '店员小李',   '13800000002', 'STAFF',    1),
(3, 'staff2',    '$2a$10$OQuLbzoZQa5lhOwyKY1/9ePEHykqyVxvwrrPPoMS5qkU/RMNVVqdO', '店员小王',   '13800000003', 'STAFF',    1),
(4, 'customer1', '$2a$10$OQuLbzoZQa5lhOwyKY1/9ePEHykqyVxvwrrPPoMS5qkU/RMNVVqdO', '顾客张三',   '13900000001', 'CUSTOMER', 1),
(5, 'customer2', '$2a$10$OQuLbzoZQa5lhOwyKY1/9ePEHykqyVxvwrrPPoMS5qkU/RMNVVqdO', '顾客李四',   '13900000002', 'CUSTOMER', 1);

-- ---------------------------------------------------------------------
-- 二、商品分类（3 个）
-- ---------------------------------------------------------------------
INSERT INTO t_category (id, name, sort, status) VALUES
(1, '经典咖啡', 1, 1),
(2, '风味拿铁', 2, 1),
(3, '轻乳茶与非咖啡', 3, 1);

-- ---------------------------------------------------------------------
-- 三、商品（10 个，base_price 为中杯基础价）
-- ---------------------------------------------------------------------
INSERT INTO t_product (id, category_id, name, description, base_price, image_url, status, daily_stock, sales) VALUES
(1,  1, '美式咖啡',   '经典浓缩萃取，醇厚回甘，清爽无负担',         15.00, '/images/coffee.svg', 1, 80,  0),
(2,  1, '拿铁咖啡',   '浓缩咖啡搭配丝滑蒸奶，奶香浓郁',             19.00, '/images/coffee.svg', 1, 80,  0),
(3,  1, '卡布奇诺',   '绵密奶泡与浓缩咖啡 1:1 平衡，口感蓬松',      19.00, '/images/coffee.svg', 1, 60,  0),
(4,  1, '摩卡咖啡',   '巧克力酱与浓缩咖啡融合，甜香醇厚',           22.00, '/images/coffee.svg', 1, 50,  0),
(5,  2, '生椰拿铁',   '椰浆与浓缩咖啡碰撞，清爽椰香',               21.00, '/images/coffee.svg', 1, 100, 0),
(6,  2, '香草拿铁',   '香草风味糖浆搭配丝滑牛奶，香甜柔和',         20.00, '/images/coffee.svg', 1, 60,  0),
(7,  2, '焦糖玛奇朵', '焦糖酱淋面，奶泡绵密，层次丰富',             23.00, '/images/coffee.svg', 1, 50,  0),
(8,  3, '抹茶拿铁',   '宇治抹茶与蒸奶融合，茶香清新',               22.00, '/images/coffee.svg', 1, 40,  0),
(9,  3, '巧克力可可', '浓郁热可可，入口丝滑，甜而不腻',             18.00, '/images/coffee.svg', 1, 40,  0),
(10, 3, '茉莉轻乳茶', '茉莉茶香搭配轻乳，清爽低负担',               16.00, '/images/coffee.svg', 1, 70,  0);

-- ---------------------------------------------------------------------
-- 四、规格组（固定三组）
-- ---------------------------------------------------------------------
INSERT INTO t_spec_group (id, code, name, sort) VALUES
(1, 'CUP_SIZE',    '杯型', 1),
(2, 'TEMPERATURE', '温度', 2),
(3, 'SUGAR',       '糖度', 3);

-- ---------------------------------------------------------------------
-- 五、规格选项（大杯加价 3 元，其余选项不加价；后台可维护）
-- ---------------------------------------------------------------------
INSERT INTO t_spec_option (id, group_id, name, extra_price, sort, status) VALUES
-- 杯型
(1, 1, '中杯', 0.00, 1, 1),
(2, 1, '大杯', 3.00, 2, 1),
-- 温度
(3, 2, '冰', 0.00, 1, 1),
(4, 2, '热', 0.00, 2, 1),
-- 糖度
(5, 3, '无糖', 0.00, 1, 1),
(6, 3, '三分', 0.00, 2, 1),
(7, 3, '五分', 0.00, 3, 1),
(8, 3, '七分', 0.00, 4, 1),
(9, 3, '全糖', 0.00, 5, 1);

-- ---------------------------------------------------------------------
-- 六、优惠券（满减券 + 折扣券）
-- ---------------------------------------------------------------------
INSERT INTO t_coupon (id, name, type, threshold, discount_value, total_count, received_count, start_time, end_time, status) VALUES
(1, '满 30 减 5 元券',  'FULL_REDUCE', 30.00, 5.00,  1000, 0, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1),
(2, '八折畅享券',       'DISCOUNT',    20.00, 0.80,  1000, 0, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1),
(3, '新客满 15 减 3 元', 'FULL_REDUCE', 15.00, 3.00,  0,    0, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1);

SET FOREIGN_KEY_CHECKS = 1;
-- =====================================================================
-- 初始化数据完成
-- =====================================================================
