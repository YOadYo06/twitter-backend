package com.youness.twitter.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SnowflakeTest {   // a pure unit test: no Spring, no Docker, runs in milliseconds

    @Test
    void idsAreUniqueAndAlwaysIncreasing() {
        Snowflake snowflake = new Snowflake(1);
        long previous = 0;
        for (int i = 0; i < 100_000; i++) {
            long id = snowflake.nextId();
            assertThat(id).isGreaterThan(previous);
            previous = id;
        }
    }
}