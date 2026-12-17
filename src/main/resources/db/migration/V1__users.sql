CREATE TABLE users (
                       id             BIGINT PRIMARY KEY,             -- Snowflake ID made by the app
                       handle         VARCHAR(20)  NOT NULL UNIQUE,
                       email          VARCHAR(255) NOT NULL UNIQUE,
                       password_hash  VARCHAR(100) NOT NULL,
                       follower_count BIGINT       NOT NULL DEFAULT 0,
                       created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);