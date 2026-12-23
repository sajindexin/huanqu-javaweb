-- =====================================================================
-- 工作三：物品置换与交易管理模块 —— 数据库表结构（MySQL 8 / InnoDB / utf8mb4）
-- 对应源码：backend/src/main/java/campus 下的 entity / mapper
-- 包含四张表：
--   1. offers  置换申请表
--   2. deals   置换订单表
--   3. reviews 交易评价表
--   4. notices 消息通知表
-- 说明：本表仅摘录本模块负责的表；users / items / categories 等
--       基础表属于其他模块，未在此重复列出。
-- =====================================================================

-- 1. 置换申请表：记录一次“用某件物品换某件物品”的申请及留言、快照信息
CREATE TABLE IF NOT EXISTS offers(
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  offered BIGINT NOT NULL,            -- 申请人拿出的物品（items.id）
  wanted BIGINT NOT NULL,             -- 申请人想换的物品（items.id）
  note VARCHAR(240) NOT NULL,         -- 置换留言（见面时间、地点等）
  status VARCHAR(20) DEFAULT 'WAITING', -- WAITING / ACCEPTED / REFUSED / WITHDRAWN / EXPIRED
  created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  give_title VARCHAR(48),             -- 申请人物品标题快照
  want_title VARCHAR(48),             -- 对方物品标题快照
  give_place VARCHAR(36),             -- 申请人物品地点快照
  want_place VARCHAR(36),             -- 对方物品地点快照
  give_img VARCHAR(120),              -- 申请人物品封面快照
  want_img VARCHAR(120),              -- 对方物品封面快照
  CHECK(offered<>wanted),
  FOREIGN KEY (offered) REFERENCES items(id),
  FOREIGN KEY (wanted) REFERENCES items(id),
  INDEX idx_offers (status,offered,wanted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 置换订单表：申请被同意后生成，记录双方确认状态与交易进度
CREATE TABLE IF NOT EXISTS deals(
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  offer_id BIGINT NOT NULL UNIQUE,    -- 关联的置换申请（offers.id）
  a_ok BIT(1) DEFAULT FALSE,           -- 发起方是否已确认收到
  b_ok BIT(1) DEFAULT FALSE,          -- 接收方是否已确认收到
  status VARCHAR(16) DEFAULT 'ACTIVE', -- ACTIVE / DONE / CANCELLED
  created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  finished TIMESTAMP NULL,
  FOREIGN KEY (offer_id) REFERENCES offers(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 交易评价表：订单完成后，双方互评，1~5 星 + 文字评价
CREATE TABLE IF NOT EXISTS reviews(
  deal_id BIGINT,
  author BIGINT,                      -- 评价人（users.id）
  recipient BIGINT NOT NULL,          -- 被评价人（users.id）
  stars INT NOT NULL CHECK(stars BETWEEN 1 AND 5),
  content VARCHAR(240) NOT NULL,
  created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY(deal_id,author),
  FOREIGN KEY (deal_id) REFERENCES deals(id),
  FOREIGN KEY (author) REFERENCES users(id),
  FOREIGN KEY (recipient) REFERENCES users(id),
  INDEX idx_reviews (recipient,created)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 消息通知表：交易各节点（新申请、同意/拒绝/撤销、订单确认、完成、评价等）产生的站内信
CREATE TABLE IF NOT EXISTS notices(
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,                     -- 接收人（users.id）
  body VARCHAR(400) NOT NULL,         -- 通知内容
  seen BIT(1) DEFAULT FALSE,          -- 是否已读
  created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_notices (user_id,seen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
