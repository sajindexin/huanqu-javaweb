package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** categories 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("categories")
public class Category {
  @TableId(type = IdType.AUTO)
  public Long id;

  public String name;
}
