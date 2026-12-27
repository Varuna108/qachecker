package com.example.qachecker.scan;

import com.example.qachecker.browser.PageScanResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC-хранилище снапшотов: ARIA-дерево в JSONB, скриншоты desktop/mobile,
 * метрики и сырые записи консоли/сети (тоже JSONB).
 */
@Repository
public class SnapshotRepository {

    private static final RowMapper<Snapshot> MAPPER = SnapshotRepository::mapRow;

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public SnapshotRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public long insert(long targetId, PageScanResult result, String desktopViewport, String mobileViewport,
            String desktopScreenshot, String mobileScreenshot) {
        return jdbc.queryForObject("""
                insert into snapshots (target_id, aria_tree, viewport, mobile_viewport, screenshot_path,
                                       mobile_screenshot_path, final_url, duration_ms, page_title,
                                       console_entries, network_entries)
                values (?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb)
                returning id
                """, Long.class, targetId, result.ariaTreeJson(), desktopViewport, mobileViewport,
                desktopScreenshot, mobileScreenshot, result.finalUrl(), result.durationMs(), result.title(),
                toJson(result.consoleEntries()), toJson(result.networkEntries()));
    }

    public Optional<Snapshot> findLatest(long targetId) {
        return jdbc.query("""
                select id, target_id, aria_tree, viewport, mobile_viewport, screenshot_path,
                       mobile_screenshot_path, final_url, duration_ms, page_title,
                       console_entries, network_entries, captured_at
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
                rs.getString("mobile_viewport"),
                rs.getString("screenshot_path"),
                rs.getString("mobile_screenshot_path"),
                rs.getString("final_url"),
                nullableInt(rs, "duration_ms"),
                rs.getString("page_title"),
                rs.getString("console_entries"),
                rs.getString("network_entries"),
                instant(rs, "captured_at"));
    }

    private static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("не удалось сериализовать записи снапшота", e);
        }
    }
}