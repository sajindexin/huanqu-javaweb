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
