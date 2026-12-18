package com.youness.twitter.media;

import com.youness.twitter.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MediaTest extends IntegrationTest {

    @Value("${local.server.port}")
    int serverPort;

    @Test
    void uploadedImageCanBeAttachedToAPost() {
        TestUser alice = newUser();
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.IMAGE_PNG);
        ByteArrayResource file = new ByteArrayResource(new byte[]{1, 2, 3}) {
            @Override
            public String getFilename() {
                return "cat.png";
            }
        };
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", new HttpEntity<>(file, partHeaders));

        String body = RestClient.create("http://localhost:" + serverPort)
                .post().uri("/v1/media")
                .headers(h -> h.setBearerAuth(alice.token()))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .body(String.class);
        String url = json.readTree(body).get("url").asString();

        Res res = post("/v1/posts", alice, Map.of("body", "my cat", "mediaUrls", List.of(url)));

        assertThat(res.status()).isEqualTo(201);
        assertThat(res.body().get("mediaUrls").get(0).asString()).isEqualTo(url);
    }

    @Test
    void rejectsForeignMediaUrls() {
        Res res = post("/v1/posts", newUser(),
                Map.of("body", "x", "mediaUrls", List.of("https://evil.example/x.png")));

        assertThat(res.status()).isEqualTo(400);
    }
}