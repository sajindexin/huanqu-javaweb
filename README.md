# huanqu-javaweb
换趣项目 JavaWeb

## 模块目录（工作三：物品置换与交易管理）

| 目录 | 内容 |
| --- | --- |
| `backend/src/main/java/campus/` | 后端源码：controller / service / entity / mapper |
| `frontend/` | 前端逻辑片段（置换申请、订单、评价、消息通知） |
| `database/` | 本模块四张表的建表 SQL（offers / deals / reviews / notices） |
| `docs/` | 模块说明文档、课程报告、验收截图 |

## 后端文件清单

- `controller/TradeController.java`：申请、订单、评价 REST 接口
- `service/TradeService.java`：申请 / 订单 / 评价业务规则与事务边界
- `service/ExchangeSupport.java`：通知写入、申请创建、并发加锁、失效处理
- `service/Rules.java`：服务层公共断言
- `entity/Offer.java`、`entity/Deal.java`、`entity/Notice.java`：置换申请、订单、通知实体
- `mapper/OfferMapper.java`、`mapper/DealMapper.java`、`mapper/NoticeMapper.java`：数据访问层

详细说明见 [`docs/模块说明.md`](docs/模块说明.md)。

## 二手物品管理（工作二）

本模块负责闲置物品的发布、广场浏览与个人管理：支持多图发布并记录成色和交换条件，支持分类浏览及按成色、地点筛选，支持收藏切换、上下架与删除，编辑后重新送审并使相关待处理申请失效。

| 分层 | 文件 |
| --- | --- |
| controller | `backend/src/main/java/campus/controller/MarketController.java` |
| service | `backend/src/main/java/campus/service/MarketService.java` |
| entity / mapper | `entity/Item.java`、`entity/Category.java`、`mapper/ItemMapper.java`、`mapper/CategoryMapper.java` |
| 数据库 | `database/item-schema.sql`（items / categories / item_images / favorites / reports） |
| 前端片段 | `frontend/item-market.js`（广场、筛选、详情、发布编辑、收藏与管理） |
| 集成测试 | `backend/src/test/java/campus/ItemMarketTest.java` |

详细说明见 [`docs/二手物品管理说明.md`](docs/二手物品管理说明.md)。

### 工作二验收材料

[二手物品管理报告](docs/报告/2-二手物品管理.docx)

| 验收环节 | 页面截图 | 核对内容 |
| --- | --- | --- |
| 分类浏览与筛选 | [置换广场](docs/验收截图/home.png) | 分类入口、成色筛选、搜索框与物品卡片上的成色、换物心愿和地点 |
| 分页浏览 | [最后一页](docs/验收截图/page5.png) | 每页 8 件、共 5 页 40 件的分页结果 |

报告中的 16 项测试对应完整项目的 `PlatformTest`；本仓库的 [ItemMarketTest](backend/src/test/java/campus/ItemMarketTest.java) 包含 4 组二手物品管理集成测试，覆盖组合筛选、多图发布、审核可见性、收藏与举报、上下架、编辑重审及申请失效。运行方式与 `AccountAdminTest` 相同。

## 用户与系统管理

本模块提供注册登录、个人资料、站内通知、账号管理、物品审核、举报处理、分类和统计。账号入口在 `frontend/app.js`，管理后台在 `frontend/admin.js`。后台从 `GET /api/admin/dashboard` 获取审核和分类数据，可独立于置换广场运行。

### 工作一验收材料

[用户与系统管理报告](docs/报告/1-用户与系统管理.docx)

| 验收环节 | 页面截图 | 核对内容 |
| --- | --- | --- |
| 账号注册与登录 | [注册](docs/验收截图/register.png) · [登录](docs/验收截图/login.png) | 注册时填写昵称、账号和密码，登录时使用账号和密码 |
| 个人资料 | [个人中心](docs/验收截图/profile.png) · [编辑资料](docs/验收截图/补充-profile.png) | 查看昵称与账号，修改简介或更换头像 |
| 物品审核 | [审核队列](docs/验收截图/admin.png) · [补充截图](docs/验收截图/补充-admin.png) | 查看待审核数量及通过、退回操作入口 |
| 数据统计 | [分类分布](docs/验收截图/stats.png) · [补充截图](docs/验收截图/补充-stats.png) | 对照各分类在架数量与后台在架总数 |

报告与截图来自完整项目的验收记录，截图中的数据随演示场次变化。报告中的 16 项测试对应完整项目的 `PlatformTest`。本仓库的 [AccountAdminTest](backend/src/test/java/campus/AccountAdminTest.java) 包含 5 项用户与系统管理集成测试。

### 本地运行

1. 准备 JDK 17、Maven 3.9 和 MySQL 8。创建空库 `swap_course`，使用环境变量 `DB_USER`、`DB_PASSWORD` 配置该库的连接账号。可选变量包括 `DB_HOST`、`DB_PORT`、`DB_NAME`。
2. 在项目根目录运行 `mvn spring-boot:run`，打开 http://127.0.0.1:18088/ 。接口文档在 `/doc.html`。
3. 默认仅供本机演示。空库首次启动会创建演示管理员 `admin` 和普通用户 `lin`，演示密码为 `Swap2026`。请勿将演示环境开放到公网。若要跳过演示数据，首次启动前设置 `SWAP_DEMO=false` 和至少 8 位的 `SWAP_ADMIN_PASSWORD`。已初始化的库不会自动重置密码。

### 集成测试

Windows 上将 `MYSQL_HOME` 指向包含 `bin/mysqld.exe` 的 MySQL 安装目录。用户目录含中文时，把 `SWAP_DATA_HOME` 指向可写的纯英文目录。运行 `mvn test`，测试会启动独立 MySQL 实例，不使用上面的业务库。
