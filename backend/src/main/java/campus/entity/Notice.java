package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** notices 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("notices")
public class Notice {
  @TableId(type = IdType.AUTO)
  public Long id;

  public Long userId;
  public String body;
  public Boolean seen;
}
