package campus.config;

import static campus.service.Rules.*;

import campus.mapper.UserMapper;
import io.jsonwebtoken.*;
import jakarta.servlet.http.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;

/** 签发与验证 JWT，先核对用户版本，再对管理请求校验角色。 */
@Component
public class Access implements HandlerInterceptor, WebMvcConfigurer {
  private final SecretKey key = Jwts.SIG.HS256.key().build();
  public final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
  final UserMapper db;

  Access(UserMapper db) {
    this.db = db;
  }

  public void addInterceptors(InterceptorRegistry r) {
    r.addInterceptor(this).addPathPatterns("/api/**");
  }

  public String issue(long id, int version) {
    return Jwts.builder()
        .subject("" + id)
        .claim("v", version)
        .expiration(new Date(System.currentTimeMillis() + 8 * 3600000L))
        .signWith(key)
        .compact();
  }

  public boolean admin(long id) {
    return db.isAdmin(id) > 0;
  }

  public boolean auditor(long id) {
    return db.isAuditor(id) > 0;
  }

  public boolean operator(long id) {
    return db.isOperator(id) > 0;
  }

  public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
    String path = req.getRequestURI();
    boolean guest =
        Set.of("/api/login", "/api/register", "/api/categories", "/api/items").contains(path)
            || path.matches("/api/items/[0-9]+(/reviews)?")
            || path.matches("/api/categories/[0-9]+")
            || path.matches("/api/users/[0-9]+");
    String auth = req.getHeader("Authorization");
    long id = 0;
    if (auth != null && auth.startsWith("Bearer ")) {
      try {
        var c =
            Jwts.parser().verifyWith(key).build().parseSignedClaims(auth.substring(7)).getPayload();
        long sub = Long.parseLong(c.getSubject());
        if (db.validSession(sub, c.get("v", Integer.class)) == 1) id = sub;
      } catch (JwtException | IllegalArgumentException ignored) {
      }
    }
    if (id == 0 && (!guest || auth != null))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
    if (path.startsWith("/api/admin/")) allow(admin(id) || auditor(id) || operator(id));
    req.setAttribute("uid", id);
    return true;
  }
}
