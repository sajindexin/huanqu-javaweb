package campus.controller;

import campus.service.TradeService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "申请和订单")
@RestController
@RequestMapping("/api")
public class TradeController {
  private final TradeService service;

  public TradeController(TradeService service) {
    this.service = service;
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "申请、订单和双方评价")
  @GetMapping("/trades")
  public Object trades(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.trades(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "订单详情（参与者可见）")
  @GetMapping("/deals/{id}")
  public Object deal(
      @Parameter(hidden = true) @RequestAttribute long uid, @PathVariable long id) {
    return service.deal(uid, id);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "创建置换申请并保存快照")
  @PostMapping("/offers")
  public Object offer(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"offered\":12,\"wanted\":16,\"note\":\"周四在南门交换\"}")))
          @RequestBody
          Map<String, Object> body) {
    return service.offer(uid, body);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "处理申请 accept、reject、withdraw")
  @PostMapping("/offers/{id}/{action}")
  public Object decide(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @PathVariable long id,
      @PathVariable String action) {
    return service.decide(uid, id, action);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "订单操作 confirm、cancel、review")
  @PostMapping("/deals/{id}/{action}")
  public void settle(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @PathVariable long id,
      @PathVariable String action,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"stars\":5,\"content\":\"交接顺利\"}")))
          @RequestBody(required = false)
          Map<String, Object> body) {
    service.settle(uid, id, action, body);
  }
}
