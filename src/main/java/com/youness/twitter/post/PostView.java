package com.youness.twitter.post;

import java.time.Instant;
import java.util.List;

/** What the API returns. Kept separate from the database record on purpose. */
public record PostView(String id, String authorId, String body, List<String> mediaUrls,
                       String replyTo, String repostOf, long likeCount, Instant createdAt) {

    public static PostView of(Post p) {
        return new PostView(Long.toString(p.id()), Long.toString(p.authorId()), p.body(), p.mediaUrls(),
                p.replyTo() == null ? null : p.replyTo().toString(),
                p.repostOf() == null ? null : p.repostOf().toString(),
                p.likeCount(), p.createdAt());
    }
}