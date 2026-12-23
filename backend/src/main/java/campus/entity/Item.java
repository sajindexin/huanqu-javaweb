package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** items 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("items")
public class Item {
  @TableId(type = IdType.AUTO)
  public Long id;

  public Long ownerId;
  public Long categoryId;
  public String title;
  public String description;
  public String quality;
  public String location;
  public String wish;
  public String status;
  public String reason;
}
