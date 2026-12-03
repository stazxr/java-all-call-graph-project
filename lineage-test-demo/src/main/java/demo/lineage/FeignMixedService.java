package demo.lineage;

import java.sql.Statement;
import java.sql.SQLException;
import java.util.Collections;

import demo.lineage.FeignProbeService.UserClient;

public class FeignMixedService {
    public void mixed(MysqlMapper xml, AnnotationMapper annotation, Statement s, UserClient client) throws SQLException {
        xml.t12(1L, "name", Collections.emptyList(), "");
        annotation.t01(1L, "name", Collections.emptyList(), "");
        s.executeQuery("SELECT count(*) FROM x_user");
        s.executeUpdate("DELETE FROM a_user WHERE id=1");
        client.get(1L);
    }
}
