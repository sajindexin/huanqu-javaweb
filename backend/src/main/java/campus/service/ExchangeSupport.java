package campus.service;

import static campus.service.Rules.*;

import campus.entity.*;
import campus.mapper.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 跨模块共用的写入规则。调用方负责开启事务，失效与通知随主业务一同提交。 */
@Service
public class ExchangeSupport {
  private static final Logger log = LoggerFactory.getLogger(ExchangeSupport.class);

  private final OfferMapper offers;
  private final NoticeMapper notices;

  public ExchangeSupport(OfferMapper offers, NoticeMapper notices) {
    this.offers = offers;
    this.notices = notices;
  }

  /** 按固定顺序先锁定协调行，再读取申请状态，防止跨物品的并发接受。 */
  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public void lock() {
    offers.lockChanges();
  }

  public void notify(long uid, String text) {
    Notice n = new Notice();
    n.userId = uid;
    n.body = text;
    notices.insert(n);
  }

  public long createOffer(long a, long b, String note, Map<String, Object> pair) {
    Offer offer = new Offer();
    offer.offered = a;
    offer.wanted = b;
    offer.note = note;
    offer.giveTitle = (String) pair.get("give_title");
    offer.wantTitle = (String) pair.get("want_title");
    offer.givePlace = (String) pair.get("give_place");
    offer.wantPlace = (String) pair.get("want_place");
    offer.giveImg = (String) pair.get("give_img");
    offer.wantImg = (String) pair.get("want_img");
    offers.insert(offer);
    return offer.id;
  }

  public void expire(long item) {
    for (var r : offers.conflicts(item)) {
      offers.decide("EXPIRED", num(r, "id"));
      String text = "物品状态变化，「" + r.get("title") + "」的置换申请已失效。";
      notify(num(r, "x"), text);
      notify(num(r, "y"), text);
      log.info("申请 {} 因物品状态变化失效", num(r, "id"));
    }
  }
}
