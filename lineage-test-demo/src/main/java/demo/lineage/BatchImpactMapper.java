package demo.lineage;

import org.apache.ibatis.annotations.*;

public interface BatchImpactMapper {
    @Select("SELECT count(*) FROM batch_impact_user WHERE id=#{id}")
    int read(@Param("id") long id);

    @Update("UPDATE batch_impact_user SET name=#{name} WHERE id=1")
    int update(@Param("name") String name);

    @Delete("DELETE FROM batch_impact_user WHERE id=1")
    int remove();
}
