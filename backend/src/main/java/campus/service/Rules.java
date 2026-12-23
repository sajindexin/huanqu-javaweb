package campus.service;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 服务层共用的输入约束、资源存在性和权限断言。 */
public final class Rules {
  private Rules() {}

  public static <T> T require(T value) {
    if (value == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "记录不存在或不可见");
    return value;
  }

  public static void check(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  public static void allow(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有此操作权限");
  }

  public static String field(Map<String, ?> input, String k, int max) {
    Object v = input.get(k);
    check(
        v instanceof String && !v.toString().isBlank() && v.toString().strip().length() <= max,
        "请检查必填项及字数限制（" + k + "）");
    return v.toString().strip();
  }

  public static long num(Map<String, ?> row, String k) {
    return Long.parseLong(String.valueOf(row.get(k)));
  }
}
