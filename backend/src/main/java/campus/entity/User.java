package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** users 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("users")
public class User {
  @TableId(type = IdType.AUTO)
  public Long id;

  public String username;
  public String nickname;
  public String passwordHash;
  public String bio;
  public String avatar;
  public Boolean enabled;
  public Integer version;
}
