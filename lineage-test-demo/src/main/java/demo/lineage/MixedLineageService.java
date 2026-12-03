package demo.lineage;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;

import demo.lineage.MysqlMapper;
import demo.lineage.AnnotationMapper;

public class MixedLineageService {
    public void mixed(MysqlMapper xml, AnnotationMapper annotation, Statement s) throws SQLException {
        xml.t12(1L, "name", Collections.emptyList(), "");
        annotation.t01(1L, "name", Collections.emptyList(), "");
        s.executeQuery("SELECT count(*) FROM x_user");
        s.executeUpdate("DELETE FROM a_user WHERE id=1");
    }

    public void contexts(Statement s) throws SQLException {
        execute(s, "DELETE FROM mixed_a");
        execute(s, "DELETE FROM mixed_b");
    }

    public void execute(Statement s, String sql) throws SQLException {
        s.executeUpdate(sql);
    }

    public void procedure(Connection c) throws SQLException {
        CallableStatement p = c.prepareCall("{call mixed_schema.sync_data(?)}");
        p.execute();
    }

    public void partial(Statement s, String sql) throws SQLException {
        s.executeUpdate("DELETE FROM mixed_known");
        s.executeUpdate(sql);
    }

    public void batch(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM mixed_cleared");
        s.clearBatch();
        s.addBatch("UPDATE mixed_batch SET x=1");
        s.executeBatch();
    }
}
