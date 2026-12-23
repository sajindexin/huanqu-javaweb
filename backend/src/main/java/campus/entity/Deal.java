package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** deals 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("deals")
public class Deal {
  @TableId(type = IdType.AUTO)
  public Long id;

  public Long offerId;
  public Boolean aOk;
  public Boolean bOk;
  public String status;
}
