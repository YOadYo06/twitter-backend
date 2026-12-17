package com.youness.twitter.post;

import java.time.Instant;
import java.util.List;

public record Post(long id, long authorId, String body, List<String> mediaUrls,
                   Long replyTo, Long repostOf, long likeCount, Instant createdAt) {
}