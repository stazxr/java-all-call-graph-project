package demo.lineage.mapper;

import java.util.Map;

import org.apache.ibatis.jdbc.SQL;

public class ComplexSqlProvider {
    public String build(Map<String, Object> args) {
        SQL sql = new SQL().SELECT("o.id").FROM("demo_order o").JOIN("demo_user u ON u.id=o.user_id");
        if (args.get("name") != null) sql.WHERE("u.user_name=#{name}");
        return sql.toString();
    }
}
