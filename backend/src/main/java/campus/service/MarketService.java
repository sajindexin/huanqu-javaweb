package campus.service;

import static campus.service.Rules.*;

import campus.config.Access;
import campus.entity.*;
import campus.mapper.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.io.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 物品与收藏业务规则与事务边界。 */
@Service
public class MarketService {
  private final ItemMapper items;
  private final CategoryMapper categories;
  private final AccountService accounts;
  private final Access access;
  private final ExchangeSupport support;

  public MarketService(
      ItemMapper items,
      CategoryMapper categories,
      AccountService accounts,
      Access access,
      ExchangeSupport support) {
    this.items = items;
    this.categories = categories;
    this.accounts = accounts;
    this.access = access;
    this.support = support;
  }

  /** 分类列表。 */
  public Object categories() {
    return categories.selectList(Wrappers.<Category>query().orderByAsc("id"));
  }

  /** 关键词、分类、成色、地点组合分页。 */
  public Object items(
      long uid, String q, long category, String quality, String location, String sort, int page) {
    check(page > 0 && page <= 100000 && category >= 0, "页码或分类无效");
    Page<Map<String, Object>> request = new Page<>(page, 8);
    request.setOptimizeCountSql(false);
    var result =
        items.search(
            request, uid, q.strip(), category, quality, location.strip(), "hot".equals(sort));
    return Map.of(
        "total",
        result.getTotal(),
        "rows",
        result.getRecords(),
        "page",
        page,
        "pages",
        result.getPages());
  }

  /** 个人发布或收藏。 */
  public Object mine(long uid, boolean fav) {
    return fav ? items.favorites(uid) : items.mine(uid);
  }

  /** 详情、多图和发布者评价。 */
  public Object detail(long uid, long id) {
    var row = require(items.detail(uid, id, access.admin(uid)));
    row.put("images", items.images(id));
    row.put("reviews", items.reviews(num(row, "owner_id")));
    return row;
  }

  /** 新增或修改物品，重新送审。 */
  @Transactional
  public Object publish(long uid, Map<String, Object> body) {
    support.lock();
    long id = body.containsKey("id") ? num(body, "id") : 0;
    String title = field(body, "title", 48),
        description = field(body, "description", 800),
        quality = field(body, "quality", 12),
        wish = field(body, "wish", 80),
        location = field(body, "location", 36);
    long cat = num(body, "category_id");
    check(Set.of("全新", "几乎全新", "九成新", "八成新", "有使用痕迹").contains(quality), "请选择成色");
    check(categories.selectById(cat) != null, "分类不存在");
    check(body.get("images") instanceof List<?>, "请上传图片");
    List<?> images = (List<?>) body.get("images");
    check(!images.isEmpty() && images.size() <= 5, "请上传 1 至 5 张图片");
    for (Object img : images) {
      check(
          img instanceof String
              && (accounts.owned(uid, img.toString()) || items.hasImage(id, img.toString()) == 1),
          "图片无效");
    }
    Item item = new Item();
    item.ownerId = uid;
    item.title = title;
    item.description = description;
    item.categoryId = cat;
    item.quality = quality;
    item.location = location;
    item.wish = wish;
    item.status = "PENDING";
    item.reason = "";
    if (id == 0) {
      items.insert(item);
      id = item.id;
    } else {
      editable(uid, id);
      support.expire(id);
      item.id = id;
      items.updateById(item);
      items.removeImages(id);
    }
    for (int i = 0; i < images.size(); i++) items.addImage(id, i, images.get(i).toString());
    return Map.of("id", id);
  }

  String editable(long uid, long id) {
    var item = require(items.selectById(id));
    allow(item.ownerId == uid);
    String state = item.status;
    check(Set.of("LIVE", "OFF", "PENDING", "REJECTED").contains(state), "当前状态不可修改");
    return state;
  }

  /** 物品操作 on、off、delete。 */
  @Transactional
  public void manage(long uid, long id, String action) {
    support.lock();
    String state = editable(uid, id);
    String next =
        switch (action) {
          case "delete" -> "DELETED";
          case "off" -> {
            check(state.equals("LIVE"), "物品未上架");
            yield "OFF";
          }
          case "on" -> {
            check(state.equals("OFF"), "请先提交审核");
            yield "LIVE";
          }
          default -> throw new IllegalArgumentException();
        };
    support.expire(id);
    items.transition(next, id);
  }

  /** 切换收藏。 */
  @Transactional
  public void favorite(long uid, long id) {
    support.lock();
    if (items.removeFavorite(uid, id) == 0) {
      check(items.available(id) == 1, "物品已下架");
      items.addFavorite(uid, id);
    }
  }

  /** 举报违规物品。 */
  @Transactional
  public void report(long uid, long id, Map<String, Object> body) {
    support.lock();
    check(
        items.selectCount(
                Wrappers.<Item>query().eq("id", id).ne("owner_id", uid).eq("status", "LIVE"))
            == 1,
        "无法举报该物品");
    check(items.outstanding(uid, id) == 0, "举报正在处理中");
    items.report(uid, id, field(body, "reason", 240));
  }
}
