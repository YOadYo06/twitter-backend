package com.youness.twitter.post;

import com.youness.twitter.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PostTest extends IntegrationTest {

    @Test
    void createsAndDeletesAPost() {
        TestUser alice = newUser();

        Res created = post("/v1/posts", alice, Map.of("body", "hello"));
        String id = created.body().get("id").asString();

        assertThat(created.status()).isEqualTo(201);
        assertThat(delete("/v1/posts/" + id, alice).status()).isEqualTo(204);
        assertThat(get("/v1/posts/" + id, alice).status()).isEqualTo(404);
    }

    @Test
    void rejectsMoreThan280Characters() {
        Res res = post("/v1/posts", newUser(), Map.of("body", "x".repeat(281)));

        assertThat(res.status()).isEqualTo(400);
    }

    @Test
    void cannotDeleteSomeoneElsesPost() {
        TestUser alice = newUser();
        String id = post("/v1/posts", alice, Map.of("body", "mine")).body().get("id").asString();

        assertThat(delete("/v1/posts/" + id, newUser()).status()).isEqualTo(404);
    }

    @Test
    void sameIdempotencyKeyCreatesOnlyOnePost() {
        TestUser alice = newUser();
        Map<String, String> headers = Map.of("Idempotency-Key", "abc-123");

        Res first = call(HttpMethod.POST, "/v1/posts", alice.token(), Map.of("body", "once"), headers);
        Res retry = call(HttpMethod.POST, "/v1/posts", alice.token(), Map.of("body", "once"), headers);

        assertThat(retry.body().get("id").asString()).isEqualTo(first.body().get("id").asString());
        assertThat(get("/v1/users/" + alice.id() + "/posts", alice).body().get("items").size()).isEqualTo(1);
    }

    @Test
    void userTimelineUsesCursorPagination() {
        TestUser alice = newUser();
        for (int i = 1; i <= 3; i++) {
            post("/v1/posts", alice, Map.of("body", "post " + i));
        }

        Res page1 = get("/v1/users/" + alice.id() + "/posts?limit=2", alice);
        String cursor = page1.body().get("nextCursor").asString();
        Res page2 = get("/v1/users/" + alice.id() + "/posts?limit=2&cursor=" + cursor, alice);

        assertThat(page1.body().get("items").get(0).get("body").asString()).isEqualTo("post 3");
        assertThat(page2.body().get("items").size()).isEqualTo(1);
        assertThat(page2.body().get("items").get(0).get("body").asString()).isEqualTo("post 1");
    }
}