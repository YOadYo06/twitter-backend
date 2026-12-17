package com.youness.twitter.post;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

@Repository
public class PostRepository {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final RowMapper<Post> mapper;

    public PostRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
        this.mapper = (rs, n) -> new Post(
                rs.getLong("id"),
                rs.getLong("author_id"),
                rs.getString("body"),
                List.of(json.readValue(rs.getString("media_urls"), String[].class)),
                rs.getObject("reply_to", Long.class),      // getObject keeps NULL as null
                rs.getObject("repost_of", Long.class),
                rs.getLong("like_count"),
                rs.getTimestamp("created_at").toInstant());
    }

    public void insert(Post p) {
        jdbc.sql("""
                INSERT INTO posts (id, author_id, body, media_urls, reply_to, repost_of)
                VALUES (:id, :author, :body, CAST(:media AS jsonb), :replyTo, :repostOf)
                """)
                .param("id", p.id())
                .param("author", p.authorId())
                .param("body", p.body())
                .param("media", json.writeValueAsString(p.mediaUrls()))
                .param("replyTo", p.replyTo())
                .param("repostOf", p.repostOf())
                .update();
    }

    public Optional<Post> findById(long id) {
        return jdbc.sql("SELECT * FROM posts WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .query(mapper)
                .optional();
    }

    /** Loads many posts in ONE query (avoids the N+1 problem), newest first. */
    public List<Post> findByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();                              // "IN ()" is invalid SQL
        }
        return jdbc.sql("SELECT * FROM posts WHERE id IN (:ids) AND deleted_at IS NULL ORDER BY id DESC")
                .param("ids", ids)
                .query(mapper)
                .list();
    }

    public List<Post> findByAuthor(long authorId, long cursor, int limit) {
        return jdbc.sql("""
                SELECT * FROM posts
                WHERE author_id = :author AND id < :cursor AND deleted_at IS NULL
                ORDER BY id DESC
                LIMIT :limit
                """)
                .param("author", authorId)
                .param("cursor", cursor)
                .param("limit", limit)
                .query(mapper)
                .list();
    }

    /** Returns false when the post does not exist or belongs to someone else. */
    public boolean softDelete(long id, long authorId) {
        return jdbc.sql("""
                UPDATE posts SET deleted_at = now()
                WHERE id = :id AND author_id = :author AND deleted_at IS NULL
                """)
                .param("id", id)
                .param("author", authorId)
                .update() == 1;
    }

    /** True if we claimed the key, false if this request was already processed. */
    public boolean claimIdempotencyKey(long userId, String key, long postId) {
        return jdbc.sql("""
                INSERT INTO idempotency_keys (user_id, idem_key, post_id)
                VALUES (:user, :key, :post)
                ON CONFLICT DO NOTHING
                """)
                .param("user", userId)
                .param("key", key)
                .param("post", postId)
                .update() == 1;
    }

    public long postIdFor(long userId, String key) {
        return jdbc.sql("SELECT post_id FROM idempotency_keys WHERE user_id = :user AND idem_key = :key")
                .param("user", userId)
                .param("key", key)
                .query(Long.class)
                .single();
    }

    public void deleteOldIdempotencyKeys() {
        jdbc.sql("DELETE FROM idempotency_keys WHERE created_at < now() - INTERVAL '24 hours'").update();
    }
}