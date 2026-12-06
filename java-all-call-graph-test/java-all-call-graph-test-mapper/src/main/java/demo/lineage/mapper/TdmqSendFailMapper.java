package demo.lineage.mapper;

import org.apache.ibatis.annotations.*;

@Mapper
public interface TdmqSendFailMapper {
    @Insert("INSERT INTO demo_tdmq_send_fail(topic) VALUES(#{topic})")
    int insertFailMessage(@Param("topic") String topic);
}
