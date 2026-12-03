package demo.lineage;

import java.util.List;

import org.apache.ibatis.annotations.*;

public interface GaussMapper {
    int t30(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t31(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t32(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t33(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t34(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t35(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t36(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);

    int t37(@Param("id") long id, @Param("name") String name, @Param("ids") List<Long> ids, @Param("fragment") String fragment);
}
