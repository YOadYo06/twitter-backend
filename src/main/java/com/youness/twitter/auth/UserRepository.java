package com.youness.twitter.auth;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepository {

    public record Credentials(long id, String passwordHash) {}

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(long id, String handle, String email, String passwordHash) {
        jdbc.sql("""
                INSERT INTO users (id, handle, email, password_hash)
                VALUES (:id, :handle, :email, :hash)
                """)
                .param("id", id)
                .param("handle", handle)
                .param("email", email)
                .param("hash", passwordHash)     // named parameters: no SQL injection
                .update();
    }

    public Optional<Credentials> findByHandle(String handle) {
        return jdbc.sql("SELECT id, password_hash FROM users WHERE handle = :handle")
                .param("handle", handle)
                .query((rs, n) -> new Credentials(rs.getLong("id"), rs.getString("password_hash")))
                .optional();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM users WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }
}