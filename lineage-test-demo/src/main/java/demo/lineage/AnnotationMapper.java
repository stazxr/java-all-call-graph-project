package demo.lineage;

import java.util.List;

import org.apache.ibatis.annotations.*;

public interface AnnotationMapper {
    @Select("SELECT count(*) FROM a_user WHERE id=#{id}")
    int t01(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Insert("INSERT INTO a_user(id,name) VALUES(#{id},#{name})")
    int t02(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Update("UPDATE a_user SET name=#{name} WHERE id=#{id}")
    int t03(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Delete("DELETE FROM a_user WHERE id=#{id}")
    int t04(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select({"SELECT count(*)", "FROM a_user u JOIN a_role r ON u.id=r.id", "WHERE u.id=#{id}"})
    int t05(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select({"<script>", "SELECT count(*) FROM a_user", "<where><if test='name != null'>AND name=#{name}</if></where>", "</script>"})
    int t06(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @SelectProvider(type = DemoProvider.class, method = "sql")
    int t07(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select("SELECT count(*) FROM ${fragment}")
    int t08(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select("SELECT count(*) FROM a_user ${fragment}")
    int t09(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select("{call app.proc_sync(#{id})}")
    int t10(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    @Select("SELECT FROM WHERE")
    int t11(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);
}
