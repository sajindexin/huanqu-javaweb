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

## 用户与系统管理

本模块提供注册登录、个人资料、站内通知、账号管理、物品审核、举报处理、分类和统计。账号入口在 `frontend/app.js`，管理后台在 `frontend/admin.js`。后台从 `GET /api/admin/dashboard` 获取审核和分类数据，可独立于置换广场运行。

### 本地运行

1. 准备 JDK 17、Maven 3.9 和 MySQL 8。创建空库 `swap_course`，使用环境变量 `DB_USER`、`DB_PASSWORD` 配置该库的连接账号。可选变量包括 `DB_HOST`、`DB_PORT`、`DB_NAME`。
2. 在项目根目录运行 `mvn spring-boot:run`，打开 http://127.0.0.1:18088/ 。接口文档在 `/doc.html`。
3. 默认仅供本机演示。空库首次启动会创建演示管理员 `admin` 和普通用户 `lin`，演示密码为 `Swap2026`。请勿将演示环境开放到公网。若要跳过演示数据，首次启动前设置 `SWAP_DEMO=false` 和至少 8 位的 `SWAP_ADMIN_PASSWORD`。已初始化的库不会自动重置密码。

### 集成测试

Windows 上将 `MYSQL_HOME` 指向包含 `bin/mysqld.exe` 的 MySQL 安装目录。用户目录含中文时，把 `SWAP_DATA_HOME` 指向可写的纯英文目录。运行 `mvn test`，测试会启动独立 MySQL 实例，不使用上面的业务库。
