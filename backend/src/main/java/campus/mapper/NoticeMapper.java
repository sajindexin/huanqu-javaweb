package campus.mapper;

import campus.entity.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.*;
import org.apache.ibatis.annotations.*;

/** 按当前用户读取站内信，批量标记已读。 */
@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {

  @Select("select count(*) from notices where user_id=#{uid} and not seen")
  long unread(long uid);

  @Select("select * from notices where user_id=#{uid} order by id desc")
  List<Map<String, Object>> inbox(long uid);

  @Update("update notices set seen=true where user_id=#{uid}")
  void markRead(long uid);

  @Update("update notices set seen=true where id=#{id} and user_id=#{uid}")
  int markOneRead(long id, long uid);
}
