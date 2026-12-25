package com.example.qachecker.scan;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC-хранилище снапшотов: ARIA-дерево в JSONB + путь скриншота.
 */
@Repository
public class SnapshotRepository {

    private static final RowMapper<Snapshot> MAPPER = SnapshotRepository::mapRow;

    private final JdbcTemplate jdbc;

    public SnapshotRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(long targetId, String ariaTreeJson, String viewport, String screenshotPath) {
        return jdbc.queryForObject("""
                insert into snapshots (target_id, aria_tree, viewport, screenshot_path)
                values (?, ?::jsonb, ?, ?)
                returning id
                """, Long.class, targetId, ariaTreeJson, viewport, screenshotPath);
    }

    public Optional<Snapshot> findLatest(long targetId) {
        return jdbc.query("""
                select id, target_id, aria_tree, viewport, screenshot_path, captured_at
                from snapshots where target_id = ?
                order by captured_at desc, id desc
                limit 1
                """, MAPPER, targetId).stream().findFirst();
    }

    private static Snapshot mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Snapshot(
                rs.getLong("id"),
                rs.getLong("target_id"),
                rs.getString("aria_tree"),
                rs.getString("viewport"),
                rs.getString("screenshot_path"),
                instant(rs, "captured_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}