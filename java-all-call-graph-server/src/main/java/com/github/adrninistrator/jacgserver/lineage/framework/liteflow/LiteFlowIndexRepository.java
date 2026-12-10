package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.*;
import java.util.*;
import javax.sql.DataSource;

/**
 * Independent snapshot table. Caller must supply the intended analysis database.
 */
public final class LiteFlowIndexRepository {
    private static final int MAX = 64 * 1024 * 1024, MAX_ROWS = 1000000;
    private final DataSource source;

    public LiteFlowIndexRepository(DataSource source) {
        this.source = Objects.requireNonNull(source);
    }

    static String key(String project, String batch, String fingerprint) {
        return digest("LF03-v1", project, batch, fingerprint);
    }

    private static String digest(String... parts) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            for (String p : parts) {
                if (p == null || p.trim().isEmpty()) throw new IllegalArgumentException("Missing snapshot identity");
                byte[] b = p.getBytes(StandardCharsets.UTF_8);
                d.update(new byte[]{(byte) (b.length >>> 24), (byte) (b.length >>> 16), (byte) (b.length >>> 8), (byte) b.length});
                d.update(b);
            }
            StringBuilder s = new StringBuilder();
            for (byte b : d.digest()) s.append(String.format(Locale.ROOT, "%02x", b & 255));
            return s.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] encode(LiteFlowIndex index) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(b);
        if (index.rows.size() > MAX_ROWS) throw new IOException("INDEX_ROW_LIMIT");
        d.writeInt(1);
        d.writeInt(index.rows.size());
        for (LiteFlowIndex.Row r : index.rows) {
            write(d, r.kind.name());
            write(d, r.from);
            write(d, r.to);
            write(d, r.evidence);
            if (b.size() > MAX) throw new IOException("INDEX_SIZE_LIMIT");
        }
        return b.toByteArray();
    }

    private static void write(DataOutputStream d, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        if (b.length > MAX) throw new IOException("INDEX_SIZE_LIMIT");
        d.writeInt(b.length);
        d.write(b);
    }

    static LiteFlowIndex decode(InputStream in) throws IOException {
        DataInputStream d = new DataInputStream(in);
        if (d.readInt() != 1) throw new IOException("INDEX_VERSION");
        int n = d.readInt();
        if (n < 0 || n > MAX_ROWS) throw new IOException("INDEX_ROW_LIMIT");
        int[] budget = {MAX - 8};
        List<LiteFlowIndex.Row> rows = new ArrayList<>();
        try {
            for (int i = 0; i < n; i++)
                rows.add(new LiteFlowIndex.Row(LiteFlowIndex.Kind.valueOf(read(d, budget)), read(d, budget), read(d, budget), read(d, budget)));
        } catch (IllegalArgumentException e) {
            throw new IOException("INDEX_FORMAT", e);
        }
        if (d.read() != -1) throw new IOException("INDEX_TRAILING_DATA");
        return new LiteFlowIndex(rows);
    }

    private static String read(DataInputStream d, int[] budget) throws IOException {
        int n = d.readInt();
        if (n < 0 || n > budget[0] - 4) throw new IOException("INDEX_SIZE_LIMIT");
        budget[0] -= n + 4;
        byte[] b = new byte[n];
        d.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    public void initialize() throws SQLException {
        try (Connection c = source.getConnection(); Statement s = c.createStatement()) {
            String db = c.getMetaData().getDatabaseProductName();
            String blob;
            if ("MySQL".equalsIgnoreCase(db) || "MariaDB".equalsIgnoreCase(db)) blob = "LONGBLOB";
            else if ("H2".equalsIgnoreCase(db)) blob = "BLOB";
            else throw new SQLException("Unsupported snapshot database: " + db);
            s.executeUpdate("CREATE TABLE IF NOT EXISTS lineage_liteflow_snapshot (snapshot_key VARCHAR(64) PRIMARY KEY, project_key VARCHAR(64) NOT NULL, payload " + blob + " NOT NULL)");
        }
    }

    public Optional<LiteFlowIndex> load(String project, String batch, String fingerprint) throws SQLException, IOException {
        try (Connection c = source.getConnection(); PreparedStatement s = c.prepareStatement("SELECT payload FROM lineage_liteflow_snapshot WHERE snapshot_key=? AND project_key=?")) {
            s.setString(1, key(project, batch, fingerprint));
            s.setString(2, digest(project));
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                try (InputStream in = r.getBinaryStream(1)) {
                    return Optional.of(decode(in));
                }
            }
        }
    }

    /**
     * Insert-only publication: concurrent writers cannot overwrite a published snapshot.
     */
    public void save(String project, String batch, String fingerprint, LiteFlowIndex index) throws SQLException, IOException {
        byte[] data = encode(index);
        try (Connection c = source.getConnection(); PreparedStatement s = c.prepareStatement("INSERT INTO lineage_liteflow_snapshot(snapshot_key,project_key,payload) VALUES(?,?,?)")) {
            s.setString(1, key(project, batch, fingerprint));
            s.setString(2, digest(project));
            s.setBytes(3, data);
            s.executeUpdate();
            if (!c.getAutoCommit()) c.commit();
        }
    }

    public void deleteProject(String project) throws SQLException {
        try (Connection c = source.getConnection(); PreparedStatement s = c.prepareStatement("DELETE FROM lineage_liteflow_snapshot WHERE project_key=?")) {
            s.setString(1, digest(project));
            s.executeUpdate();
            if (!c.getAutoCommit()) c.commit();
        }
    }

    /**
     * Retain only the successfully published identity for this project.
     */
    public void retain(String project, String batch, String fingerprint) throws SQLException {
        try (Connection c = source.getConnection(); PreparedStatement s = c.prepareStatement("DELETE FROM lineage_liteflow_snapshot WHERE project_key=? AND snapshot_key<>?")) {
            s.setString(1, digest(project));
            s.setString(2, key(project, batch, fingerprint));
            s.executeUpdate();
            if (!c.getAutoCommit()) c.commit();
        }
    }
}
