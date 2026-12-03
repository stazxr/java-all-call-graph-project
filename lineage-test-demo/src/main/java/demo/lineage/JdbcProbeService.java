package demo.lineage;

import java.sql.*;

public class JdbcProbeService {
    private static final String SQL = "SELECT * FROM probe_static";

    public void p01(Statement s) throws SQLException {
        s.executeQuery("SELECT * FROM probe_direct");
    }

    public void p02(Statement s) throws SQLException {
        String sql = "SELECT * FROM probe_local";
        s.executeQuery(sql);
    }

    public void p03(Statement s) throws SQLException {
        s.executeQuery(SQL);
    }

    public void p04(Statement s) throws SQLException {
        s.executeQuery("SELECT * FROM " + "probe_fold");
    }

    public void p05(Statement s, String table) throws SQLException {
        s.executeQuery("SELECT * FROM " + table);
    }

    public void p06(Statement s, String suffix) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM probe_builder");
        b.append(suffix);
        s.executeQuery(b.toString());
    }

    public void p07(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("UPDATE probe_prepared SET x=?");
        p.setInt(1, 1);
        p.executeUpdate();
    }

    public void p08(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("DELETE FROM probe_alias WHERE id=?");
        PreparedStatement q = p;
        q.executeUpdate();
    }

    public void p09(Statement s) throws SQLException {
        executeArg(s, "SELECT * FROM probe_arg");
    }

    public void executeArg(Statement s, String sql) throws SQLException {
        s.executeQuery(sql);
    }

    public void p10(Statement s) throws SQLException {
        s.executeQuery(buildSql());
    }

    public String buildSql() {
        return "SELECT * FROM probe_return";
    }

    public void p11(Statement s) throws SQLException {
        s.addBatch("UPDATE probe_batch SET x=1");
        s.addBatch("DELETE FROM probe_batch2");
        s.executeBatch();
    }

    public void p12(Connection c) throws SQLException {
        CallableStatement p = c.prepareCall("{call probe_schema.proc_update(?)}");
        p.execute();
    }

    public void p13(Statement s, boolean flag) throws SQLException {
        String sql;
        if (flag) sql = "SELECT * FROM probe_a";
        else sql = "SELECT * FROM probe_b";
        s.executeQuery(sql);
    }

    public void p14(Statement s) throws SQLException {
        s.executeUpdate("UPDATE probe_first SET x=1");
        s.executeUpdate("DELETE FROM probe_second");
    }

    public void p15(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("DELETE FROM probe_only");
        p.close();
    }
}
