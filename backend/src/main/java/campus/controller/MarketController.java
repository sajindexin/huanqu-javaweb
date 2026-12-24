package campus.controller;

import campus.service.MarketService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "物品与收藏")
@RestController
@RequestMapping("/api")
public class MarketController {
  private final MarketService service;

  public MarketController(MarketService service) {
    this.service = service;
  }

  @Operation(summary = "分类列表")
  @GetMapping("/categories")
  public Object categories() {
    return service.categories();
  }

  @Operation(summary = "关键词、分类、成色、地点组合分页")
  @GetMapping("/items")
  public Object items(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "0") long category,
      @RequestParam(defaultValue = "") String quality,
      @RequestParam(defaultValue = "") String location,
      @RequestParam(defaultValue = "new") String sort,
      @RequestParam(defaultValue = "1") int page) {
    return service.items(uid, q, category, quality, location, sort, page);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "个人发布或收藏")
  @GetMapping("/mine")
  public Object mine(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @RequestParam(defaultValue = "false") boolean fav) {
    return service.mine(uid, fav);
  }

  @Operation(summary = "详情、多图和发布者评价")
  @GetMapping("/items/{id}")
  public Object detail(
      @Parameter(hidden = true) @RequestAttribute long uid, @PathVariable long id) {
    return service.detail(uid, id);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "新增或修改物品，重新送审")
  @PostMapping("/publish")
  public Object publish(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value =
                                  "{\"title\":\"闲置书籍\",\"category_id\":2,\"quality\":\"九成新\",\"description\":\"无笔记\",\"location\":\"图书馆\",\"wish\":\"笔记本\",\"images\":[\"/media/请替换为上传返回的地址\"]}")))
          @RequestBody
          Map<String, Object> body) {
    return service.publish(uid, body);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "物品操作 on、off、delete")
  @PostMapping("/manage/{id}/{action}")
  public void manage(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @PathVariable long id,
      @PathVariable String action) {
    service.manage(uid, id, action);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "切换收藏")
  @PostMapping("/favorite/{id}")
  public void favorite(
      @Parameter(hidden = true) @RequestAttribute long uid, @PathVariable long id) {
    service.favorite(uid, id);
  }

  @Operation(summary = "分类详情与在架物品数")
  @GetMapping("/categories/{id}")
  public Object category(@PathVariable long id) {
    return service.category(id);
  }

  @Operation(summary = "某物品发布者收到的评价")
  @GetMapping("/items/{id}/reviews")
  public Object ownerReviews(@PathVariable long id) {
    return service.ownerReviews(id);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "举报违规物品")
  @PostMapping("/report/{id}")
  public void report(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @PathVariable long id,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"reason\":\"图片与描述不符\"}")))
          @RequestBody
          Map<String, Object> body) {
    service.report(uid, id, body);
  }
}
