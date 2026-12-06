package demo.lineage.mapper;

import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {
    @Select("SELECT id, user_name FROM demo_user WHERE id = #{id}")
    UserRecord selectAnnotation(@Param("id") Long id);

    UserRecord selectById(@Param("id") Long id);

    List<UserRecord> search(Map<String, Object> condition);

    int insertUser(UserRecord user);

    int updateUser(UserRecord user);

    int deleteUser(@Param("id") Long id);

    int batchInsert(@Param("list") List<UserRecord> list);

    int batchUpdate(@Param("list") List<UserRecord> list);

    @SelectProvider(type = UserSqlProvider.class, method = "selectByName")
    List<UserRecord> selectByProvider(@Param("name") String name);
}
