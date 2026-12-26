# 连锁咖啡点单系统

参考瑞幸咖啡自提模式，实现顾客端、店员端、管理端三端独立界面的连锁咖啡点单系统。顾客可浏览商品、下单、模拟支付并查看制作进度；店员可接单、制作、完成、叫号并处理取消申请；管理员可维护商品、分类、规格、账号、优惠券，查看全部订单、支付记录与销售看板。

## 一、技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.5、MyBatis-Plus 3.5、MySQL 8.0、JWT（jjwt）、BCrypt、Spring Scheduling |
| 前端 | Vue 3、Vite 5、Vue Router 4、Pinia、Element Plus、Axios |
| 部署 | Docker、Docker Compose、Nginx |

## 二、目录结构

```
coffee-order-system
├── backend/                # Spring Boot 后端
│   ├── src/main/java/com/coffee
│   │   ├── common/         # 统一响应、异常、常量
│   │   ├── config/         # MyBatis-Plus、跨域、密码、静态资源
│   │   ├── security/       # JWT、登录拦截器、角色注解、用户上下文
│   │   ├── entity/         # 实体
│   │   ├── mapper/         # Mapper
│   │   ├── dto/            # 请求与响应对象
│   │   ├── service/        # 业务逻辑
│   │   ├── controller/     # 接口
│   │   └── task/           # 超时定时任务
│   └── src/main/resources/application.yml
├── frontend/               # Vue 3 前端
│   ├── src/
│   │   ├── layouts/        # 三端布局
│   │   ├── views/customer  # 顾客端
│   │   ├── views/staff     # 店员端
│   │   ├── views/admin     # 管理端
│   │   ├── router/ stores/ utils/ components/
│   └── nginx.conf
├── sql/
│   ├── schema.sql          # 建表脚本
│   └── data.sql            # 初始化数据（3 分类、10 商品、规格、优惠券）
├── docker-compose.yml
└── README.md
```

## 三、本地启动步骤

### 1. 准备数据库

确保本机已安装并启动 MySQL 8.0，依次执行：

```bash
mysql -uroot -p < sql/schema.sql
mysql -uroot -p < sql/data.sql
```

### 2. 修改后端配置

打开 `backend/src/main/resources/application.yml`，将数据源密码改成本机 MySQL 的 root 密码：

```yaml
spring:
  datasource:
    username: root
    password: 你的密码
```

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务地址：`http://localhost:8080`，接口统一前缀 `/api`。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端访问地址：`http://localhost:5173`。开发环境已配置代理，`/api` 请求自动转发到 `http://localhost:8080`。

## 四、三端地址与测试账号

所有测试账号密码均为 **123456**。

| 角色 | 账号 | 登录后入口 |
| --- | --- | --- |
| 管理员 | admin | `http://localhost:5173/admin/dashboard` |
| 店员 | staff1、staff2 | `http://localhost:5173/staff/queue` |
| 顾客 | customer1、customer2 | `http://localhost:5173/customer/menu` |

以上为本地开发地址。使用 Docker 部署后，三端使用同一个访问地址（本地为 `http://localhost`，当前云端演示环境为 `http://43.139.5.112`），入口路径保持不变：

- 顾客端：`/customer/menu`
- 店员端：`/staff/queue`
- 管理端：`/admin/dashboard`

## 五、功能完成情况

### 必做部分

- 账号与权限：三角色统一登录、管理员维护员工账号并分配角色、顾客注册与资料修改、菜单与操作权限由后端拦截器校验。
- 商品与规格：商品增删改查与上下架、分类筛选/名称搜索/分页、杯型/温度/糖度三组规格、选项与加价后台维护、选规格实时算价、购物车与订单记录规格。
- 点单下单：分类浏览、搜索分页、规格数量加购、购物车多商品改数量删除清空实时合计、提交订单可填备注、模拟支付。
- 订单与制作：顾客订单列表与详情、待支付取消、已支付未接单申请取消、店员接单与完成、状态机严格校验禁止跨状态、支付后生成当日取餐号。
- 订单管理：管理端按状态/日期/顾客筛选分页、订单详情与各状态时间节点。

### 大二必做部分

- 支付：支付成功生成支付记录（支付单号、订单号、金额、方式、时间），管理端按日期查询，同一订单不可重复支付（数据库唯一约束 + 状态校验），下单 15 分钟未支付定时自动取消。
- 部署：提供 Docker Compose 一键部署，三端可通过服务器地址的 80 端口直接访问；绑定域名与 HTTPS 的说明见「七、Docker 部署」。

### 加分项（全部完成）

1. 每日库存：条件更新扣减不超卖，售罄不可下单，取消回滚。
2. 优惠券：满减券与折扣券，下单可领可用，取消归还。
3. 销售看板：订单数、销售额、热销前五、时段分布。
4. 商品图片上传与本地存储。
5. 一键叫号，顾客端弹窗提示“请取餐”。

## 六、接口清单

### 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/auth/login | 统一登录 |
| POST | /api/auth/register | 顾客注册 |

### 用户与账号

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/users/page | 分页查询账号（管理员） |
| POST | /api/users/save | 新增/编辑账号（管理员） |
| PUT | /api/users/{id}/status/{status} | 启用/禁用（管理员） |
| DELETE | /api/users/{id} | 删除账号（管理员） |
| PUT | /api/users/profile | 修改个人资料 |
| GET | /api/users/current | 当前登录人信息 |

### 分类

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/categories | 分类列表 |
| POST | /api/categories/save | 新增/编辑（管理员） |
| DELETE | /api/categories/{id} | 删除（管理员） |

### 商品

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/products/page | 管理端分页（管理员） |
| GET | /api/products/customer/page | 顾客端分页 |
| GET | /api/products/{id} | 商品详情 |
| POST | /api/products/save | 新增/编辑（管理员） |
| PUT | /api/products/{id}/status/{status} | 上下架（管理员） |
| DELETE | /api/products/{id} | 删除（管理员） |

### 规格

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/specs/groups | 规格组与选项 |
| POST | /api/specs/options/save | 新增/编辑选项（管理员） |
| DELETE | /api/specs/options/{id} | 删除选项（管理员） |

### 购物车

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/cart | 查看购物车与合计 |
| POST | /api/cart/add | 加入购物车 |
| PUT | /api/cart/{id} | 修改数量 |
| DELETE | /api/cart/{id} | 删除单项 |
| DELETE | /api/cart/clear | 清空 |

### 订单（顾客）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/orders/create | 提交订单 |
| GET | /api/orders/page | 我的订单分页 |
| GET | /api/orders/{id} | 订单详情 |
| PUT | /api/orders/{id}/cancel | 取消/申请取消 |

### 支付

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/payments/pay | 模拟支付 |
| GET | /api/payments/page | 支付记录分页（管理员） |

### 店员

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/staff/orders/page | 订单队列分页 |
| GET | /api/staff/orders/{id} | 订单详情 |
| PUT | /api/staff/orders/{id}/accept | 接单 |
| PUT | /api/staff/orders/{id}/complete | 完成 |
| PUT | /api/staff/orders/{id}/call | 叫号 |
| PUT | /api/staff/orders/{id}/cancel/agree | 同意取消 |
| PUT | /api/staff/orders/{id}/cancel/reject | 驳回取消 |

### 管理端订单与看板

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/admin/orders/page | 订单多条件分页 |
| GET | /api/admin/orders/{id} | 订单详情 |
| GET | /api/dashboard | 销售看板 |

### 优惠券

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/coupons/page | 优惠券分页（管理员） |
| POST | /api/coupons/save | 新增/编辑（管理员） |
| PUT | /api/coupons/{id}/status/{status} | 上下架（管理员） |
| GET | /api/coupons/available | 可领取列表（顾客） |
| POST | /api/coupons/receive/{id} | 领取（顾客） |
| GET | /api/coupons/my | 我的优惠券（顾客） |

### 文件

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/files/upload | 图片上传（管理员） |

## 七、Docker 部署

### 1. 先配置环境变量

Docker Compose 会在项目根目录读取 `.env`。首次部署时先复制模板：

```bash
cp .env.production.example .env
```

编辑 `.env`，把下面两项改成你自己的生产值（`MYSQL_DATABASE` 默认 `coffee_shop`，一般不用改）：

| 变量 | 说明 |
| --- | --- |
| `MYSQL_ROOT_PASSWORD` | MySQL root 密码，请使用至少 12 位的强密码 |
| `JWT_SECRET` | JWT 签名密钥，请使用至少 32 位的随机字符串 |

`.env` 已被 `.gitignore` 忽略，不要提交到 Git。密码和密钥应在首次启动前设置好；`mysql-data` 数据卷初始化后再改 `.env` 中的密码，不会自动修改已有数据库中的 root 密码。

### 2. 启动

在项目根目录执行：

```bash
docker compose up -d --build
docker compose ps
```

首次启动且 `mysql-data` 数据卷为空时，MySQL 会自动执行 `sql/schema.sql` 和 `sql/data.sql` 建表并初始化测试数据；已有数据卷不会重复导入。图片上传目录使用 `upload-data` 数据卷持久化。

### 3. 访问方式与端口

- 顾客端：`http://<服务器地址>/customer/menu`
- 店员端：`http://<服务器地址>/staff/queue`
- 管理端：`http://<服务器地址>/admin/dashboard`
- 本机部署：`http://localhost`
- 当前云端演示环境：`http://43.139.5.112`（请以实际部署的服务器地址为准）

对外只暴露前端容器的 80 端口；后端 8080 与 MySQL 3306 只在 Docker 内部网络暴露，不映射到宿主机。浏览器通过前端 Nginx 的 `/api/` 反向代理访问后端，所以「三、本地启动步骤」里的 `localhost:8080`、`localhost:3306` 只适用于本地开发模式，不适用于 Docker 部署。

### 4. 域名与 HTTPS

- 在云服务器安全组放行 80 端口（若要启用 HTTPS，同时放行 443），把域名的 A 记录解析到服务器公网 IP。
- 当前 [`frontend/nginx.conf`](frontend/nginx.conf) 只有 80 端口的 HTTP 服务，`server_name _` 会接受用 IP 或域名访问。要满足「通过域名访问」，请把域名解析到服务器，并在云上反代/负载均衡或 Nginx 中配置该域名与 TLS 证书。如果用宿主机 Nginx/Caddy 终止 TLS，将 HTTPS 反代到本机 `http://127.0.0.1:80`；如果直接改 [`frontend/nginx.conf`](frontend/nginx.conf)，添加 443 server 块与证书后重建前端容器。
- 浏览器通过 `http://<服务器地址>` 上传商品图片；Nginx 已配置 `client_max_body_size 10m`，后端单文件上限为 5MB，支持 JPG/JPEG/PNG/GIF/WebP，上传文件保存在后端容器的 `/app/uploads`（`upload-data` 数据卷）。
- 修改 Nginx 配置或证书后重建前端容器：`docker compose up -d --build frontend`

当前已通过公网 IP 的 80 端口验证三端可访问。若要让验收方通过域名访问，请按上述步骤完成域名解析与证书配置，并把正式访问地址补充到交付说明中。

## 八、稳定性修复与界面优化记录

本次在保持数据库表结构、接口路径与既有业务数据兼容的前提下，完成了以下修复与改版：

### 后端稳定性与业务一致性

- 订单状态流转改为条件更新（旧状态匹配才允许变更），并发取消/接单/完成/同意或驳回取消申请只有一个请求能成功，避免重复回滚库存与越级流转。
- 取消或驳回后优惠券归还时显式清空 `order_id`、`used_at`，解除优惠券与旧订单的关联。
- 支付、支付记录写入、取餐号生成与订单状态更新放在同一事务锁内提交，修复并发重复支付、重复支付记录与当日取餐号重号。
- 已提交取消申请的订单禁止直接接单，须先同意或驳回；重复申请、重复处理会被拦截。
- 令牌校验增加账号状态与角色实时查询，禁用账号的旧令牌立即失效；禁止管理员禁用/删除自己或最后一个启用的管理员。
- 优惠券领取改为数据库原子计数并处理并发重复领取；补齐优惠券、商品、规格、账号、资料等请求参数校验与业务校验。
- 购物车按当前商品价格、分类状态、规格有效性与库存实时计算并标记失效商品，失效行不可结算；分类停用后其商品不再对顾客展示。
- 图片上传仅允许 JPG/JPEG/PNG/GIF/WebP 且不超过 5MB；补充非法 JSON、上传超限、重复键等统一异常响应。
- 新增顾客确认叫号接口 `PUT /api/orders/{id}/call/ack`，用于叫号提示确认后将 `called` 复位，店员可再次叫号。

### 前端体验与视觉

- 建立统一设计系统（暖咖色主题、字号、圆角、阴影与 Element Plus 主题覆盖），三端统一为「拾光咖啡」品牌视觉。
- 重做登录/注册、顾客点单、规格选择、购物车结算、订单列表与详情、优惠券、个人中心、店员订单看板与详情、管理端看板及全部维护页面。
- 增加响应式布局：顾客端移动端底部导航，管理端/店员端移动端抽屉菜单，卡片与表格自适应。
- 修复看板日期按 UTC 取值导致凌晨显示昨天的问题；修复折扣券显示为「0.8 折」的问题。
- 结算弹窗打开时重新加载优惠券，仅展示有效期内且已启用的可用券；修改/删除购物车或切换券后实时重算应付金额并清理失效选择。
- 顾客与店员页面改为静默轮询，不再整页闪烁；订单详情支持支付倒计时与已叫号确认，避免重复弹窗，确认取餐后店员可再次叫号。
- 个人资料保存后同步顶栏用户名；注册增加确认密码与手机号校验；管理员新增账号校验密码规则；规格保存后保持当前规格组；图片上传前校验类型与大小；新增 404 页面并统一页面标题。
- 修复弹窗遮罩被页面动画包含块截断的问题，弹窗改为限高可滚动，长表单在桌面端与移动端均可完整操作。
- 生产 Nginx 增加 `client_max_body_size 10m`，使 1–5MB 图片可以正常到达后端，与前端校验和后端 5MB 限制保持一致。

### 验证

- 后端在隔离数据库完成 44 项回归断言（并发取消、并发支付、并发领券、取消申请、权限失效、优惠券归还、参数校验、库存与分类可见性等）。
- 浏览器端完成顾客下单-支付-店员接单-完成-叫号-确认取餐全流程，以及管理端全部页面、桌面端与移动端关键页面的运行检查。
