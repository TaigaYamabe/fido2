package org.example.domain.repository;

import org.example.domain.model.WebAuthnCredential;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JdbcTemplate-based implementation of {@link WebAuthnCredentialRepository}.
 */
@Repository
public class WebAuthnCredentialRepositoryImpl implements WebAuthnCredentialRepository {

    private static final RowMapper<WebAuthnCredential> ROW_MAPPER = (rs, rowNum) -> {
        WebAuthnCredential c = new WebAuthnCredential();
        c.setId(rs.getLong("id"));
        c.setUserId(rs.getLong("user_id"));
        c.setCredentialId(rs.getString("credential_id"));
        c.setPublicKey(rs.getString("public_key"));
        c.setSignCount(rs.getLong("sign_count"));
        c.setTransports(rs.getString("transports"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) c.setCreatedAt(createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) c.setUpdatedAt(updatedAt.toLocalDateTime());
        return c;
    };

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public WebAuthnCredentialRepositoryImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void insert(WebAuthnCredential credential) {
        String sql = """
                INSERT INTO webauthn_credentials
                    (user_id, credential_id, public_key, sign_count, transports, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(sql,
                credential.getUserId(),
                credential.getCredentialId(),
                credential.getPublicKey(),
                credential.getSignCount(),
                credential.getTransports(),
                Timestamp.valueOf(now),
                Timestamp.valueOf(now));
    }

    @Override
    public List<WebAuthnCredential> findByUserId(Long userId) {
        String sql = """
                SELECT id, user_id, credential_id, public_key, sign_count, transports, created_at, updated_at
                FROM webauthn_credentials
                WHERE user_id = ?
                ORDER BY created_at
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId);
    }

    @Override
    public Optional<WebAuthnCredential> findByCredentialId(String credentialId) {
        String sql = """
                SELECT id, user_id, credential_id, public_key, sign_count, transports, created_at, updated_at
                FROM webauthn_credentials
                WHERE credential_id = ?
                """;
        List<WebAuthnCredential> list = jdbcTemplate.query(sql, ROW_MAPPER, credentialId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public void updateSignCount(String credentialId, long newSignCount) {
        String sql = """
                UPDATE webauthn_credentials
                SET sign_count = ?, updated_at = ?
                WHERE credential_id = ?
                """;
        jdbcTemplate.update(sql, newSignCount, Timestamp.valueOf(LocalDateTime.now()), credentialId);
    }

    @Override
    public boolean existsByCredentialId(String credentialId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM webauthn_credentials WHERE credential_id = ?",
                Integer.class, credentialId);
        return count != null && count > 0;
    }
}
