package com.youness.twitter.post;

import com.youness.twitter.common.Snowflake;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class PostService {

    private final PostRepository posts;
    private final Snowflake ids;
    private final String mediaPrefix;

    PostService(PostRepository posts, Snowflake ids,
                @Value("${app.media.endpoint}") String endpoint,
                @Value("${app.media.bucket}") String bucket) {
        this.posts = posts;
        this.ids = ids;
        this.mediaPrefix = endpoint + "/" + bucket + "/";
    }

    @Transactional   // the key and the post are saved together, or not at all
    public Post create(long authorId, String body, List<String> mediaUrls, Long replyTo, String idempotencyKey) {
        List<String> media = mediaUrls == null ? List.of() : mediaUrls;
        if (media.stream().anyMatch(url -> url == null || !url.startsWith(mediaPrefix))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "media must be uploaded through /v1/media");
        }
        if (idempotencyKey != null && idempotencyKey.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is too long");
        }
        long id = ids.nextId();
        if (idempotencyKey != null && !posts.claimIdempotencyKey(authorId, idempotencyKey, id)) {
            // A retry of a request we already handled: return the first result
            return get(posts.postIdFor(authorId, idempotencyKey));
        }
        publish(new Post(id, authorId, body, media, replyTo, null, 0, Instant.now()));
        return get(id);
    }

    /** The single place where new posts are written. */
    public void publish(Post post) {
        posts.insert(post);
    }

    public Post get(long id) {
        return posts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "post not found"));
    }

    @Transactional
    public void delete(long id, long authorId) {
        if (!posts.softDelete(id, authorId)) {
            // 404 rather than 403: do not reveal whose post it is
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "post not found");
        }
    }

    @Scheduled(fixedDelay = 3_600_000)   // once an hour
    void cleanIdempotencyKeys() {
        posts.deleteOldIdempotencyKeys();
    }
}