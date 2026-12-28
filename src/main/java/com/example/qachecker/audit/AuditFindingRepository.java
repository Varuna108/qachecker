package com.example.qachecker.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * JDBC-хранилище находок аудита, привязанных к снапшоту. evidence сериализуется
 * в jsonb, категория хранится нижним регистром имени enum; при чтении evidence
 * отдаётся pretty-print для просмотра в UI.
 */
@Repository
public class AuditFindingRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public AuditFindingRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void insertAll(long snapshotId, List<AuditFinding> findings) {
        for (AuditFinding finding : findings) {
            insert(snapshotId, finding);
        }
    }

    private void insert(long snapshotId, AuditFinding finding) {
        jdbc.update("""
                insert into audit_findings
                    (snapshot_id, rule_key, severity, category, title, message, evidence, truncated_count)
                values (?, ?, ?, ?, ?, ?, ?::jsonb, ?)
                """, snapshotId, finding.rule(), finding.severity().name(),
                categoryKey(finding.category()), finding.title(), finding.message(),
                evidenceJson(finding.evidence()), finding.truncatedCount());
    }

    public List<AuditFindingRow> findBySnapshot(long snapshotId) {
        return jdbc.query("""
                select id, snapshot_id, rule_key, severity, category, title, message, evidence, truncated_count
                from audit_findings where snapshot_id = ? order by id
                """, (rs, rowNum) -> new AuditFindingRow(
                        rs.getLong("id"),
                        rs.getLong("snapshot_id"),
                        rs.getString("rule_key"),
                        AuditSeverity.valueOf(rs.getString("severity")),
                        AuditCategory.valueOf(rs.getString("category").toUpperCase(Locale.ROOT)),
                        rs.getString("title"),
                        rs.getString("message"),
                        prettyEvidence(rs.getString("evidence")),
                        rs.getInt("truncated_count")), snapshotId);
    }

    private static String categoryKey(AuditCategory category) {
        return category.name().toLowerCase(Locale.ROOT);
    }

    private String prettyEvidence(String evidenceJson) {
        if (evidenceJson == null || evidenceJson.isBlank()) {
            return evidenceJson;
        }
        try {
            return objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(objectMapper.readTree(evidenceJson));
        } catch (JsonProcessingException e) {
            return evidenceJson;
        }
    }

    private String evidenceJson(List<String> evidence) {
        try {
            return objectMapper.writeValueAsString(evidence == null ? List.of() : evidence);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("не удалось сериализовать evidence находки", e);
        }
    }
}