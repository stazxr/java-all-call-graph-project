package demo.lineage.mapper;

import org.apache.ibatis.annotations.*;

import java.util.Map;

@Mapper
public interface OrderMapper {
    Map<String, Object> findOrder(@Param("id") Long id);

    int saveOrder(@Param("id") Long id, @Param("userId") Long userId, @Param("amount") Integer amount);

    Map<String, Object> findByCondition(Map<String, Object> condition);

    @Select("SELECT id, user_id, amount FROM demo_order WHERE user_id = #{userId}")
    java.util.List<Map<String, Object>> findByUser(@Param("userId") Long userId);
}
