package com.insightagent.repository;

import com.insightagent.domain.UserAccount;
import com.insightagent.security.Role;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<UserAccount> rowMapper = (rs, rowNum) -> new UserAccount(
            UUID.fromString(rs.getString("id")),
            rs.getString("username"),
            rs.getString("password_hash"),
            Role.valueOf(rs.getString("role")),
            rs.getTimestamp("created_at").toInstant()
    );

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UserAccount save(UserAccount user) {
        jdbcTemplate.update("""
                        INSERT INTO app_user(id, username, password_hash, role, created_at)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                user.id(), user.username(), user.passwordHash(), user.role().name(), user.createdAt());
        return user;
    }

    public Optional<UserAccount> findByUsername(String username) {
        return jdbcTemplate.query("""
                        SELECT * FROM app_user WHERE lower(username) = lower(?)
                        """, rowMapper, username)
                .stream().findFirst();
    }

    public Optional<UserAccount> findById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM app_user WHERE id = ?", rowMapper, id)
                .stream().findFirst();
    }

    public boolean existsById(UUID id) {
        Boolean exists = jdbcTemplate.queryForObject("SELECT EXISTS(SELECT 1 FROM app_user WHERE id = ?)", Boolean.class, id);
        return Boolean.TRUE.equals(exists);
    }

    public long count() {
        Long count = jdbcTemplate.queryForObject("SELECT count(*) FROM app_user", Long.class);
        return count == null ? 0 : count;
    }
}

