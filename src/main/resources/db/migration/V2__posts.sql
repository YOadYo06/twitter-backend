CREATE TABLE posts (
                       id         BIGINT PRIMARY KEY,                       -- Snowflake: sorting by id = sorting by time
                       author_id  BIGINT       NOT NULL REFERENCES users (id),
                       body       VARCHAR(280) NOT NULL,
                       media_urls JSONB        NOT NULL DEFAULT '[]',
                       reply_to   BIGINT       REFERENCES posts (id),       -- used by replies
                       repost_of  BIGINT       REFERENCES posts (id),       -- used by reposts
                       like_count BIGINT       NOT NULL DEFAULT 0,          -- used by likes
                       created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       deleted_at TIMESTAMPTZ                               -- soft delete
);

CREATE INDEX posts_author_idx ON posts (author_id, id DESC) WHERE deleted_at IS NULL;
CREATE INDEX posts_reply_idx  ON posts (reply_to, id DESC)  WHERE reply_to IS NOT NULL;

CREATE TABLE idempotency_keys (
                                  user_id    BIGINT       NOT NULL,
                                  idem_key   VARCHAR(100) NOT NULL,
                                  post_id    BIGINT       NOT NULL,
                                  created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                  PRIMARY KEY (user_id, idem_key)
);