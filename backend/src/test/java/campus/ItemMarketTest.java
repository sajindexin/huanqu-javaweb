package campus;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.*;

/** 工作二：二手物品管理。使用独立 MySQL 实例验证广场筛选、发布审核、收藏与上下架。 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ItemMarketTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired org.springframework.jdbc.core.JdbcTemplate db;

  // 每次单独创建测试实例，永远不写入学生演示库。
  @org.springframework.test.context.DynamicPropertySource
  static void database(org.springframework.test.context.DynamicPropertyRegistry registry)
      throws Exception {
    var folder =
        java.nio.file.Files.createTempDirectory(java.nio.file.Path.of("target"), "test-db-");
    var config = campus.config.LocalDatabase.start(folder, 0);
    config.forEach((key, value) -> registry.add(key, () -> value));
  }

  static String lin, zhou, admin;
  static String image, image2;

  JsonNode call(String token, String path, Object body, int expected) throws Exception {
    var req =
        body == null
            ? get("/api/" + path)
            : post("/api/" + path)
                .contentType("application/json")
                .content(json.writeValueAsBytes(body));
    if (token != null) req.header("Authorization", "Bearer " + token);
    var res = mvc.perform(req).andReturn().getResponse();
    String text = res.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    assertEquals(expected, res.getStatus(), path + " " + text);
    return json.readTree(text);
  }

  JsonNode send(String token, String path, Object body) throws Exception {
    return call(token, path, body, 200);
  }

  String login(String name) throws Exception {
    return send(null, "login", Map.of("username", name, "password", "Swap2026"))
        .get("token")
        .asText();
  }

  String upload(byte[] bytes, int code) throws Exception {
    var res =
        mvc.perform(
                multipart("/api/upload")
                    .file(new MockMultipartFile("file", "a.jpg", "image/jpeg", bytes))
                    .header("Authorization", "Bearer " + lin))
            .andReturn()
            .getResponse();
    assertEquals(code, res.getStatus());
    return json.readTree(res.getContentAsByteArray()).path("url").asText();
  }

  Map<String, Object> draft(long id, String title, List<String> images) {
    var d = new HashMap<String, Object>();
    if (id > 0) d.put("id", id);
    d.put("title", title);
    d.put("category_id", 1);
    d.put("wish", "书");
    d.put("description", "测试");
    d.put("quality", "九成新");
    d.put("location", "校门");
    d.put("images", images);
    return d;
  }

  @Test
  @Order(1)
  void browseAndFilter() throws Exception {
    lin = login("lin");
    zhou = login("zhou");
    admin = login("admin");
    assertEquals(6, send(null, "categories", null).size());

    // 广场每页固定 8 件，初始 5 页共 40 个不同编号，第 6 页为空。
    assertEquals(8, send(null, "items?page=2", null).get("rows").size());
    var ids = new HashSet<Long>();
    for (int p = 1; p <= 5; p++) {
      for (var row : send(null, "items?page=" + p, null).get("rows")) ids.add(row.get("id").asLong());
    }
    assertEquals(40, ids.size());
    assertEquals(0, send(null, "items?page=6", null).get("rows").size());

    // 关键词、分类、成色、地点组合筛选。
    var filtered =
        send(null, "items?q=头戴&category=1&location=东区&quality=九成新&sort=hot", null);
    assertEquals(1, filtered.get("total").asInt());
    assertEquals("黑色头戴式无线耳机", filtered.get("rows").get(0).get("title").asText());
    assertEquals("九成新", filtered.get("rows").get(0).get("quality").asText());
    call(null, "items?page=0", null, 400);
  }

  @Test
  @Order(2)
  void favoritesAndReport() throws Exception {
    call(null, "favorite/17", Map.of(), 401);
    send(zhou, "favorite/17", Map.of());
    assertTrue(send(zhou, "items/17", null).get("liked").asBoolean());
    assertEquals(1, send(zhou, "items/17", null).get("likes").asInt());
    assertTrue(send(zhou, "mine?fav=true", null).size() > 0);
    send(zhou, "favorite/17", Map.of());
    assertFalse(send(zhou, "items/17", null).get("liked").asBoolean());
    call(zhou, "favorite/99999", Map.of(), 400);

    // 同一用户不能重复举报同一物品，下架物品不可举报。
    send(zhou, "report/17", Map.of("reason", "图片与描述不符"));
    call(zhou, "report/17", Map.of("reason", "图片与描述不符"), 400);
    call(lin, "report/17", Map.of("reason", "自己的物品"), 400);
  }

  @Test
  @Order(3)
  void publishAuditAndManage() throws Exception {
    upload(new byte[] {1, 2, 3}, 400);
    image = upload(getClass().getResourceAsStream("/static/img/0.jpg").readAllBytes(), 200);
    image2 = upload(getClass().getResourceAsStream("/static/img/1.jpg").readAllBytes(), 200);

    // 字段与图片校验：成色、分类、图片数量。
    var badQuality = draft(0, "测试物品", List.of(image));
    badQuality.put("quality", "很新");
    call(lin, "publish", badQuality, 400);
    var noImage = draft(0, "测试物品", List.of());
    call(lin, "publish", noImage, 400);
    var sixImages = draft(0, "测试物品", Collections.nCopies(6, image));
    call(lin, "publish", sixImages, 400);
    var noCategory = draft(0, "测试物品", List.of(image));
    noCategory.put("category_id", 999);
    call(lin, "publish", noCategory, 400);
    var noTitle = draft(0, "测试物品", List.of(image));
    noTitle.remove("title");
    call(lin, "publish", noTitle, 400);

    // 多图发布（成色、地点、换物心愿），待审核物品对游客不可见。
    long listing = send(lin, "publish", draft(0, "测试物品", List.of(image, image))).get("id").asLong();
    call(null, "items/" + listing, null, 404);
    var mine = send(lin, "mine?fav=false", null);
    boolean listed = false;
    for (var row : mine) listed |= row.get("id").asLong() == listing;
    assertTrue(listed);

    // 非发布者不能使用未提交的图片编辑他人条目。
    call(zhou, "publish", draft(listing, "被篡改", List.of(image)), 400);

    // 管理员审核通过后进入广场，保留两张图片和发布的成色、条件。
    call(lin, "admin/items/" + listing, Map.of("action", "approve"), 403);
    send(admin, "admin/items/" + listing, Map.of("action", "approve"));
    var detail = send(null, "items/" + listing, null);
    assertEquals("LIVE", detail.get("status").asText());
    assertEquals(2, detail.get("images").size());
    assertEquals("九成新", detail.get("quality").asText());
    assertEquals("校门", detail.get("location").asText());
    assertEquals("书", detail.get("wish").asText());

    // 上下架与删除：仅发布者可操作，状态非法返回 400，删除后不可见。
    call(zhou, "manage/" + listing + "/off", Map.of(), 403);
    call(lin, "manage/" + listing + "/on", Map.of(), 400);
    send(lin, "manage/" + listing + "/off", Map.of());
    assertEquals("OFF", send(lin, "items/" + listing, null).get("status").asText());
    assertEquals(0, send(null, "items?q=测试物品", null).get("total").asInt());
    call(lin, "manage/" + listing + "/off", Map.of(), 400);
    send(lin, "manage/" + listing + "/on", Map.of());
    assertEquals("LIVE", send(lin, "items/" + listing, null).get("status").asText());
    send(lin, "manage/" + listing + "/delete", Map.of());
    call(null, "items/" + listing, null, 404);
    assertEquals("DELETED", db.queryForObject("select status from items where id=?", String.class, listing));
  }

  @Test
  @Order(4)
  void editReauditAndExpireOffers() throws Exception {
    long offer = send(lin, "offers", Map.of("offered", 9, "wanted", 16, "note", "下午交换")).get("id").asLong();
    var original = send(lin, "items/9", null);
    List<String> oldImages = new ArrayList<>();
    original.get("images").forEach(node -> oldImages.add(node.asText()));

    // 非发布者即使提交原图也不能编辑；提交未关联的新图被拒绝。
    call(zhou, "publish", draft(9, "被篡改", oldImages), 403);
    call(zhou, "publish", draft(9, "被篡改", List.of(image)), 400);

    // 发布者编辑后重新进入待审核，相关待处理申请失效，旧图被替换。
    var edit = draft(9, "白色无线键盘", List.of(image));
    edit.put("location", "东门");
    edit.put("wish", "插线板");
    edit.put("description", "已清洁");
    send(lin, "publish", edit);
    assertEquals("EXPIRED", db.queryForObject("select status from offers where id=?", String.class, offer));
    assertEquals("PENDING", db.queryForObject("select status from items where id=9", String.class));
    call(null, "items/9", null, 404);
    call(zhou, "offers/" + offer + "/accept", Map.of(), 400);

    // 再次审核通过后以新标题、地点和图片重新上架。
    send(admin, "admin/items/9", Map.of("action", "approve"));
    var updated = send(null, "items/9", null);
    assertEquals("白色无线键盘", updated.get("title").asText());
    assertEquals("东门", updated.get("location").asText());
    assertEquals(1, updated.get("images").size());
    assertEquals(image, updated.get("images").get(0).asText());
  }
}
