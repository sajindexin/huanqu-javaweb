package campus.mapper;

import campus.entity.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.*;
import org.apache.ibatis.annotations.*;

/** 账号、角色、个人资料与附件查询。 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

  @Select("select count(*) from user_roles where user_id=#{id} and role_id=2")
  int isAdmin(long id);

  /** 是否审核员：管理员(2)或审核员(3)。 */
  @Select("select count(*) from user_roles where user_id=#{id} and role_id in (2,3)")
  int isAuditor(long id);

  /** 是否运营：管理员(2)或运营(4)。 */
  @Select("select count(*) from user_roles where user_id=#{id} and role_id in (2,4)")
  int isOperator(long id);

  @Select("select count(*) from user_roles where user_id=#{id} and role_id=#{role}")
  int hasRole(long id, int role);

  @Select("select count(*) from users where id=#{id} and enabled and version=#{version}")
  int validSession(long id, int version);

  @Insert("insert into user_roles values(#{uid},#{role})")
  int grantRole(long uid, int role);

  @Select("select id,username,nickname,bio,avatar from users where id=#{uid}")
  Map<String, Object> profile(long uid);

  @Select("select id,username,nickname,bio,avatar from users where id=#{id}")
  Map<String, Object> publicProfile(long id);

  @Select("select count(*) from reviews where recipient=#{uid}")
  int receivedReviewCount(long uid);

  @Select("select coalesce(round(avg(stars),1),0) from reviews where recipient=#{uid}")
  Object avgStars(long uid);

  @Select(
      "select r.*,u.nickname from reviews r join users u on u.id=r.author where recipient=#{uid}"
          + " order by r.created desc")
  List<Map<String, Object>> received(long uid);

  @Update("update users set version=version+1 where id=#{uid}")
  int revoke(long uid);

  @Select("select password_hash from users where id=#{uid} for update")
  String lockPassword(long uid);

  @Update("update users set password_hash=#{hash},version=version+1 where id=#{uid}")
  int changePassword(String hash, long uid);

  @Update("update users set nickname=#{name},bio=#{bio},avatar=#{avatar} where id=#{uid}")
  int updateProfile(String name, String bio, String avatar, long uid);

  @Select("select count(*) from media where id=#{id} and owner_id=#{uid}")
  int owns(String id, long uid);

  @Insert("insert into media values(#{id},#{uid},#{bytes})")
  int saveMedia(String id, long uid, byte[] bytes);

  @Select("select data from media where id=#{id}")
  Map<String, Object> photo(String id);

  @Select(
      "select id,username,nickname,enabled,created,exists(select 1 from user_roles where"
          + " user_id=u.id and role_id=2) admin from users u order by id desc")
  List<Map<String, Object>> accounts();

  @Update("update users set enabled=#{enable},version=version+1 where id=#{id}")
  int setEnabled(boolean enable, long id);

  @Select("select count(*) from roles")
  int roles();

  @Insert("insert into roles values(1,'USER'),(2,'ADMIN'),(3,'AUDITOR'),(4,'OPERATOR')")
  void initRoles();
}
