package com.youness.twitter;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SmokeTest extends IntegrationTest {

    @Test
    void applicationStartsAndIsAlive() {
        Res res = get("/actuator/health/liveness", null);

        assertThat(res.status()).isEqualTo(200);
        assertThat(res.body().get("status").asString()).isEqualTo("UP");
    }

    @Test
    void apiRequiresAToken() {
        assertThat(get("/v1/timeline/home", null).status()).isEqualTo(401);
    }
}