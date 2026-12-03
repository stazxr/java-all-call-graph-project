package com.github.adrninistrator.jacgserver.lineage.sql;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.expr.SQLPropertyExpr;
import com.alibaba.druid.sql.ast.statement.*;

import java.util.*;

final class MysqlAstEnhancer {
    static void collect(SQLTableSource s, Map<String, String> m) {
        if (s instanceof SQLJoinTableSource) {
            SQLJoinTableSource j = (SQLJoinTableSource) s;
            collect(j.getLeft(), m);
            collect(j.getRight(), m);
        } else if (s instanceof SQLExprTableSource) {
            String t = ((SQLExprTableSource) s).getExpr().toString();
            m.put(s.getAlias() == null ? t : s.getAlias(), t);
        }
    }

    static void enhance(SQLStatement s, SqlLineageResult r) {
        if (!(s instanceof SQLUpdateStatement)) return;
        SQLUpdateStatement u = (SQLUpdateStatement) s;
        if (!(u.getTableSource() instanceof SQLJoinTableSource)) return;
        Map<String, String> m = new LinkedHashMap<>();
        collect(u.getTableSource(), m);
        Set<String> targets = new HashSet<>();
        boolean unknown = false;
        for (SQLUpdateSetItem i : u.getItems()) {
            String t = i.getColumn() instanceof SQLPropertyExpr ? m.get(((SQLPropertyExpr) i.getColumn()).getOwner().toString()) : null;
            if (t == null) unknown = true;
            else targets.add(t);
        }
        for (String t : m.values()) {
            Set<SqlOperation> ops = r.tables.get(t);
            if (ops != null) ops.remove(SqlOperation.UPDATE);
            if (targets.contains(t)) r.add(t, SqlOperation.UPDATE);
            else if (!unknown) r.add(t, SqlOperation.SELECT);
            else if (ops != null && ops.isEmpty()) r.tables.remove(t);
        }
        if (unknown) r.partial("UPDATE_TARGET_UNRESOLVED");
    }
}
