package demo.lineage.mapper;

import org.apache.ibatis.annotations.Param;

public class UserSqlProvider {
    public String selectByName(@Param("name") String name) {
        return "SELECT id, user_name FROM demo_user WHERE user_name = #{name}";
    }
}
