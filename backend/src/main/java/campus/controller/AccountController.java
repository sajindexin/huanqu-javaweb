package campus.controller;

import campus.service.AccountService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "账号和通知")
@RestController
@RequestMapping("")
public class AccountController {
  private final AccountService service;

  public AccountController(AccountService service) {
    this.service = service;
  }

  @Operation(summary = "注册并签发令牌")
  @PostMapping("/api/register")
  public Object register(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value =
                                  "{\"username\":\"student\",\"nickname\":\"新同学\",\"password\":\"Swap2026\"}")))
          @RequestBody
          Map<String, Object> data) {
    return service.register(data);
  }

  @Operation(summary = "登录并签发令牌")
  @PostMapping("/api/login")
  public Object login(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"username\":\"lin\",\"password\":\"Swap2026\"}")))
          @RequestBody
          Map<String, Object> data) {
    return service.login(data);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "当前账号、未读数和收到的评价")
  @GetMapping("/api/me")
  public Object me(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.me(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "退出并撤销令牌")
  @PostMapping("/api/logout")
  public void logout(@Parameter(hidden = true) @RequestAttribute long uid) {
    service.logout(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "验证旧密码并修改")
  @PostMapping("/api/password")
  public void password(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"old\":\"Swap2026\",\"password\":\"MyPassword2026\"}")))
          @RequestBody
          Map<String, Object> data) {
    service.password(uid, data);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "更新昵称、头像和简介")
  @PostMapping("/api/profile")
  public void profile(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"nickname\":\"林小满\",\"bio\":\"喜欢阅读\",\"avatar\":\"\"}")))
          @RequestBody
          Map<String, Object> data) {
    service.profile(uid, data);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "上传 JPG 或 PNG 图片")
  @PostMapping(value = "/api/upload", consumes = "multipart/form-data")
  public Object upload(
      @Parameter(hidden = true) @RequestAttribute long uid, @RequestParam MultipartFile file) {
    return service.upload(uid, file);
  }

  @Operation(summary = "查看上传图片")
  @GetMapping(value = "/media/{id}", produces = "image/jpeg")
  public byte[] photo(@PathVariable String id) {
    return service.photo(id);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "未读消息数")
  @GetMapping("/api/unread")
  public Object unread(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.unread(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "我的站内信")
  @GetMapping("/api/notices")
  public Object notices(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.notices(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "全部标为已读")
  @PostMapping("/api/read")
  public void read(@Parameter(hidden = true) @RequestAttribute long uid) {
    service.read(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "单条通知标为已读")
  @PostMapping("/api/notices/{id}/read")
  public void readOne(
      @Parameter(hidden = true) @RequestAttribute long uid, @PathVariable long id) {
    service.readOne(uid, id);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "我的交易统计")
  @GetMapping("/api/my/stats")
  public Object myStats(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.myStats(uid);
  }

  @Operation(summary = "查看他人公开主页与收到的评价")
  @GetMapping("/api/users/{id}")
  public Object publicProfile(@PathVariable long id) {
    return service.publicProfile(id);
  }
}
