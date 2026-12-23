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

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AccountAdminTest {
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

  static String lin, zhou, admin, lu;
  static String image;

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

  @Test
  @Order(1)
  void authentication() throws Exception {
    lin = login("lin");
    zhou = login("zhou");
    admin = login("admin");
    lu = login("lu");
    call(null, "me", null, 401);
    call(lin + "xx", "me", null, 401);
    call(lin, "admin/dashboard", null, 403);
    var info = Map.of("username", "tester", "nickname", "测试用户", "password", "test1234");
    var token = send(null, "register", info).get("token").asText();
    call(null, "register", info, 400);
    call(token, "password", Map.of("old", "123", "password", "newpass8"), 400);
    send(token, "password", Map.of("old", "test1234", "password", "newpass8"));
    call(token, "me", null, 401);
    token =
        send(null, "login", Map.of("username", "tester", "password", "newpass8"))
            .get("token")
            .asText();
    send(token, "logout", Map.of());
    call(token, "me", null, 401);
  }

  @Test
  @Order(2)
  void disableAndEnable() throws Exception {
    String token = login("shu");
    send(admin, "admin/users/5", Map.of("action", "disable"));
    call(token, "me", null, 401);
    call(null, "login", Map.of("username", "shu", "password", "Swap2026"), 400);
    send(admin, "admin/users/5", Map.of("action", "enable"));
    login("shu");
    call(token, "me", null, 401);
    call(admin, "admin/users/1", Map.of("action", "disable"), 403);
  }

  @Test
  @Order(3)
  void mediaAndProfile() throws Exception {
    upload(new byte[] {1, 2, 3}, 400);
    image = upload(getClass().getResourceAsStream("/static/img/0.jpg").readAllBytes(), 200);
    var photo = mvc.perform(get(image)).andReturn().getResponse();
    assertEquals(200, photo.getStatus());
    assertNotNull(
        javax.imageio.ImageIO.read(
            new java.io.ByteArrayInputStream(photo.getContentAsByteArray())));

    var data = Map.of("nickname", "林满", "avatar", image, "bio", "爱音乐");
    send(lin, "profile", data);
    assertEquals(image, send(lin, "me", null).get("avatar").asText());
    call(zhou, "profile", data, 400);
  }

  @Test
  @Order(5)
  void categories() throws Exception {
    send(admin, "admin/categories/0", Map.of("name", "其他", "action", "add"));
    send(admin, "admin/categories/7", Map.of("name", "更多", "action", "edit"));
    send(admin, "admin/categories/7", Map.of("action", "delete"));
    call(admin, "admin/categories/1", Map.of("action", "delete"), 400);
  }


  @Test
  @Order(6)
  void auditAndReports() throws Exception {
    var dashboard = send(admin, "admin/dashboard", null);
    long id = dashboard.path("items").get(0).get("id").asLong();
    String path = "admin/items/" + id;
    call(lin, path, Map.of("action", "approve"), 403);
    send(admin, path, Map.of("action", "approve"));
    call(admin, path, Map.of("action", "approve"), 400);
    db.update("insert into reports(user_id,item_id,reason) values(?,?,?)", 3, id, "信息不符");
    var reports = send(admin, "admin/dashboard", null).get("reports");
    assertEquals(1, reports.size());
    String report = "admin/reports/" + reports.get(0).get("id").asLong();
    var decision = Map.of("action", "remove", "reason", "举报成立");
    send(admin, report, decision);
    assertEquals("REJECTED", db.queryForObject("select status from items where id=?", String.class, id));
    assertEquals("UPHELD", db.queryForObject("select status from reports where item_id=?", String.class, id));
    call(admin, report, decision, 404);
  }
}
