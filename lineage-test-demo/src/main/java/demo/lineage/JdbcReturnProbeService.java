package demo.lineage;

import java.sql.*;

public class JdbcReturnProbeService {
    public void r01(Statement s) throws SQLException {
        s.executeQuery(constSql());
    }

    public String constSql() {
        return "SELECT * FROM return_const";
    }

    public void r02(Statement s) throws SQLException {
        s.executeQuery(identity("SELECT * FROM return_arg"));
    }

    public String identity(String sql) {
        return sql;
    }

    public void r03(Statement s) throws SQLException {
        s.executeQuery(forward());
    }

    public String forward() {
        return constSql();
    }

    public void r04(Statement s, boolean flag) throws SQLException {
        s.executeQuery(choose(flag));
    }

    public String choose(boolean flag) {
        if (flag) return "SELECT * FROM return_a";
        return "SELECT * FROM return_b";
    }

    public void r05(Statement s) throws SQLException {
        relay(s, "SELECT * FROM return_relay");
    }

    public void relay(Statement s, String sql) throws SQLException {
        sink(s, sql);
    }

    public void sink(Statement s, String sql) throws SQLException {
        s.executeQuery(sql);
    }

    public void r06a(Statement s) throws SQLException {
        sink(s, "SELECT * FROM return_caller_a");
    }

    public void r06b(Statement s) throws SQLException {
        sink(s, "SELECT * FROM return_caller_b");
    }

    public void r07(Statement s, int n) throws SQLException {
        s.executeQuery(recursive(n));
    }

    public String recursive(int n) {
        if (n <= 0) return "SELECT * FROM return_recursive";
        return recursive(n - 1);
    }

    public void r08(Connection c) throws SQLException {
        runPrepared(c.prepareStatement("UPDATE return_prepared SET x=?"));
    }

    public void runPrepared(PreparedStatement p) throws SQLException {
        p.setInt(1, 1);
        p.executeUpdate();
    }

    public void r09(Statement s, String sql) throws SQLException {
        sink(s, sql);
    }
}
