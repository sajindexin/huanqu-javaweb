package campus.mapper;

import campus.entity.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.*;
import org.apache.ibatis.annotations.*;

/** 申请快照、冲突检测和失效处理。 */
@Mapper
public interface OfferMapper extends BaseMapper<Offer> {
  String FIELDS =
      """
      o.offered,o.wanted,o.note,a.owner_id sender,b.owner_id receiver,
      o.give_title,o.want_title,x.nickname sender_name,y.nickname receiver_name,
      o.give_place,o.want_place,o.give_img,o.want_img
      """;
  String LINKS =
      """
       join items a on a.id=o.offered join items b on b.id=o.wanted
       join users x on x.id=a.owner_id join users y on y.id=b.owner_id
      """;
  String OFFERS = "select o.id,o.status,o.created," + FIELDS + " from offers o " + LINKS;
  String DEALS = "select d.*," + FIELDS + " from deals d join offers o on o.id=d.offer_id " + LINKS;

  @Select("select id from roles where id=1 for update")
  int lockChanges();

  @Select(OFFERS + " where #{uid} in (a.owner_id,b.owner_id) order by o.id desc")
  List<Map<String, Object>> history(long uid);

  @Select(
      "select count(*) from offers o join items a on a.id=o.offered join items b on b.id=o.wanted"
          + " where o.status='WAITING' and #{uid} in(a.owner_id,b.owner_id)")
  int waitingCount(long uid);

  @Select(OFFERS + " where o.id=#{id}")
  Map<String, Object> findOffer(long id);

  @Select(
      """
select a.owner_id sender,b.owner_id receiver,b.title want_title,a.title give_title,
a.location give_place,b.location want_place,p.url give_img,q.url want_img
from items a join users x on x.id=a.owner_id join item_images p on p.item_id=a.id and p.seq=0
cross join items b join users y on y.id=b.owner_id join item_images q on q.item_id=b.id and q.seq=0
where a.id=#{a} and b.id=#{b} and a.status='LIVE' and b.status='LIVE' and x.enabled and y.enabled
""")
  Map<String, Object> snapshot(long a, long b);

  @Select(
      "select count(*) from offers where status='WAITING' and offered in (#{a},#{b}) and wanted in"
          + " (#{a},#{b})")
  int duplicates(long a, long b);

  @Select(
      """
      select o.id,a.owner_id x,b.owner_id y,b.title from offers o join items a on a.id=o.offered
      join items b on b.id=o.wanted where o.status='WAITING' and #{id} in(o.offered,o.wanted)
      """)
  List<Map<String, Object>> conflicts(long id);

  @Update("update offers set status=#{state} where id=#{id}")
  int decide(String state, long id);

  @Update(
      "update items set status='LOCKED' where id in (#{a},#{b}) and status='LIVE' and owner_id"
          + " in(select id from users where enabled)")
  int reserve(long a, long b);
}
