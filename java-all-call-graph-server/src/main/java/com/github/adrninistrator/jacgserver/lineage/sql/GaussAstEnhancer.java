package com.github.adrninistrator.jacgserver.lineage.sql;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.statement.*;
import com.alibaba.druid.sql.dialect.postgresql.ast.stmt.PGInsertStatement;

import java.util.*;

final class GaussAstEnhancer {
    static void source(SQLTableSource s, SqlOperation op, SqlLineageResult r, Set<String> ctes) {
        if (s == null) return;
        if (s instanceof SQLExprTableSource) {
            String name = ((SQLExprTableSource) s).getExpr().toString();
            if (!ctes.contains(name)) r.add(name, op);
        } else if (s instanceof SQLJoinTableSource) {
            SQLJoinTableSource j = (SQLJoinTableSource) s;
            source(j.getLeft(), op, r, ctes);
            source(j.getRight(), op, r, ctes);
        } else if (!(s instanceof SQLSubqueryTableSource))
            r.partial("UNHANDLED_TABLE_SOURCE: " + s.getClass().getSimpleName());
    }

    static Set<String> ctes(SQLWithSubqueryClause w) {
        Set<String> names = new HashSet<>();
        if (w != null) for (SQLWithSubqueryClause.Entry e : w.getEntries()) names.add(e.getAlias());
        return names;
    }

    static void enhance(SQLStatement s, SqlLineageResult r) {
        if (s instanceof SQLUpdateStatement) {
            SQLUpdateStatement u = (SQLUpdateStatement) s;
            source(u.getFrom(), SqlOperation.SELECT, r, ctes(u.getWith()));
        }
        if (s instanceof SQLDeleteStatement) {
            SQLDeleteStatement d = (SQLDeleteStatement) s;
            source(d.getUsing(), SqlOperation.SELECT, r, ctes(d.getWith()));
        }
        if (s instanceof SQLMergeStatement) {
            SQLMergeStatement m = (SQLMergeStatement) s;
            source(m.getUsing(), SqlOperation.SELECT, r, Collections.emptySet());
            if (m.getUpdateClause() != null) {
                source(m.getInto(), SqlOperation.UPDATE, r, Collections.emptySet());
                if (m.getUpdateClause().getDeleteWhere() != null)
                    source(m.getInto(), SqlOperation.DELETE, r, Collections.emptySet());
            }
            if (m.getInsertClause() != null) source(m.getInto(), SqlOperation.INSERT, r, Collections.emptySet());
        }
        if (s instanceof PGInsertStatement) {
            PGInsertStatement p = (PGInsertStatement) s;
            if (!p.isOnConflictDoNothing() && p.getOnConflictUpdateSetItems() != null && !p.getOnConflictUpdateSetItems().isEmpty())
                source(p.getTableSource(), SqlOperation.UPDATE, r, Collections.emptySet());
        }
    }
}