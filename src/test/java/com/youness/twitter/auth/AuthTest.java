package com.youness.twitter.auth;

import com.youness.twitter.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthTest extends IntegrationTest {

    @Test
    void registeredUserCanLogIn() {
        TestUser user = newUser();

        Res res = post("/v1/auth/login", null, Map.of("handle", user.handle(), "password", "password123"));

        assertThat(res.status()).isEqualTo(200);
        assertThat(res.body().get("token").asString()).isNotBlank();
    }

    @Test
    void wrongPasswordIsRejected() {
        TestUser user = newUser();

        Res res = post("/v1/auth/login", null, Map.of("handle", user.handle(), "password", "nope-nope"));

        assertThat(res.status()).isEqualTo(401);
    }

    @Test
    void handleMustBeUnique() {
        TestUser user = newUser();

        Res res = post("/v1/auth/register", null,
                Map.of("handle", user.handle(), "email", "other-" + user.handle() + "@test.dev", "password", "password123"));

        assertThat(res.status()).isEqualTo(409);
    }
}