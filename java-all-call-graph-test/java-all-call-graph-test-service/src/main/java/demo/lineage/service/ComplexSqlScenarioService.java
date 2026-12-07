package demo.lineage.service;

import demo.lineage.mapper.ComplexSqlMapper;

import java.util.*;
import java.sql.*;
import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ComplexSqlScenarioService {
    private final ComplexSqlMapper mapper;
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    private final DataSource ds;

    public ComplexSqlScenarioService(ComplexSqlMapper mapper, JdbcTemplate jdbc, DataSource ds) {
        this.mapper = mapper;
        this.jdbc = jdbc;
        this.ds = ds;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    private String buildSql() {
        return "SELECT o.id FROM demo_order o JOIN demo_user u ON u.id=o.user_id WHERE u.id=?";
    }

    public void join(Long id, String name, List<Long> ids, String table) {
        mapper.join(id, name, ids, table);
    }

    public void subquery(Long id, String name, List<Long> ids, String table) {
        mapper.subquery(id, name, ids, table);
    }

    public void union(Long id, String name, List<Long> ids, String table) {
        mapper.union(id, name, ids, table);
    }

    public void cte(Long id, String name, List<Long> ids, String table) {
        mapper.cte(id, name, ids, table);
    }

    public void derived(Long id, String name, List<Long> ids, String table) {
        mapper.derived(id, name, ids, table);
    }

    public void insertSelect(Long id, String name, List<Long> ids, String table) {
        mapper.insertSelect(id, name, ids, table);
    }

    public void updateJoin(Long id, String name, List<Long> ids, String table) {
        mapper.updateJoin(id, name, ids, table);
    }

    public void deleteExists(Long id, String name, List<Long> ids, String table) {
        mapper.deleteExists(id, name, ids, table);
    }

    public void upsert(Long id, String name, List<Long> ids, String table) {
        mapper.upsert(id, name, ids, table);
    }

    public void dynamic(Long id, String name, List<Long> ids, String table) {
        mapper.dynamic(id, name, ids, table);
    }

    public void dynamicUpdate(Long id, String name, List<Long> ids, String table) {
        mapper.dynamicUpdate(id, name, ids, table);
    }

    public void dynamicTable(Long id, String name, List<Long> ids, String table) {
        mapper.dynamicTable(id, name, ids, table);
    }

    public void window(Long id, String name, List<Long> ids, String table) {
        mapper.window(id, name, ids, table);
    }

    public void annotationJoin(Long id, String name, List<Long> ids, String table) {
        mapper.annotationJoin(id, name, ids, table);
    }

    public void annotationInsert(Long id, String name, List<Long> ids, String table) {
        mapper.annotationInsert(id, name, ids, table);
    }

    public void annotationUpdate(Long id, String name, List<Long> ids, String table) {
        mapper.annotationUpdate(id, name, ids, table);
    }

    public void annotationDelete(Long id, String name, List<Long> ids, String table) {
        mapper.annotationDelete(id, name, ids, table);
    }

    public void annotationScript(Long id, String name, List<Long> ids, String table) {
        mapper.annotationScript(id, name, ids, table);
    }

    public void annotationProvider(Long id, String name, List<Long> ids, String table) {
        mapper.annotationProvider(id, name, ids, table);
    }

    public void jdbcJoin(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.queryForList("SELECT u.id FROM demo_user u JOIN demo_order o ON o.user_id=u.id WHERE u.id=?", id);
    }

    public void jdbcInsertSelect(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.update("INSERT INTO demo_order_history(id,user_id,amount) SELECT id,user_id,amount FROM demo_order WHERE user_id=?", id);
    }

    public void jdbcNamed(Long id, String name, List<Long> ids, String table) throws SQLException {
        named.queryForList("SELECT o.id FROM demo_order o WHERE EXISTS (SELECT 1 FROM demo_user u WHERE u.id=o.user_id AND u.id=:id)", Collections.singletonMap("id", id));
    }

    public void jdbcBuilder(Long id, String name, List<Long> ids, String table) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id FROM demo_order o");
        sql.append(" JOIN demo_user u ON u.id=o.user_id");
        if (name != null) sql.append(" WHERE u.user_name=?");
        jdbc.queryForList(sql.toString(), name == null ? new Object[0] : new Object[]{name});
    }

    public void jdbcCrossMethod(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.queryForList(buildSql(), id);
    }

    public void jdbcPrepared(Long id, String name, List<Long> ids, String table) throws SQLException {
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE demo_order o JOIN demo_user u ON u.id=o.user_id SET o.amount=o.amount+1 WHERE u.id=?")) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    public void jdbcStatementBatch(Long id, String name, List<Long> ids, String table) throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.addBatch("UPDATE demo_order SET amount=0 WHERE id=1");
            s.addBatch("DELETE FROM demo_order_item WHERE order_id=1");
            s.executeBatch();
        }
    }

    public void jdbcTemplateBatch(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.batchUpdate("UPDATE demo_order SET amount=? WHERE id=?", Collections.singletonList(new Object[]{0, id}));
    }

    public void jdbcCallable(Long id, String name, List<Long> ids, String table) throws SQLException {
        try (Connection c = ds.getConnection(); CallableStatement s = c.prepareCall("{call demo_order_reconcile(?,?)}")) {
            s.setLong(1, id);
            s.registerOutParameter(2, Types.INTEGER);
            s.execute();
        }
    }

    public void jdbcDynamicTable(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.queryForList("SELECT id FROM " + table + " WHERE id=?", id);
    }

    public void jdbcCte(Long id, String name, List<Long> ids, String table) throws SQLException {
        jdbc.queryForList("WITH totals AS (SELECT user_id,SUM(amount) total FROM demo_order GROUP BY user_id) SELECT u.id FROM demo_user u JOIN totals t ON t.user_id=u.id");
    }

    public void jdbcNegative(Long id, String name, List<Long> ids, String table) throws SQLException {
        String sql = "DELETE FROM demo_never_executed";
        Objects.requireNonNull(sql);
    }

    public void all(Long id, String name, List<Long> ids, String table) throws SQLException {
        join(id, name, ids, table);
        subquery(id, name, ids, table);
        union(id, name, ids, table);
        cte(id, name, ids, table);
        derived(id, name, ids, table);
        insertSelect(id, name, ids, table);
        updateJoin(id, name, ids, table);
        deleteExists(id, name, ids, table);
        upsert(id, name, ids, table);
        dynamic(id, name, ids, table);
        dynamicUpdate(id, name, ids, table);
        window(id, name, ids, table);
        annotationJoin(id, name, ids, table);
        annotationInsert(id, name, ids, table);
        annotationUpdate(id, name, ids, table);
        annotationDelete(id, name, ids, table);
        annotationScript(id, name, ids, table);
        annotationProvider(id, name, ids, table);
        jdbcJoin(id, name, ids, table);
        jdbcInsertSelect(id, name, ids, table);
        jdbcNamed(id, name, ids, table);
        jdbcBuilder(id, name, ids, table);
        jdbcCrossMethod(id, name, ids, table);
        jdbcPrepared(id, name, ids, table);
        jdbcStatementBatch(id, name, ids, table);
        jdbcTemplateBatch(id, name, ids, table);
        jdbcCallable(id, name, ids, table);
        jdbcCte(id, name, ids, table);
    }
}
