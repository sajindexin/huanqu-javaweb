package campus.mapper;

import campus.entity.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.*;
import org.apache.ibatis.annotations.*;

/** 广场、个人发布、收藏、审核和举报查询。分页参数由 MyBatis-Plus 拦截器处理。 */
@Mapper
public interface ItemMapper extends BaseMapper<Item> {
  String CARD =
      """
      select i.*, u.nickname,u.avatar,c.name category,
      (select url from item_images where item_id=i.id and seq=0) cover,
      (select count(*) from favorites where item_id=i.id) likes,
      exists(select 1 from favorites where item_id=i.id and user_id=#{uid}) liked
      from items i join users u on u.id=i.owner_id join categories c on c.id=i.category_id
      """;

  @Select(
      "<script>"
          + CARD
          + """
            where i.status='LIVE' and u.enabled
            <if test="category>0">and i.category_id=#{category}</if>
            <if test="quality!=''">and i.quality=#{quality}</if>
            <if test="location!=''">and locate(#{location},i.location)>0</if>
            <if test="q!=''">and locate(#{q},concat(i.title,' ',i.description,' ',i.wish))>0</if>
            order by <if test="hot">likes desc,</if> i.created desc, i.id desc
            </script>
            """)
  Page<Map<String, Object>> search(
      Page<Map<String, Object>> page,
      long uid,
      String q,
      long category,
      String quality,
      String location,
      boolean hot);

  @Select(
      CARD
          + " join favorites f on f.item_id=i.id where f.user_id=#{uid} and i.status!='DELETED'"
          + " order by f.created desc")
  List<Map<String, Object>> favorites(long uid);

  @Select(CARD + " where i.owner_id=#{uid} and i.status!='DELETED' order by i.id desc")
  List<Map<String, Object>> mine(long uid);

  @Select(
      CARD
          + " where i.id=#{id} and (i.owner_id=#{uid} or #{admin} or (u.enabled and"
          + " i.status='LIVE'))")
  Map<String, Object> detail(long uid, long id, boolean admin);

  @Select("select url from item_images where item_id=#{id} order by seq")
  List<String> images(long id);

  @Select(
      "select r.stars,r.content,u.nickname from reviews r join users u on u.id=r.author where"
          + " recipient=#{owner} order by r.created desc")
  List<Map<String, Object>> reviews(long owner);

  @Select("select count(*) from items where owner_id=#{uid} and status<>'DELETED'")
  int mineCount(long uid);

  @Select("select count(*) from items where category_id=#{cid} and status='LIVE'")
  int liveCountByCategory(long cid);

  @Select("select count(*) from item_images where item_id=#{id} and url=#{url}")
  int hasImage(long id, String url);

  @Delete("delete from item_images where item_id=#{id}")
  int removeImages(long id);

  @Insert("insert into item_images values(#{id},#{seq},#{url})")
  int addImage(long id, int seq, String url);

  @Update("update items set status=#{state} where id=#{id}")
  int transition(String state, long id);

  @Delete("delete from favorites where user_id=#{uid} and item_id=#{id}")
  int removeFavorite(long uid, long id);

  @Select(
      "select count(*) from items i join users u on u.id=i.owner_id where i.id=#{id} and"
          + " i.status='LIVE' and u.enabled")
  int available(long id);

  @Insert("insert into favorites(user_id,item_id) values(#{uid},#{id})")
  int addFavorite(long uid, long id);

  @Select("select count(*) from reports where user_id=#{uid} and item_id=#{id} and status='OPEN'")
  int outstanding(long uid, long id);

  @Insert("insert into reports(user_id,item_id,reason) values(#{uid},#{id},#{reason})")
  int report(long uid, long id, String reason);

  @Select(
      CARD
          + " where i.status!='DELETED' order by case when i.status='PENDING' then 0 else 1"
          + " end,i.id desc")
  List<Map<String, Object>> auditQueue(long uid);

  @Select(
      "select r.*,u.nickname,i.title,i.status item_status from reports r join items i on"
          + " i.id=r.item_id join users u on u.id=r.user_id order by r.id desc")
  List<Map<String, Object>> reports();

  @Select("select id from items where owner_id=#{id} and status='LIVE'")
  List<Long> liveItems(long id);

  @Select("select * from reports where id=#{id} and status='OPEN'")
  Map<String, Object> openReport(long id);

  @Update("update reports set status=#{state},handler=#{uid},reply=#{reply} where id=#{id}")
  int resolve(String state, long uid, String reply, long id);

  @Update("update items set status=#{state},reason=#{reason} where id=#{id}")
  int moderate(String state, String reason, long id);

  @Update(
      "update items set created=date_sub(current_timestamp,interval #{days} day) where id=#{id}")
  void setDemoAge(long id, int days);
}
