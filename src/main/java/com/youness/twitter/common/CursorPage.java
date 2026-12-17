package com.youness.twitter.common;

import java.util.List;

public record CursorPage<T>(List<T> items, String nextCursor) {
    public static final int MAX_LIMIT = 50;

    public static long cursorOrMax(Long cursor) {
        return cursor == null ? Long.MAX_VALUE : cursor;
    }

    public static int clamp(int limit) {
        return Math.max(1, Math.min(limit, MAX_LIMIT));
    }

    public static <T> CursorPage<T> of(List<T> items, List<Long> ids, int limit){
        String next = ids.size()<limit ? null : Long.toString(ids.getLast());
        return new CursorPage<>(items, next);
    }
}