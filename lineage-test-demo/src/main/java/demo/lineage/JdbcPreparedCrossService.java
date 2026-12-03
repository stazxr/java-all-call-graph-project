package demo.lineage;

import java.sql.*;

public class JdbcPreparedCrossService {
    public void s02(Connection c) throws SQLException {
        relay(c.prepareStatement("UPDATE prepared_relay SET x=?"));
    }

    public void relay(PreparedStatement p) throws SQLException {
        run(p);
    }

    public void run(PreparedStatement p) throws SQLException {
        p.executeUpdate();
    }

    public void s03(Connection c) throws SQLException {
        create(c, "DELETE FROM prepared_return WHERE id=?").executeUpdate();
    }

    public PreparedStatement create(Connection c, String sql) throws SQLException {
        return c.prepareStatement(sql);
    }

    public void s04a(Connection c) throws SQLException {
        run(c.prepareStatement("UPDATE prepared_a SET x=?"));
    }

    public void s04b(Connection c) throws SQLException {
        run(c.prepareStatement("DELETE FROM prepared_b WHERE id=?"));
    }

    public void s05(Connection c) throws SQLException {
        PreparedStatement p = c.prepareStatement("UPDATE prepared_alias SET x=?");
        PreparedStatement q = p;
        run(q);
    }

    public void s06(PreparedStatement p) throws SQLException {
        run(p);
    }

    public void s07(Connection c) throws SQLException {
        runCall(c.prepareCall("{call probe_schema.prepared_proc(?)}"));
    }

    public void runCall(CallableStatement p) throws SQLException {
        p.execute();
    }

    public void s08(Connection c) throws SQLException {
        c.prepareStatement("DELETE FROM prepared_only").close();
    }
}
