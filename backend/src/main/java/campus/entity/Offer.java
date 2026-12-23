package campus.entity;

import com.baomidou.mybatisplus.annotation.*;

/** offers 表的持久化模型。主键由 MySQL 自增生成。 */
@TableName("offers")
public class Offer {
  @TableId(type = IdType.AUTO)
  public Long id;

  public Long offered;
  public Long wanted;
  public String note;
  public String status;
  public String giveTitle;
  public String wantTitle;
  public String givePlace;
  public String wantPlace;
  public String giveImg;
  public String wantImg;
}
