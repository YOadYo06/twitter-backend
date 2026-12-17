package com.youness.twitter.post;

import com.youness.twitter.common.CurrentUser;
import com.youness.twitter.common.CursorPage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PostController {

    public record CreatePostRequest(@NotBlank @Size(max = 280) String body,
                                    @Size(max = 4) List<String> mediaUrls) {}

    private final PostService service;
    private final PostRepository posts;

    PostController(PostService service, PostRepository posts) {
        this.service = service;
        this.posts = posts;
    }

    @PostMapping("/v1/posts")
    @ResponseStatus(HttpStatus.CREATED)
    PostView create(@AuthenticationPrincipal Jwt jwt,
                    @RequestHeader(name = "Idempotency-Key", required = false) String key,
                    @Valid @RequestBody CreatePostRequest req) {
        return PostView.of(service.create(CurrentUser.id(jwt), req.body(), req.mediaUrls(), null, key));
    }

    @GetMapping("/v1/posts/{id}")
    PostView one(@PathVariable long id) {
        return PostView.of(service.get(id));
    }

    @DeleteMapping("/v1/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.delete(id, CurrentUser.id(jwt));
    }

    @GetMapping("/v1/users/{userId}/posts")
    CursorPage<PostView> userTimeline(@PathVariable long userId,
                                      @RequestParam(required = false) Long cursor,
                                      @RequestParam(defaultValue = "20") int limit) {
        int size = CursorPage.clamp(limit);
        List<Post> page = posts.findByAuthor(userId, CursorPage.cursorOrMax(cursor), size);
        return CursorPage.of(page.stream().map(PostView::of).toList(),
                page.stream().map(Post::id).toList(), size);
    }
}