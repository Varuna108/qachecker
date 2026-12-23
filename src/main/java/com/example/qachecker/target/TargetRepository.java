package com.example.qachecker.target;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC-хранилище целей в PostgreSQL.
 */
@Repository
public class TargetRepository {

    private static final String COLUMNS = """
            id, source_type, url, title, artifact_path, sha256, scan_status, last_scanned_at, created_at
            """;

    private static final RowMapper<Target> MAPPER = TargetRepository::mapRow;

    private final JdbcTemplate jdbc;

    public TargetRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Target insert(SourceType sourceType, String url, String title, String artifactPath, String sha256) {
        return jdbc.queryForObject(
                "insert into targets (source_type, url, title, artifact_path, sha256) "
                        + "values (?, ?, ?, ?, ?) returning " + COLUMNS.strip(),
                MAPPER,
                sourceType.name(), url, title, artifactPath, sha256);
    }

    public Optional<Target> findById(long id) {
        return findBy("id = ?", id);
    }

    public Optional<Target> findBySha256(String sha256) {
        return findBy("sha256 = ?", sha256);
    }

    public List<Target> findAll() {
        return jdbc.query("select " + COLUMNS.strip() + " from targets order by created_at desc", MAPPER);
    }

    public void markScanned(long id, String title) {
        jdbc.update("""
                update targets
                set scan_status = 'SCANNED', last_scanned_at = now(), title = coalesce(?, title)
                where id = ?
                """, title, id);
    }

    public void markFailed(long id) {
        jdbc.update("update targets set scan_status = 'FAILED', last_scanned_at = now() where id = ?", id);
    }

    private Optional<Target> findBy(String predicate, Object argument) {
        List<Target> rows = jdbc.query(
                "select " + COLUMNS.strip() + " from targets where " + predicate, MAPPER, argument);
        return rows.stream().findFirst();
    }

    private static Target mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Target(
                rs.getLong("id"),
                SourceType.valueOf(rs.getString("source_type")),
                rs.getString("url"),
                rs.getString("title"),
                rs.getString("artifact_path"),
                rs.getString("sha256"),
                ScanStatus.valueOf(rs.getString("scan_status")),
                instant(rs, "last_scanned_at"),
                instant(rs, "created_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}