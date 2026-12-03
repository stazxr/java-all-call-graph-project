package demo.lineage;

import java.sql.*;

public class JdbcBatchProbeService {
    public void q01(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("UPDATE batch_first SET x=1");
        s.addBatch("DELETE FROM batch_second");
        s.executeBatch();
    }

    public void q02(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM batch_old");
        s.clearBatch();
        s.addBatch("UPDATE batch_new SET x=1");
        s.executeBatch();
    }

    public void q03(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM batch_clear");
        s.clearBatch();
        s.executeBatch();
    }

    public void q04(Connection c) throws SQLException {
        Statement s = c.createStatement();
        Statement alias = s;
        alias.addBatch("DELETE FROM batch_alias");
        s.executeBatch();
    }

    public void q05(Connection c) throws SQLException {
        Statement a = c.createStatement();
        Statement b = c.createStatement();
        a.addBatch("DELETE FROM batch_a");
        b.addBatch("UPDATE batch_b SET x=1");
        a.executeBatch();
        b.executeBatch();
    }

    public void q06(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("INSERT INTO batch_prepared(id) VALUES (?)");
        p.setInt(1, 1);
        p.addBatch();
        p.clearBatch();
        p.setInt(1, 2);
        p.addBatch();
        p.executeLargeBatch();
    }

    public void q07(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM batch_round1");
        s.executeBatch();
        s.addBatch("DELETE FROM batch_round2");
        s.executeBatch();
    }

    public void q08(Connection c, boolean flag) throws SQLException {
        Statement s = c.createStatement();
        if (flag) s.addBatch("DELETE FROM batch_branch_a");
        else s.addBatch("DELETE FROM batch_branch_b");
        s.executeBatch();
    }

    public void q09(Connection c, int n) throws SQLException {
        Statement s = c.createStatement();
        for (int i = 0; i < n; i++) s.addBatch("DELETE FROM batch_loop");
        s.executeBatch();
    }

    public void q10(Connection c) throws SQLException {
        Statement s = c.createStatement();
        add(s);
        s.executeBatch();
    }

    public void q11(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM batch_relay");
        run(s);
    }

    public void q12(Connection c) throws SQLException {
        Statement s = create(c);
        s.addBatch("DELETE FROM batch_return");
        s.executeBatch();
    }

    public void q13(Connection c) throws SQLException {
        Statement s = c.createStatement();
        s.addBatch("DELETE FROM batch_closed");
        s.close();
    }

    public void q14(Statement a, Statement b) throws SQLException {
        a.addBatch("DELETE FROM batch_param_a");
        b.addBatch("DELETE FROM batch_param_b");
        a.executeBatch();
        b.executeBatch();
    }

    private void add(Statement s) throws SQLException {
        s.addBatch("DELETE FROM batch_helper");
    }

    private void run(Statement s) throws SQLException {
        s.executeBatch();
    }

    private Statement create(Connection c) throws SQLException {
        return c.createStatement();
    }
}
