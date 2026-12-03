package demo.lineage;

import java.sql.*;

public class JdbcBoundaryService {
    public void p16(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("INSERT INTO boundary_insert(id) VALUES (?)");
        p.setInt(1, 1);
        p.addBatch();
        p.executeBatch();
    }

    public void p17(Statement s) throws SQLException {
        s.executeUpdate("INSERT INTO boundary_overload(id) VALUES (1)", Statement.RETURN_GENERATED_KEYS);
    }

    public void p18(Statement s) throws SQLException {
        s.addBatch("DELETE FROM boundary_cleared");
        s.clearBatch();
        s.executeBatch();
    }

    public void p19(Statement a, Statement b) throws SQLException {
        a.addBatch("UPDATE boundary_a SET x=1");
        b.addBatch("DELETE FROM boundary_b");
        a.executeBatch();
        b.executeBatch();
    }

    public void p20(Statement s) throws SQLException {
        s.addBatch("DELETE FROM boundary_not_executed");
    }

    public void p21(Statement s) throws SQLException {
        s.addBatch("UPDATE boundary_old SET x=1");
        s.executeBatch();
        s.addBatch("DELETE FROM boundary_new");
        s.executeBatch();
    }

    public void p22(Statement s) throws SQLException {
        s.executeLargeUpdate("UPDATE boundary_large SET x=1");
    }

    public void p23(Statement s) throws SQLException {
        s.addBatch("DELETE FROM boundary_large_batch");
        s.executeLargeBatch();
    }

    public void p24(Statement s) throws SQLException {
        s.executeUpdate("UPDATE boundary_gauss SET x=1 FROM boundary_source WHERE boundary_gauss.id=boundary_source.id");
    }

    public void p25(Statement s) throws SQLException {
        s.executeQuery("SELECT * FROM (");
    }
}
