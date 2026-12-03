package demo.lineage;

import java.sql.*;

public class JdbcBuilderProbeService {
    public void b01(Statement s) throws SQLException {
        s.executeQuery(new StringBuilder().append("SELECT * FROM ").append("builder_chain").toString());
    }

    public void b02(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_local");
        b.append(" WHERE id=1");
        s.executeQuery(b.toString());
    }

    public void b03(Statement s) throws SQLException {
        StringBuffer b = new StringBuffer("SELECT * FROM ");
        b.append("builder_buffer");
        s.executeQuery(b.toString());
    }

    public void b04(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM ");
        StringBuilder a = b;
        a.append("builder_alias");
        s.executeQuery(b.toString());
    }

    public void b05(Statement s) throws SQLException {
        StringBuilder a = new StringBuilder("SELECT * FROM builder_a"), b = new StringBuilder("DELETE FROM builder_b");
        a.append(" WHERE id=1");
        b.append(" WHERE id=2");
        s.executeQuery(a.toString());
        s.executeUpdate(b.toString());
    }

    public void b06(Statement s, String table) throws SQLException {
        s.executeQuery(new StringBuilder("SELECT * FROM ").append(table).toString());
    }

    public void b07(Statement s, String suffix) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_suffix");
        b.append(suffix);
        s.executeQuery(b.toString());
    }

    public void b08(Statement s, boolean flag) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM ");
        if (flag) b.append("builder_branch_a");
        else b.append("builder_branch_b");
        s.executeQuery(b.toString());
    }

    public void b09(Statement s, int n) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_loop");
        for (int i = 0; i < n; i++) b.append(" WHERE id=1");
        s.executeQuery(b.toString());
    }

    public void b10(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_old");
        b.setLength(0);
        b.append("SELECT * FROM builder_reset");
        s.executeQuery(b.toString());
    }

    public void b11(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_cross");
        appendSuffix(b, " WHERE id=1");
        s.executeQuery(b.toString());
    }

    public void appendSuffix(StringBuilder b, String suffix) {
        b.append(suffix);
    }

    public void b12(Statement s) throws SQLException {
        s.executeQuery(build("builder_return"));
    }

    public String build(String table) {
        return new StringBuilder("SELECT * FROM ").append(table).toString();
    }

    public void b13(Statement s) throws SQLException {
        executeSql(s, "builder_caller_a");
    }

    public void b14(Statement s) throws SQLException {
        executeSql(s, "builder_caller_b");
    }

    public void executeSql(Statement s, String table) throws SQLException {
        s.executeQuery(new StringBuilder("SELECT * FROM ").append(table).toString());
    }

    public void b15(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_snapshot");
        String sql = b.toString();
        b.append(" UNION SELECT * FROM builder_later");
        s.executeQuery(sql);
        s.executeQuery(b.toString());
    }

    public void b16(Statement s, String table) throws SQLException {
        s.executeQuery("SELECT * FROM " + table);
    }

    public void b17(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_typed WHERE id=");
        b.append(42).append(' ');
        s.executeQuery(b.toString());
    }

    public void b18(Statement s) throws SQLException {
        StringBuilder b = new StringBuilder("SELECT * FROM builder_unused");
        b.append(" WHERE id=1");
    }
}
