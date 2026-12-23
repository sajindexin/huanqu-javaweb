package campus;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

/** 统一业务异常与请求参数错误的 HTTP 状态和返回格式。 */
@RestControllerAdvice
class Errors {
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<?> business(ResponseStatusException ex) {
    return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason()));
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    org.springframework.http.converter.HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    org.springframework.web.bind.MissingServletRequestParameterException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class,
    MaxUploadSizeExceededException.class,
    DataIntegrityViolationException.class
  })
  ResponseEntity<?> invalid(Exception ex) {
    String msg =
        ex instanceof MaxUploadSizeExceededException
            ? "图片不能超过 5 MB"
            : ex instanceof DataIntegrityViolationException ? "记录已存在或正在使用" : "提交的参数格式有误";
    return ResponseEntity.badRequest().body(Map.of("message", msg));
  }
}
