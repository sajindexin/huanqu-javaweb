package campus.service;

import campus.config.Access;
import campus.entity.*;
import campus.mapper.*;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 首次启动时生成演示账号、分类和关联数据。已初始化的库不重复写入。 */
@Service
public class SeedService implements ApplicationRunner {
  private final UserMapper users;
  private final CategoryMapper categories;
  private final ItemMapper items;
  private final Access access;
  private final ExchangeSupport support;
  private final OfferMapper offers;

  @Value("${swap.demo}")
  boolean demo;

  public SeedService(
      UserMapper users,
      CategoryMapper categories,
      ItemMapper items,
      Access access,
      ExchangeSupport support,
      OfferMapper offers) {
    this.users = users;
    this.categories = categories;
    this.items = items;
    this.access = access;
    this.support = support;
    this.offers = offers;
  }

  @Transactional(rollbackFor = Exception.class)
  public void run(ApplicationArguments args) throws Exception {
    if (users.roles() > 0) return;
    users.initRoles();
    var catIds = new java.util.ArrayList<Long>();
    for (String name : new String[] {"数码电子", "图书文具", "运动户外", "服饰配件", "生活家居", "兴趣爱好"}) {
      Category c = new Category();
      c.name = name;
      categories.insert(c);
      catIds.add(c.id);
    }
    String password = demo ? "Swap2026" : System.getenv("SWAP_ADMIN_PASSWORD");
    if (password == null || password.length() < 8)
      throw new IllegalStateException("Set SWAP_ADMIN_PASSWORD");
    String[] names = {"管理员", "林小满", "陈一舟", "小鹿", "阿树"},
        accounts = {"admin", "lin", "zhou", "lu", "shu"};
    long[] ids = new long[6];
    for (int i = 0; i < (demo ? 5 : 1); i++) {
      User u = new User();
      u.username = accounts[i];
      u.nickname = names[i];
      u.passwordHash = access.encoder.encode(password);
      users.insert(u);
      ids[i + 1] = u.id;
      users.grantRole(u.id, 1);
      if (i == 0) users.grantRole(u.id, 2);
    }
    if (!demo) return;
    var rows =
        new ClassPathResource("products.txt")
            .getContentAsString(StandardCharsets.UTF_8)
            .lines()
            .toList();
    long[] productIds = new long[rows.size()];
    // 第一批包含待审物品和示例交易，后续物品按发布日期分布到五页。
    for (int index = 0; index < rows.size(); index++) {
      int i = index < 17 ? 16 - index : index;
      String[] r = rows.get(i).split("[|]");
      Item item = new Item();
      item.ownerId = ids[Integer.parseInt(r[1])];
      item.categoryId = catIds.get(Integer.parseInt(r[2]) - 1);
      item.title = r[3];
      item.wish = r[4];
      item.description = r[5];
      item.quality = new String[] {"九成新", "几乎全新", "九成新", "八成新", "九成新"}[i % 5];
      item.location = new String[] {"东区图书馆", "南门咖啡厅", "一食堂", "西区操场"}[i % 4];
      item.status = i == 16 ? "PENDING" : "LIVE";
      if (i == 16) item.quality = "全新";
      items.insert(item);
      productIds[i] = item.id;
      items.addImage(item.id, 0, "/img/" + r[0] + ".jpg");
      items.setDemoAge(item.id, i / 4);
      if (i % 3 != 0 && i != 16) items.addFavorite(ids[i % 2 == 1 ? 2 : 3], item.id);
    }
    long a = productIds[4], b = productIds[0];
    support.createOffer(a, b, "耳机可以现场试听吗？周五下午图书馆见。", offers.snapshot(a, b));
    support.notify(ids[2], "「黑色头戴式无线耳机」收到陈一舟的置换申请。");
  }
}
