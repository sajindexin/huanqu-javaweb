package campus.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.*;

/** OpenAPI 描述和 MySQL 分页插件。 */
@Configuration
@OpenAPIDefinition(
    info =
        @Info(
            title = "换趣校园置换平台",
            version = "2.0",
            description = "先调用登录接口，再在授权区填入 JWT。每页 8 件。管理员接口需要 ADMIN 角色。"))
@SecurityScheme(
    name = "Bearer",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT")
public class ApiConfig {
  @Bean
  MybatisPlusInterceptor mybatisPlusInterceptor() {
    var chain = new MybatisPlusInterceptor();
    var page = new PaginationInnerInterceptor(DbType.MYSQL);
    page.setMaxLimit(100L);
    chain.addInnerInterceptor(page);
    return chain;
  }
}
