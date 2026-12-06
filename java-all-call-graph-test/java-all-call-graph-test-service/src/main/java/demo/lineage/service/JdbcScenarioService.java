package demo.lineage.service;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.*;
import java.util.List;

@Service
public class JdbcScenarioService {
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public JdbcScenarioService(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    public void jdbcRead(Long id) {
        jdbcTemplate.queryForList("SELECT id, user_name FROM demo_user WHERE id = " + id);
        jdbcTemplate.query("SELECT id FROM demo_order WHERE id = ?", new Object[]{id}, (rs, row) -> rs.getLong(1));
    }

    public void jdbcStatement() throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.executeQuery("SELECT id FROM demo_user");
            s.executeUpdate("UPDATE demo_user SET user_name='x' WHERE id=1");
        }
    }

    public void jdbcPrepared(Long id, String name) throws SQLException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id FROM demo_user WHERE id=? AND user_name=?")) {
            ps.setLong(1, id);
            ps.setString(2, name);
            ps.executeQuery();
        }
    }

    public void jdbcCallable(Long id) throws SQLException {
        try (Connection c = dataSource.getConnection();
             CallableStatement cs = c.prepareCall("{call demo_user_proc(?)}")) {
            cs.setLong(1, id);
            cs.execute();
        }
    }

    public void jdbcBatch(List<String> names) throws SQLException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO demo_user(user_name) VALUES(?)")) {
            for (String name : names) {
                ps.setString(1, name);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void jdbcDynamic(String tableName, Long id) throws SQLException {
        String sql = "SELECT * FROM " + tableName + " WHERE id = " + id;
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.executeQuery(sql);
        }
    }
}
