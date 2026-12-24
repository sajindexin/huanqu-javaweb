package campus.service;

import static campus.service.Rules.*;

import campus.config.Access;
import campus.entity.*;
import campus.mapper.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 账号和通知业务规则与事务边界。 */
@Service
public class AccountService {
  private static final Logger log = LoggerFactory.getLogger(AccountService.class);

  private final UserMapper users;
  private final NoticeMapper notices;
  private final ItemMapper items;
  private final OfferMapper offers;
  private final Access access;

  public AccountService(
      UserMapper users, NoticeMapper notices, ItemMapper items, OfferMapper offers, Access access) {
    this.users = users;
    this.notices = notices;
    this.items = items;
    this.offers = offers;
    this.access = access;
  }

  private long newUser(String name, String nickname, String hash) {
    User u = new User();
    u.username = name;
    u.nickname = nickname;
    u.passwordHash = hash;
    users.insert(u);
    return u.id;
  }

  String hash(Map<String, Object> data) {
    String pw = field(data, "password", 64);
    check(
        pw.length() >= 8 && pw.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
        "密码至少 8 位且不超过 72 字节");
    return access.encoder.encode(pw);
  }

  /** 注册并签发令牌。 */
  @Transactional
  public Object register(Map<String, Object> data) {
    String name = field(data, "username", 24).toLowerCase(Locale.ROOT);
    check(name.matches("[a-z0-9_]{3,24}"), "账号需为 3 至 24 位字母、数字或下划线");
    check(users.selectCount(Wrappers.<User>query().eq("username", name)) == 0, "账号已被注册");
    long id = newUser(name, field(data, "nickname", 24), hash(data));
    users.grantRole(id, 1);
    log.info("新用户注册 id={} username={}", id, name);
    return Map.of("token", access.issue(id, 0));
  }

  /** 登录并签发令牌。 */
  public Object login(Map<String, Object> data) {
    var rows =
        users.selectList(
            Wrappers.<User>query()
                .eq("username", field(data, "username", 24).toLowerCase(Locale.ROOT)));
    check(
        !rows.isEmpty()
            && access.encoder.matches(field(data, "password", 64), rows.get(0).passwordHash),
        "账号或密码错误");
    var u = rows.get(0);
    check(u.enabled, "账号已禁用");
    log.info("登录成功 id={} username={}", u.id, u.username);
    return Map.of("token", access.issue(u.id, u.version));
  }

  /** 当前账号、未读数和收到的评价。 */
  public Object me(long uid) {
    var u = require(users.profile(uid));
    u.put("admin", access.admin(uid));
    u.put("auditor", access.auditor(uid));
    u.put("operator", access.operator(uid));
    u.put("unread", notices.unread(uid));
    u.put("reviews", users.received(uid));
    return u;
  }

  /** 退出并撤销令牌。 */
  public void logout(long uid) {
    users.revoke(uid);
    log.info("退出登录 id={}", uid);
  }

  /** 验证旧密码并修改。 */
  @Transactional
  public void password(long uid, Map<String, Object> data) {
    var row = require(users.lockPassword(uid));
    check(access.encoder.matches(field(data, "old", 64), row), "原密码错误");
    users.changePassword(hash(data), uid);
    log.info("修改密码 id={}", uid);
  }

  /** 更新昵称、头像和简介。 */
  public void profile(long uid, Map<String, Object> data) {
    String avatar = String.valueOf(data.getOrDefault("avatar", ""));
    String bio = String.valueOf(data.getOrDefault("bio", "")).strip();
    check(bio.length() <= 160, "简介过长");
    check(avatar.isEmpty() || owned(uid, avatar), "头像无效");
    users.updateProfile(field(data, "nickname", 24), bio, avatar, uid);
    log.info("更新个人资料 id={}", uid);
  }

  public boolean owned(long uid, String url) {
    return url.startsWith("/media/") && users.owns(url.substring(7), uid) == 1;
  }

  /** 上传 JPG 或 PNG 图片。 */
  public Object upload(long uid, MultipartFile file) {
    try (var input = ImageIO.createImageInputStream(file.getInputStream())) {
      var readers = ImageIO.getImageReaders(input);
      check(readers.hasNext(), "请选择 JPG 或 PNG 图片");
      var reader = readers.next();
      try {
        reader.setInput(input);
        check(
            Set.of("JPEG", "PNG").contains(reader.getFormatName().toUpperCase(Locale.ROOT)),
            "仅支持 JPG 和 PNG");
        int w = reader.getWidth(0), h = reader.getHeight(0);
        check(w > 0 && h > 0 && (long) w * h <= 20000000, "图片分辨率过高");
        var original = reader.read(0);
        double ratio = Math.min(1, 1600.0 / Math.max(w, h));
        var scaled =
            new java.awt.image.BufferedImage(
                Math.max(1, (int) (w * ratio)), Math.max(1, (int) (h * ratio)), 1);
        var g = scaled.createGraphics();
        g.drawImage(
            original, 0, 0, scaled.getWidth(), scaled.getHeight(), java.awt.Color.WHITE, null);
        g.dispose();
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(scaled, "jpg", bytes);
        String id = UUID.randomUUID().toString();
        users.saveMedia(id, uid, bytes.toByteArray());
        return Map.of("url", "/media/" + id);
      } finally {
        reader.dispose();
      }
    } catch (IOException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "图片损坏");
    }
  }

  /** 查看上传图片。 */
  public byte[] photo(String id) {
    return (byte[]) require(users.photo(id)).get("data");
  }

  /** 未读消息数。 */
  public Object unread(long uid) {
    return Map.of("count", notices.unread(uid));
  }

  /** 我的站内信。 */
  public Object notices(long uid) {
    return notices.inbox(uid);
  }

  /** 全部标为已读。 */
  public void read(long uid) {
    notices.markRead(uid);
  }

  /** 单条通知标为已读。 */
  public void readOne(long uid, long id) {
    check(notices.markOneRead(id, uid) == 1, "通知不存在");
  }

  /** 他人公开主页：资料、发布数、收到评价与均分。 */
  public Object publicProfile(long id) {
    var u = require(users.publicProfile(id));
    u.put("items", items.mineCount(id));
    u.put("reviewCount", users.receivedReviewCount(id));
    u.put("avgStars", users.avgStars(id));
    u.put("reviews", users.received(id));
    return u;
  }

  /** 个人交易统计：发布数、待处理申请、收到评价、均分、未读数。 */
  public Object myStats(long uid) {
    return Map.of(
        "items", items.mineCount(uid),
        "waiting", offers.waitingCount(uid),
        "reviewCount", users.receivedReviewCount(uid),
        "avgStars", users.avgStars(uid),
        "unread", notices.unread(uid));
  }
}
