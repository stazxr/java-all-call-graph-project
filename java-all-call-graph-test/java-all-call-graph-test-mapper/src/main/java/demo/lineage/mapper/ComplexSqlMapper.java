package demo.lineage.mapper;

import org.apache.ibatis.annotations.*;

import java.util.*;

@Mapper
public interface ComplexSqlMapper {
    List<Map<String, Object>> join(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> subquery(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> union(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> cte(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> derived(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    int insertSelect(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    int updateJoin(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    int deleteExists(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    int upsert(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> dynamic(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    int dynamicUpdate(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> dynamicTable(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    List<Map<String, Object>> window(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @Select("SELECT u.id FROM demo_user u JOIN demo_order o ON o.user_id=u.id WHERE o.amount > 0")
    List<Map<String, Object>> annotationJoin(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @Insert("INSERT INTO demo_order_history(id,user_id,amount) SELECT id,user_id,amount FROM demo_order")
    int annotationInsert(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @Update("UPDATE demo_user SET user_name=#{name} WHERE id IN (SELECT user_id FROM demo_order)")
    int annotationUpdate(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @Delete("DELETE FROM demo_order_item WHERE order_id IN (SELECT id FROM demo_order WHERE user_id=#{id})")
    int annotationDelete(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @Select("<script>SELECT o.id FROM demo_order o <where><if test=\"id != null\">o.user_id=#{id}</if><if test=\"name != null\">AND EXISTS (SELECT 1 FROM demo_user u WHERE u.id=o.user_id AND u.user_name=#{name})</if></where></script>")
    List<Map<String, Object>> annotationScript(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);

    @SelectProvider(type = ComplexSqlProvider.class, method = "build")
    List<Map<String, Object>> annotationProvider(@Param("id") Long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("table") String table);
}
