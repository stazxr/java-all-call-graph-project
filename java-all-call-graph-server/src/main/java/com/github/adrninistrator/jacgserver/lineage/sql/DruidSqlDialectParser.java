package com.github.adrninistrator.jacgserver.lineage.sql;

import com.alibaba.druid.DbType;
import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.visitor.SchemaStatVisitor;
import com.alibaba.druid.stat.TableStat;

import java.util.*;

public final class DruidSqlDialectParser implements SqlDialectParser {
    public SqlLineageResult parse(String sql, SqlDialect dialect) {
        return parseInternal(sql, dialect, false);
    }

    public SqlLineageResult parseMapper(String sql, SqlDialect dialect) {
        return parseInternal(sql, dialect, true);
    }

    private SqlLineageResult parseInternal(String sql, SqlDialect dialect, boolean mapper) {
        Objects.requireNonNull(sql);
        Objects.requireNonNull(dialect);
        SqlLineageResult r = new SqlLineageResult(sql, dialect);
        if (sql.contains("${")) r.partial("DYNAMIC_SUBSTITUTION: table or SQL fragment may be unresolved");
        if (mapper) sql = MybatisParameterNormalizer.normalize(sql);
        // Conservative recognition of a single CALL, not a procedure body.
        java.util.regex.Matcher call = java.util.regex.Pattern.compile("(?is)^\\s*(?:\\{\\s*(?:\\?\\s*=\\s*)?)?CALL\\s+([a-z_][a-z0-9_$]*(?:\\.[a-z_][a-z0-9_$]*)*)\\s*\\([^;]*\\)\\s*\\}?\\s*;?\\s*$").matcher(sql);
        if (call.matches() && (sql.trim().startsWith("{") == sql.trim().replaceFirst(";\\s*$", "").trim().endsWith("}"))) {
            r.procedures.add(call.group(1));
            return r;
        }
        DbType db = dialect == SqlDialect.MYSQL ? DbType.mysql : DbType.postgresql;
        try {
            List<SQLStatement> statements = SQLUtils.parseStatements(sql, db);
            if (statements.isEmpty()) throw new IllegalArgumentException("Empty AST");
            for (SQLStatement s : statements) {
                SchemaStatVisitor v = SQLUtils.createSchemaStatVisitor(db);
                s.accept(v);
                SqlLineageResult one = new SqlLineageResult(sql, dialect);
                for (Map.Entry<TableStat.Name, TableStat> e : v.getTables().entrySet()) {
                    String t = e.getKey().toString();
                    TableStat a = e.getValue();
                    if (a.getSelectCount() > 0) one.add(t, SqlOperation.SELECT);
                    if (a.getInsertCount() > 0) one.add(t, SqlOperation.INSERT);
                    if (a.getUpdateCount() > 0) one.add(t, SqlOperation.UPDATE);
                    if (a.getDeleteCount() > 0) one.add(t, SqlOperation.DELETE);
                }
                if (dialect == SqlDialect.GAUSS) GaussAstEnhancer.enhance(s, one);
                else MysqlAstEnhancer.enhance(s, one);
                for (TableStat.Name t : v.getTables().keySet())
                    if (!one.tables.containsKey(t.toString())) one.partial("UNCLASSIFIED_TABLE: " + t);
                if (dialect == SqlDialect.GAUSS) s.accept(new com.alibaba.druid.sql.visitor.SQLASTVisitorAdapter() {
                    public boolean visit(com.alibaba.druid.sql.ast.statement.SQLExprTableSource t) {
                        String raw = t.getExpr().toString();
                        if (raw.contains("\"")) {
                            String plain = raw.replace("\"", "");
                            Set<SqlOperation> ops = one.tables.remove(plain);
                            if (ops != null)
                                one.tables.computeIfAbsent(raw, k -> EnumSet.noneOf(SqlOperation.class)).addAll(ops);
                        }
                        return true;
                    }
                });
                one.tables.forEach((t, ops) -> ops.forEach(o -> r.add(t, o)));
                for (String w : one.warnings) r.partial(w);
                if (one.tables.isEmpty()) r.partial("NO_TABLE_IDENTIFIED: " + s.getClass().getSimpleName());
            }
        } catch (RuntimeException e) {
            r.status = r.tables.isEmpty() ? SqlParseStatus.FAILED : SqlParseStatus.PARTIAL;
            r.warnings.add(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return r;
    }
}