package campus.controller;

import campus.service.AdminService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "平台管理")
@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private final AdminService service;

  public AdminController(AdminService service) {
    this.service = service;
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "统计、用户及审核队列")
  @GetMapping("/dashboard")
  public Object dashboard(@Parameter(hidden = true) @RequestAttribute long uid) {
    return service.dashboard(uid);
  }

  @SecurityRequirement(name = "Bearer")
  @Operation(summary = "处理 users、items、reports 或 categories，具体操作见接口说明")
  @PostMapping("/{type}/{id}")
  public void handle(
      @Parameter(hidden = true) @RequestAttribute long uid,
      @PathVariable String type,
      @PathVariable long id,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              content =
                  @io.swagger.v3.oas.annotations.media.Content(
                      mediaType = "application/json",
                      examples =
                          @io.swagger.v3.oas.annotations.media.ExampleObject(
                              value = "{\"action\":\"approve\",\"reason\":\"符合要求\"}")))
          @RequestBody
          Map<String, Object> body) {
    service.handle(uid, type, id, body);
  }
}
