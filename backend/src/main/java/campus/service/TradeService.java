package campus.service;

import static campus.service.Rules.*;

import campus.entity.*;
import campus.mapper.*;
import java.io.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 申请和订单业务规则与事务边界。 */
@Service
public class TradeService {
  private static final Logger log = LoggerFactory.getLogger(TradeService.class);

  private final OfferMapper offers;
  private final DealMapper orders;
  private final ExchangeSupport support;

  public TradeService(OfferMapper offers, DealMapper orders, ExchangeSupport support) {
    this.offers = offers;
    this.orders = orders;
    this.support = support;
  }

  private long newDeal(long id) {
    Deal d = new Deal();
    d.offerId = id;
    orders.insert(d);
    return d.id;
  }

  /** 申请、订单和双方评价。 */
  public Object trades(long uid) {
    var deals = orders.history(uid);
    for (var d : deals) d.put("reviews", orders.reviews(num(d, "id")));
    return Map.of("deals", deals, "offers", offers.history(uid));
  }

  /** 订单详情，仅参与者可见，附双方评价。 */
  public Object deal(long uid, long id) {
    var d = require(orders.findDeal(id));
    long x = num(d, "sender"), y = num(d, "receiver");
    allow(uid == x || uid == y);
    d.put("reviews", orders.reviews(id));
    return d;
  }

  /** 创建置换申请并保存快照。 */
  @Transactional
  public Object offer(long uid, Map<String, Object> body) {
    support.lock();
    long a = num(body, "offered"), b = num(body, "wanted");
    String note = field(body, "note", 240);
    var pair = require(offers.snapshot(a, b));
    allow(num(pair, "sender") == uid && num(pair, "receiver") != uid);
    check(offers.duplicates(a, b) == 0, "这两件物品已有待处理申请");
    long id = support.createOffer(a, b, note, pair);
    support.notify(num(pair, "receiver"), "「" + pair.get("want_title") + "」收到了新的置换申请。" + note);
    log.info("发起置换申请 id={} 用户={} 物品 {}->{}", id, uid, a, b);
    return Map.of("id", id);
  }

  /** 处理申请 accept、reject、withdraw。 */
  @Transactional
  public Object decide(long uid, long id, String action) {
    support.lock();
    var o = require(offers.findOffer(id));
    long x = num(o, "sender"), y = num(o, "receiver"), a = num(o, "offered"), b = num(o, "wanted");
    allow(uid == (action.equals("withdraw") ? x : y));
    check("WAITING".equals(o.get("status")), "申请已处理");
    String title = "「" + o.get("want_title") + "」";
    if (action.equals("accept")) {
      // 只在两件物品都可用时成交，更新数量不足将触发整体回滚。
      check(offers.reserve(a, b) == 2, "物品已不可用");
      offers.decide("ACCEPTED", id);
      long deal = newDeal(id);
      support.expire(a);
      support.expire(b);
      support.notify(x, title + "申请已通过，请查看订单 #" + deal);
      support.notify(y, "已生成订单 #" + deal + "，请当面交付后确认。");
      log.info("申请 {} 已同意，生成订单 {}", id, deal);
      return Map.of("id", deal);
    }
    boolean withdraw = action.equals("withdraw");
    check(withdraw || action.equals("reject"), "操作无效");
    offers.decide(withdraw ? "WITHDRAWN" : "REFUSED", id);
    support.notify(withdraw ? y : x, title + (withdraw ? "申请已撤销" : "申请被拒绝"));
    log.info("申请 {} 已{}", id, withdraw ? "撤销" : "拒绝");
    return Map.of();
  }

  /** 订单操作 confirm、cancel、review。 */
  @Transactional
  public void settle(long uid, long id, String action, Map<String, Object> body) {
    support.lock();
    var d = require(orders.findDeal(id));
    long x = num(d, "sender"), y = num(d, "receiver");
    allow(uid == x || uid == y);
    long other = uid == x ? y : x;
    if (action.equals("review")) {
      check("DONE".equals(d.get("status")) && body != null, "交易未完成或缺少评价");
      check(orders.reviewed(id, uid) == 0, "已评价过");
      long stars = num(body, "stars");
      check(stars >= 1 && stars <= 5, "评分必须在 1 至 5 之间");
      orders.review(id, uid, other, stars, field(body, "content", 240));
      support.notify(other, "订单 #" + id + " 收到一条 " + stars + " 星评价。");
      log.info("订单 {} 收到评价 用户={} {}/5", id, uid, stars);
      return;
    }
    check("ACTIVE".equals(d.get("status")), "订单已结束");
    boolean cancel = action.equals("cancel");
    if (!cancel) {
      check(action.equals("confirm"), "操作无效");
      String col = uid == x ? "a_ok" : "b_ok";
      check(!(boolean) d.get(col), "已经确认过");
      orders.confirm(id, uid == x);
      if (!(boolean) d.get(uid == x ? "b_ok" : "a_ok")) {
        support.notify(other, "订单 #" + id + " 对方已确认，请在收到物品后确认。");
        return;
      }
    }
    orders.finish(cancel ? "CANCELLED" : "DONE", id);
    check(
        orders.release(cancel ? "LIVE" : "SWAPPED", num(d, "offered"), num(d, "wanted")) == 2,
        "物品状态异常");
    String msg = "订单 #" + id + (cancel ? " 已取消，物品重新上架。" : " 已完成，可以评价对方了。");
    support.notify(x, msg);
    support.notify(y, msg);
    log.info("订单 {} 状态变为 {}", id, cancel ? "CANCELLED" : "DONE");
  }
}
