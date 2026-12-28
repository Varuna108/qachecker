package com.example.qachecker.checklist;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC-хранилище пунктов чек-листа.
 */
@Repository
public class ChecklistRepository {

    private static final String COLUMNS = """
            id, target_id, origin, category, title, expected_result, check_key, enabled, sort_order, created_at
            """;

    private static final RowMapper<ChecklistItem> MAPPER = ChecklistRepository::mapRow;

    private final JdbcTemplate jdbc;

    public ChecklistRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ChecklistItem> findByTarget(long targetId) {
        return jdbc.query("select " + COLUMNS.strip()
                + " from checklist_items where target_id = ? order by sort_order, id", MAPPER, targetId);
    }

    public Optional<ChecklistItem> findById(long id) {
        return jdbc.query("select " + COLUMNS.strip() + " from checklist_items where id = ?", MAPPER, id)
                .stream().findFirst();
    }

    /**
     * Свободный sort_order для новой записи: максимум + 1 (или 0, если пунктов нет).
     */
    public int nextSortOrder(long targetId) {
        Integer next = jdbc.queryForObject(
                "select coalesce(max(sort_order), -1) + 1 from checklist_items where target_id = ?",
                Integer.class, targetId);
        return next == null ? 0 : next;
    }

    public ChecklistItem insert(long targetId, ChecklistOrigin origin, String category, String title,
            String expectedResult, String checkKey, int sortOrder) {
        return jdbc.queryForObject(
                "insert into checklist_items (target_id, origin, category, title, expected_result, check_key, sort_order) "
                        + "values (?, ?, ?, ?, ?, ?, ?) returning " + COLUMNS.strip(),
                MAPPER,
                targetId, origin.name(), category, title, expectedResult, checkKey, sortOrder);
    }

    public ChecklistItem setEnabled(long id, boolean enabled) {
        return jdbc.queryForObject(
                "update checklist_items set enabled = ? where id = ? returning " + COLUMNS.strip(),
                MAPPER, enabled, id);
    }

    public ChecklistItem updateContent(long id, String category, String title, String expectedResult) {
        return jdbc.queryForObject(
                "update checklist_items set category = ?, title = ?, expected_result = ? where id = ? "
                        + "returning " + COLUMNS.strip(),
                MAPPER, category, title, expectedResult, id);
    }

    public void delete(long id) {
        jdbc.update("delete from checklist_items where id = ?", id);
    }

    private static ChecklistItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ChecklistItem(
                rs.getLong("id"),
                rs.getLong("target_id"),
                ChecklistOrigin.valueOf(rs.getString("origin")),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("expected_result"),
                rs.getString("check_key"),
                rs.getBoolean("enabled"),
                rs.getInt("sort_order"),
                instant(rs, "created_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}