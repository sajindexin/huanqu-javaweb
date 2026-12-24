-- =====================================================================
-- 工作二：二手物品管理模块 —— 数据库表结构（MySQL 8 / InnoDB / utf8mb4）
-- 对应源码：backend/src/main/java/campus 下的 entity / mapper / service
-- 包含五张表：
--   1. items        物品表（成色、地点、换物心愿、审核状态等）
--   2. categories   分类表
--   3. item_images  物品多图表（item_id + seq 联合主键，seq=0 为封面）
--   4. favorites    收藏表（user_id + item_id 联合主键）
--   5. reports      举报表（对违规物品的举报与处理结果）
-- 说明：users / media 属于账号模块，reviews / offers 等属于交易模块，
--       完整建表脚本见 database/schema.sql，本文件仅摘录本模块负责的表。
-- =====================================================================

-- 1. 物品表：发布时写入成色、见面地点、换物心愿，编辑后重新进入 PENDING 审核
CREATE TABLE IF NOT EXISTS items(
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,               -- 发布者（users.id），物品不可转移所有人
  category_id BIGINT NOT NULL,            -- 分类（categories.id）
  title VARCHAR(48) NOT NULL,
  description VARCHAR(800) NOT NULL,
  wish VARCHAR(80) NOT NULL,              -- 想换什么（交换条件）
  quality VARCHAR(12) NOT NULL,           -- 全新 / 几乎全新 / 九成新 / 八成新 / 有使用痕迹
  location VARCHAR(36) NOT NULL,          -- 见面地点，支持按地点模糊筛选
  status VARCHAR(20) NOT NULL,            -- PENDING / LIVE / REJECTED / OFF / LOCKED / SWAPPED / DELETED
  reason VARCHAR(160) DEFAULT '',         -- 审核退回原因
  created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (owner_id) REFERENCES users(id),
  FOREIGN KEY (category_id) REFERENCES categories(id),
  INDEX idx_items (status,category_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 分类表：分类名唯一，已有物品引用的分类不能直接删除
CREATE TABLE IF NOT EXISTS categories(
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(14) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 物品多图表：一件物品最多 5 张图，按 seq 排列，序号 0 作为封面
CREATE TABLE IF NOT EXISTS item_images(
  item_id BIGINT, seq INT, url VARCHAR(120) NOT NULL, PRIMARY KEY(item_id,seq),
  FOREIGN KEY (item_id) REFERENCES items(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 收藏表：同一用户对同一物品只能收藏一次，再次点击取消收藏
CREATE TABLE IF NOT EXISTS favorites(
  user_id BIGINT, item_id BIGINT, created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY(user_id,item_id),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (item_id) REFERENCES items(id),
  INDEX idx_favorites (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. 举报表：同一用户对同一物品只能有一条 OPEN 举报，管理员处理后写入结果
CREATE TABLE IF NOT EXISTS reports(
  id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL, reason VARCHAR(240) NOT NULL, status VARCHAR(16) DEFAULT 'OPEN',
  reply VARCHAR(160), handler BIGINT, created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (item_id) REFERENCES items(id),
  FOREIGN KEY (handler) REFERENCES users(id),
  INDEX idx_reports (status,item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
