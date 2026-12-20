-- =====================================================================
-- 连锁咖啡点单系统 · 建表脚本
-- MySQL 8.0+ / InnoDB / utf8mb4
-- 字符集：utf8mb4，排序规则：utf8mb4_0900_ai_ci
-- =====================================================================

CREATE DATABASE IF NOT EXISTS coffee_shop
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE coffee_shop;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 1. 用户表（顾客 / 店员 / 管理员统一登录）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_user;
CREATE TABLE t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '姓名/昵称',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    role        VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER' COMMENT '角色：CUSTOMER 顾客 / STAFF 店员 / ADMIN 管理员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 禁用',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB COMMENT = '用户表';

-- ---------------------------------------------------------------------
-- 2. 商品分类表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_category;
CREATE TABLE t_category (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50) NOT NULL COMMENT '分类名称',
    sort        INT         NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name)
) ENGINE = InnoDB COMMENT = '商品分类表';

-- ---------------------------------------------------------------------
-- 3. 商品表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_product;
CREATE TABLE t_product (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    category_id     BIGINT        NOT NULL COMMENT '分类 id',
    name            VARCHAR(80)   NOT NULL COMMENT '商品名称',
    description     VARCHAR(500)  DEFAULT NULL COMMENT '商品简介',
    base_price      DECIMAL(10,2) NOT NULL COMMENT '基础价格（中杯/默认规格价格）',
    image_url       VARCHAR(255)  DEFAULT NULL COMMENT '图片地址',
    status          TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1 上架 / 0 下架',
    daily_stock     INT           NOT NULL DEFAULT 0 COMMENT '每日库存，0 表示售罄',
    sales           INT           NOT NULL DEFAULT 0 COMMENT '累计销量',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_product_category (category_id),
    KEY idx_product_status (status),
    KEY idx_product_name (name)
) ENGINE = InnoDB COMMENT = '商品表';

-- ---------------------------------------------------------------------
-- 4. 规格组表（固定三组：杯型 / 温度 / 糖度，后台维护不写死）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_spec_group;
CREATE TABLE t_spec_group (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    code          VARCHAR(30) NOT NULL COMMENT '规格组编码：CUP_SIZE 杯型 / TEMPERATURE 温度 / SUGAR 糖度',
    name          VARCHAR(30) NOT NULL COMMENT '规格组名称',
    sort          INT         NOT NULL DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (id),
    UNIQUE KEY uk_spec_group_code (code)
) ENGINE = InnoDB COMMENT = '规格组表';

-- ---------------------------------------------------------------------
-- 5. 规格选项表（选项与加价后台维护）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_spec_option;
CREATE TABLE t_spec_option (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    group_id      BIGINT        NOT NULL COMMENT '所属规格组 id',
    name          VARCHAR(30)   NOT NULL COMMENT '选项名称',
    extra_price   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '加价金额',
    sort          INT           NOT NULL DEFAULT 0 COMMENT '排序',
    status        TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用',
    PRIMARY KEY (id),
    KEY idx_spec_option_group (group_id)
) ENGINE = InnoDB COMMENT = '规格选项表';

-- ---------------------------------------------------------------------
-- 6. 购物车表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_cart;
CREATE TABLE t_cart (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id           BIGINT        NOT NULL COMMENT '顾客 id',
    product_id        BIGINT        NOT NULL COMMENT '商品 id',
    spec_option_ids   VARCHAR(100)  NOT NULL COMMENT '规格选项 id 列表，英文逗号分隔',
    spec_text         VARCHAR(200)  NOT NULL COMMENT '规格文本快照，如 大杯/冰/五分糖',
    unit_price        DECIMAL(10,2) NOT NULL COMMENT '成交单价快照（基础价 + 规格加价）',
    quantity          INT           NOT NULL DEFAULT 1 COMMENT '数量',
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_user_product_spec (user_id, product_id, spec_option_ids),
    KEY idx_cart_user (user_id)
) ENGINE = InnoDB COMMENT = '购物车表';

-- ---------------------------------------------------------------------
-- 7. 订单表
-- 状态：PENDING_PAYMENT 待支付 / PAID 已支付 / MAKING 制作中
--       / COMPLETED 已完成 / CANCELLED 已取消
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_order;
CREATE TABLE t_order (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no          VARCHAR(32)   NOT NULL COMMENT '订单号',
    user_id           BIGINT        NOT NULL COMMENT '顾客 id',
    total_amount      DECIMAL(10,2) NOT NULL COMMENT '商品总金额',
    discount_amount   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额',
    pay_amount        DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    status            VARCHAR(20)   NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
    remark            VARCHAR(255)  DEFAULT NULL COMMENT '订单备注',
    pickup_no         VARCHAR(10)   DEFAULT NULL COMMENT '当日取餐号，支付后生成',
    coupon_id         BIGINT        DEFAULT NULL COMMENT '使用的优惠券 id',
    cancel_reason     VARCHAR(255)  DEFAULT NULL COMMENT '取消原因',
    called            TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已叫号：1 是 / 0 否',
    expire_time       DATETIME      DEFAULT NULL COMMENT '支付截止时间（下单后 15 分钟）',
    pay_time          DATETIME      DEFAULT NULL COMMENT '支付时间',
    accept_time       DATETIME      DEFAULT NULL COMMENT '接单时间',
    complete_time     DATETIME      DEFAULT NULL COMMENT '完成时间',
    cancel_time       DATETIME      DEFAULT NULL COMMENT '取消时间',
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_user (user_id),
    KEY idx_order_status (status),
    KEY idx_order_created (created_at),
    KEY idx_order_pickup (pickup_no)
) ENGINE = InnoDB COMMENT = '订单表';

-- ---------------------------------------------------------------------
-- 8. 订单明细表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_order_item;
CREATE TABLE t_order_item (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id          BIGINT        NOT NULL COMMENT '订单 id',
    product_id        BIGINT        NOT NULL COMMENT '商品 id',
    product_name      VARCHAR(80)   NOT NULL COMMENT '商品名称快照',
    image_url         VARCHAR(255)  DEFAULT NULL COMMENT '商品图片快照',
    spec_option_ids   VARCHAR(100)  NOT NULL COMMENT '规格选项 id 列表',
    spec_text         VARCHAR(200)  NOT NULL COMMENT '规格文本快照',
    unit_price        DECIMAL(10,2) NOT NULL COMMENT '单价快照',
    quantity          INT           NOT NULL COMMENT '数量',
    subtotal          DECIMAL(10,2) NOT NULL COMMENT '小计金额',
    PRIMARY KEY (id),
    KEY idx_order_item_order (order_id)
) ENGINE = InnoDB COMMENT = '订单明细表';

-- ---------------------------------------------------------------------
-- 9. 支付记录表（同一订单唯一，防重复支付）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_payment;
CREATE TABLE t_payment (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    payment_no    VARCHAR(32)   NOT NULL COMMENT '支付单号',
    order_id      BIGINT        NOT NULL COMMENT '订单 id',
    order_no      VARCHAR(32)   NOT NULL COMMENT '订单号',
    amount        DECIMAL(10,2) NOT NULL COMMENT '支付金额',
    pay_method    VARCHAR(20)   NOT NULL DEFAULT 'ALIPAY' COMMENT '支付方式：ALIPAY 支付宝 / WECHAT 微信 / BALANCE 余额（模拟）',
    status        VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT '支付状态：SUCCESS 成功',
    pay_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '支付时间',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_no (payment_no),
    UNIQUE KEY uk_payment_order (order_id),
    KEY idx_payment_order_no (order_no),
    KEY idx_payment_time (pay_time)
) ENGINE = InnoDB COMMENT = '支付记录表';

-- ---------------------------------------------------------------------
-- 10. 优惠券表
-- type：FULL_REDUCE 满减券 / DISCOUNT 折扣券
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_coupon;
CREATE TABLE t_coupon (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    name            VARCHAR(80)   NOT NULL COMMENT '优惠券名称',
    type            VARCHAR(20)   NOT NULL COMMENT '类型：FULL_REDUCE 满减 / DISCOUNT 折扣',
    threshold       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛（满多少元可用，折扣券同样适用）',
    discount_value  DECIMAL(10,2) NOT NULL COMMENT '满减：减免金额；折扣：折扣率，如 0.80 表示八折',
    total_count     INT           NOT NULL DEFAULT 0 COMMENT '发行总量，0 表示不限量',
    received_count  INT           NOT NULL DEFAULT 0 COMMENT '已领取数量',
    start_time      DATETIME      NOT NULL COMMENT '生效时间',
    end_time        DATETIME      NOT NULL COMMENT '失效时间',
    status          TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1 上架可领 / 0 下架',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_coupon_status (status)
) ENGINE = InnoDB COMMENT = '优惠券表';

-- ---------------------------------------------------------------------
-- 11. 用户优惠券表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_user_coupon;
CREATE TABLE t_user_coupon (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT      NOT NULL COMMENT '用户 id',
    coupon_id     BIGINT      NOT NULL COMMENT '优惠券 id',
    status        VARCHAR(20) NOT NULL DEFAULT 'UNUSED' COMMENT '状态：UNUSED 未使用 / USED 已使用 / EXPIRED 已过期',
    order_id      BIGINT      DEFAULT NULL COMMENT '使用的订单 id',
    received_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
    used_at       DATETIME    DEFAULT NULL COMMENT '使用时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_coupon (user_id, coupon_id),
    KEY idx_uc_user_status (user_id, status)
) ENGINE = InnoDB COMMENT = '用户优惠券表';

SET FOREIGN_KEY_CHECKS = 1;
-- =====================================================================
-- 建表完成
-- =====================================================================
