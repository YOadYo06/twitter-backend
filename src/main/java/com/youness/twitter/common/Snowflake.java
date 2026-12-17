package com.youness.twitter.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 64-bit, time-ordered IDs:  [41 bits: milliseconds][10 bits: node][12 bits: sequence]
 * A bigger ID means a newer row, so "ORDER BY id" is "ORDER BY time".
 */
@Component
public class Snowflake {

    static final long EPOCH = 1_704_067_200_000L;      // 2024-01-01T00:00:00Z
    private static final long MAX_SEQUENCE = 4095;     // 12 bits

    private final long nodeId;
    private long lastMillis = -1;
    private long sequence = 0;

    public Snowflake(@Value("${app.snowflake.node-id}") long nodeId) {
        if (nodeId < 0 || nodeId > 1023) {
            throw new IllegalArgumentException("node-id must be between 0 and 1023");
        }
        this.nodeId = nodeId;
    }

    public synchronized long nextId() {
        long now = System.currentTimeMillis();
        if (now < lastMillis) {
            now = lastMillis;                          // clock moved back: never go backwards
        }
        if (now == lastMillis) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {                       // 4096 IDs used in this millisecond
                now = lastMillis + 1;                  // borrow the next one
            }
        } else {
            sequence = 0;
        }
        lastMillis = now;
        return ((now - EPOCH) << 22) | (nodeId << 12) | sequence;
    }
}