package campus.mapper;

import campus.entity.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.*;
import org.apache.ibatis.annotations.*;

/** 订单及评价，查询限定为本人参与的交易。 */
@Mapper
public interface DealMapper extends BaseMapper<Deal> {

  @Select(OfferMapper.DEALS + " where #{uid} in(a.owner_id,b.owner_id) order by d.id desc")
  List<Map<String, Object>> history(long uid);

  @Select(OfferMapper.DEALS + " where d.id=#{id}")
  Map<String, Object> findDeal(long id);

  @Select("select * from reviews where deal_id=#{id}")
  List<Map<String, Object>> reviews(long id);

  @Select("select count(*) from reviews where deal_id=#{id} and author=#{uid}")
  int reviewed(long id, long uid);

  @Insert(
      "insert into reviews(deal_id,author,recipient,stars,content)"
          + " values(#{id},#{uid},#{other},#{stars},#{content})")
  int review(long id, long uid, long other, long stars, String content);

  @Update("update deals set a_ok=a_ok or #{sender},b_ok=b_ok or not #{sender} where id=#{id}")
  int confirm(long id, boolean sender);

  @Update("update deals set status=#{state},finished=current_timestamp where id=#{id}")
  int finish(String state, long id);

  @Update("update items set status=#{state} where id in(#{a},#{b}) and status='LOCKED'")
  int release(String state, long a, long b);
}
