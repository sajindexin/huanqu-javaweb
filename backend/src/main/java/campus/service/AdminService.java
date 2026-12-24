package campus.service;

import static campus.service.Rules.*;

import campus.config.Access;
import campus.entity.*;
import campus.mapper.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.io.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 平台管理业务规则与事务边界。 */
@Service
public class AdminService {
  private static final Logger log = LoggerFactory.getLogger(AdminService.class);

  private final ItemMapper items;
  private final CategoryMapper categories;
  private final UserMapper users;
  private final Access access;
  private final ExchangeSupport support;
  private final DealMapper deals;
  private final OfferMapper offers;

  public AdminService(
      ItemMapper items,
      CategoryMapper categories,
      UserMapper users,
      Access access,
      ExchangeSupport support,
      DealMapper deals,
      OfferMapper offers) {
    this.items = items;
    this.categories = categories;
    this.users = users;
    this.access = access;
    this.support = support;
    this.deals = deals;
    this.offers = offers;
  }

  private void saveCategory(Long id, Map<String, Object> body) {
    Category c = new Category();
    c.name = field(body, "name", 14);
    c.id = id;
    if (id == null) categories.insert(c);
    else check(categories.updateById(c) == 1, "分类不存在");
  }

  /** 统计、用户及审核队列。管理员、审核员、运营可查看。 */
  public Object dashboard(long uid) {
    allow(access.admin(uid) || access.auditor(uid) || access.operator(uid));
    return Map.of(
        "users", users.accounts(),
        "items", items.auditQueue(uid),
        "reports", items.reports(),
        "categories", categories.selectList(Wrappers.<Category>query().orderByAsc("id")),
        "done", deals.selectCount(Wrappers.<Deal>query().eq("status", "DONE")),
        "active", deals.selectCount(Wrappers.<Deal>query().eq("status", "ACTIVE")),
        "offers", offers.selectCount(null));
  }

  /** 处理 users、items、reports 或 categories，具体操作见接口说明。 */
  @Transactional
  public void handle(long uid, String type, long id, Map<String, Object> body) {
    support.lock();
    String action = field(body, "action", 16);
    switch (type) {
      case "users" -> {
        allow(access.admin(uid));
        allow(!access.admin(id));
        boolean enable = action.equals("enable");
        check(enable || action.equals("disable"), "账号操作无效");
        if (!enable) {
          check(
              items.selectCount(Wrappers.<Item>query().eq("owner_id", id).eq("status", "LOCKED"))
                  == 0,
              "请先处理进行中的订单");
          for (var row : items.liveItems(id)) support.expire(row);
        }
        check(users.setEnabled(enable, id) == 1, "账号不存在");
        log.info("后台账号操作 操作人={} 账号={} {}", uid, id, enable ? "启用" : "禁用");
      }
      case "items" -> {
        allow(access.auditor(uid));
        var item = require(items.selectById(id));
        boolean approve = action.equals("approve");
        check("PENDING".equals(item.status) || ("LIVE".equals(item.status) && !approve), "当前无法审核");
        check(approve || action.equals("reject"), "操作无效");
        moderate(id, approve, approve ? "审核通过" : field(body, "reason", 160));
        log.info("审核物品 {} 结果={} 操作人={}", id, approve ? "通过" : "驳回", uid);
      }
      case "reports" -> {
        allow(access.auditor(uid));
        var r = require(items.openReport(id));
        String reply = field(body, "reason", 160);
        boolean remove = action.equals("remove");
        check(remove || action.equals("dismiss"), "操作无效");
        if (remove) {
          long item = num(r, "item_id");
          var state = require(items.selectById(item)).status;
          check(!"LOCKED".equals(state), "交易进行中，暂不可下架");
          if (!Set.of("DELETED", "SWAPPED").contains(state)) moderate(item, false, reply);
        }
        items.resolve(remove ? "UPHELD" : "DISMISSED", uid, reply, id);
        support.notify(num(r, "user_id"), "举报 #" + id + (remove ? " 已采纳。" : " 未采纳。") + reply);
        log.info("处理举报 {} 结果={} 操作人={}", id, remove ? "采纳" : "驳回", uid);
      }
      case "categories" -> {
        allow(access.operator(uid));
        switch (action) {
          case "add" -> saveCategory(null, body);
          case "edit" -> saveCategory(id, body);
          case "delete" -> {
            check(
                items.selectCount(Wrappers.<Item>query().eq("category_id", id)) == 0,
                "分类已有关联物品，无法删除");
            categories.deleteById(id);
          }
          default -> throw new IllegalArgumentException();
        }
        log.info("分类管理 操作人={} 分类={} 动作={}", uid, id, action);
      }
      default -> throw new IllegalArgumentException();
    }
  }

  void moderate(long id, boolean approve, String reason) {
    var item = require(items.selectById(id));
    if (!approve) support.expire(id);
    items.moderate(approve ? "LIVE" : "REJECTED", approve ? "" : reason, id);
    support.notify(item.ownerId, "「" + item.title + "」" + (approve ? "" : "已退回。") + reason);
  }
}
