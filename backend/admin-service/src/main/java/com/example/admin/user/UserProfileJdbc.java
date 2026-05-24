package com.example.admin.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class UserProfileJdbc {

    private final JdbcTemplate jdbc;
    private final String profilesTable;

    public UserProfileJdbc(JdbcTemplate jdbc, @Value("${app.user-profile.schema}") String schema) {
        this.jdbc = jdbc;
        this.profilesTable = "`" + schema + "`.`user_profiles`";
    }

    public long countAll() {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM " + profilesTable, Long.class);
        return c == null ? 0 : c;
    }

    public List<ProfileRow> listAll(int limit) {
        return jdbc.query(
                "SELECT id, external_id, display_name, email, role, created_at, updated_at FROM "
                        + profilesTable + " ORDER BY id DESC LIMIT ?",
                ROW_MAPPER,
                limit);
    }

    public Optional<ProfileRow> findById(long id) {
        List<ProfileRow> rows = jdbc.query(
                "SELECT id, external_id, display_name, email, role, created_at, updated_at FROM "
                        + profilesTable + " WHERE id = ?",
                ROW_MAPPER,
                id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public int updateFields(long id, String displayName, String email, String role) {
        return jdbc.update(
                "UPDATE " + profilesTable + " SET display_name = ?, email = ?, role = ?, updated_at = ? WHERE id = ?",
                displayName, email, role, Instant.now(), id);
    }

    public int deleteById(long id) {
        return jdbc.update("DELETE FROM " + profilesTable + " WHERE id = ?", id);
    }

    public int reassignRoleKey(String oldRoleKey, String newRoleKey) {
        return jdbc.update(
                "UPDATE " + profilesTable + " SET role = ?, updated_at = ? WHERE LOWER(role) = LOWER(?)",
                newRoleKey,
                Instant.now(),
                oldRoleKey);
    }

    public record ProfileRow(
            long id,
            String externalId,
            String displayName,
            String email,
            String role,
            Instant createdAt,
            Instant updatedAt
    ) {}

    private static final RowMapper<ProfileRow> ROW_MAPPER = new RowMapper<>() {
        @Override
        public ProfileRow mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new ProfileRow(
                    rs.getLong("id"),
                    rs.getString("external_id"),
                    rs.getString("display_name"),
                    rs.getString("email"),
                    rs.getString("role"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getTimestamp("updated_at").toInstant()
            );
        }
    };
}
