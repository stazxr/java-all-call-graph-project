package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.util.*;

/**
 * Method-local, potential execution lineage; call ID order is not control flow.
 */
public final class JdbcExtractor {
    private final SqlDialect dialect;

    public JdbcExtractor(SqlDialect dialect) {
        this.dialect = Objects.requireNonNull(dialect);
    }

    private static boolean statement(Call c) {
        return c.method.startsWith("java.sql.Statement:") || c.method.startsWith("java.sql.PreparedStatement:") || c.method.startsWith("java.sql.CallableStatement:");
    }

    private static final Set<String> SPRING_OWNERS = new HashSet<>(Arrays.asList(
            "org.springframework.jdbc.core.JdbcTemplate",
            "org.springframework.jdbc.core.JdbcOperations",
            "org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate",
            "org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations"));
    private static final Set<String> SPRING_METHODS = new HashSet<>(Arrays.asList(
            "query", "queryForList", "queryForObject", "queryForMap", "queryForRowSet",
            "queryForStream", "update", "batchUpdate", "execute"));

    public static boolean springExecution(String method) {
        if (method == null) return false;
        int colon = method.indexOf(':'), paren = method.indexOf('(');
        return colon > 0 && paren > colon && SPRING_OWNERS.contains(method.substring(0, colon))
                && SPRING_METHODS.contains(method.substring(colon + 1, paren));
    }

    public static boolean isJdbcCall(String method) {
        return method != null && (springExecution(method) || method.startsWith("java.sql.Statement:")
                || method.startsWith("java.sql.PreparedStatement:") || method.startsWith("java.sql.CallableStatement:"));
    }

    private static boolean prepare(Call c) {
        return c.method.startsWith("java.sql.Connection:prepareStatement(java.lang.String") || c.method.startsWith("java.sql.Connection:prepareCall(java.lang.String");
    }

    private static String name(Call c) {
        return c.method.substring(c.method.indexOf(':') + 1, c.method.indexOf('('));
    }

    private static boolean stringArg(Call c) {
        return c.method.contains("(java.lang.String,") || c.method.endsWith("(java.lang.String)");
    }

    void emit(Result r, Call e, Call s, java.util.function.IntFunction<JdbcSqlSourceResolver.Resolution> resolver) {
        if (resolver != null) {
            JdbcSqlSourceResolver.Resolution x = resolver.apply(s.id);
            for (String w : x.warnings) r.warn(e, w);
            r.sourceResolutions.put(s.id, x);
            for (String sql : x.sql) parse(r, e, s, sql);
            return;
        }
        if (!s.arg.complete()) {
            r.warn(e, "SQL_SOURCE_UNRESOLVED:" + s.id);
            return;
        }
        for (String sql : new LinkedHashSet<>(s.arg.constants)) {
            parse(r, e, s, sql);
        }
    }

    void parse(Result r, Call e, Call s, String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            r.warn(e, "EMPTY_SQL:" + s.id);
            return;
        }
        SqlLineageResult p = new DruidSqlDialectParser().parse(sql, dialect);
        r.evidence.add(new Evidence(e, s, p));
        r.pairs.addAll(p.pairs());
        r.procedures.addAll(p.procedures);
        if (p.status != SqlParseStatus.SUCCESS) r.warn(e, "SQL_PARSE_" + p.status + ":" + s.id);
    }

    private void prepared(Result r, Call e, Map<Integer, Call> seen, java.util.function.IntFunction<JdbcSqlSourceResolver.Resolution> resolver) {
        if (e.receiver.returns.isEmpty() || !e.receiver.args.isEmpty()) r.warn(e, "PREPARED_RECEIVER_UNRESOLVED");
        for (Integer id : e.receiver.returns) {
            Call s = seen.get(id);
            if (s == null || !prepare(s)) r.warn(e, "PREPARE_SOURCE_UNRESOLVED:" + id);
            else emit(r, e, s, resolver);
        }
    }

    public Result extract(List<Call> input) {
        return extract(input, null);
    }

    public Result extract(List<Call> input, java.util.function.IntFunction<JdbcSqlSourceResolver.Resolution> resolver) {
        return extract(input, resolver, null);
    }

    public Result extract(List<Call> input, java.util.function.IntFunction<JdbcSqlSourceResolver.Resolution> resolver, java.util.function.BiConsumer<Call, Result> receiverResolver) {
        Result r = new Result();
        List<Call> calls = new ArrayList<>(input);
        calls.sort(Comparator.comparingInt(c -> c.id));
        Map<Integer, Call> seen = new HashMap<>();
        Map<String, List<Call>> batch = new HashMap<>();
        Set<String> uncertain = new HashSet<>();
        for (Call c : calls) {
            if (seen.put(c.id, c) != null) throw new IllegalArgumentException("Duplicate call ID " + c.id);
            if (springExecution(c.method)) {
                // Only scalar String SQL in argument 1; callbacks and String[] are not SQL strings.
                if (c.method.substring(c.method.indexOf('(')).startsWith("(java.lang.String,")
                        || c.method.endsWith("(java.lang.String)")) emit(r, c, c, resolver);
                else r.warn(c, "SPRING_JDBC_OVERLOAD_UNSUPPORTED");
                continue;
            }
            if (!statement(c)) continue;
            String n = name(c), key = c.receiver.identity();
            if (n.equals("addBatch")) {
                if (key == null) {
                    r.warn(c, "BATCH_RECEIVER_UNRESOLVED");
                    continue;
                }
                batch.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
                continue;
            }
            if (n.equals("clearBatch") || n.equals("close")) {
                if (key == null) {
                    uncertain.addAll(batch.keySet());
                } else if (batch.containsKey(key)) {
                    uncertain.add(key);
                }
                continue;
            }
            if (n.equals("executeBatch") || n.equals("executeLargeBatch")) {
                if (key == null || uncertain.contains(key) || !batch.containsKey(key)) {
                    r.warn(c, "BATCH_STATE_UNRESOLVED");
                    continue;
                }
                boolean preparedBatch = false;
                for (Call a : batch.remove(key)) {
                    if (stringArg(a)) emit(r, c, a, resolver);
                    else preparedBatch = true;
                }
                if (preparedBatch) prepared(r, c, seen, resolver);
                uncertain.add(key);
                continue;
            }
            if (Arrays.asList("execute", "executeQuery", "executeUpdate", "executeLargeUpdate").contains(n)) {
                if (stringArg(c)) emit(r, c, c, resolver);
                else if (c.method.endsWith("()")) {
                    if (receiverResolver != null) receiverResolver.accept(c, r);
                    else prepared(r, c, seen, resolver);
                } else r.warn(c, "JDBC_OVERLOAD_UNSUPPORTED");
            }
        }
        return r;
    }

    public static final class Source {
        public final List<String> constants;
        public final List<Integer> returns, args;

        public Source(List<String> c, List<Integer> r, List<Integer> a) {
            constants = copy(c);
            returns = copy(r);
            args = copy(a);
        }

        private static <T> List<T> copy(List<T> x) {
            return x == null ? Collections.emptyList() : new ArrayList<>(x);
        }

        boolean complete() {
            return !constants.isEmpty() && returns.isEmpty() && args.isEmpty();
        }

        String identity() {
            if (returns.size() == 1 && args.isEmpty() && constants.isEmpty()) return "R" + returns.get(0);
            if (args.size() == 1 && returns.isEmpty() && constants.isEmpty()) return "A" + args.get(0);
            return null;
        }
    }

    public static final class Call {
        public final int id, line;
        public final String method;
        public final Source receiver, arg;

        public Call(int id, int line, String method, Source receiver, Source arg) {
            this.id = id;
            this.line = line;
            this.method = method;
            this.receiver = receiver;
            this.arg = arg;
        }
    }

    public static final class Evidence {
        public final int executionCallId, sqlCallId, line;
        public final String jdbcMethod;
        public final SqlLineageResult parsed;

        Evidence(Call e, Call s, SqlLineageResult p) {
            executionCallId = e.id;
            sqlCallId = s.id;
            line = e.line;
            jdbcMethod = e.method;
            parsed = p;
        }
    }

    public static final class Result {
        public final Map<Integer, JdbcSqlSourceResolver.Resolution> receiverResolutions = new TreeMap<>();
        public final Map<Integer, JdbcSqlSourceResolver.Resolution> sourceResolutions = new TreeMap<>();
        public final List<Evidence> evidence = new ArrayList<>();
        public final Map<Integer, Set<String>> unresolved = new TreeMap<>();
        public final Set<String> pairs = new TreeSet<>(), procedures = new TreeSet<>();

        public String getStatus() {
            return unresolved.isEmpty() ? "SUCCESS" : evidence.isEmpty() ? "UNRESOLVED" : "PARTIAL";
        }

        void warn(Call c, String reason) {
            unresolved.computeIfAbsent(c.id, k -> new TreeSet<>()).add(reason);
        }
    }
}
