package com.youness.twitter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

/**
 * Base class of every integration test. Real Postgres, Redis, Kafka, S3 and OpenSearch
 * run in Docker. They start once and are shared by all test classes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTest {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.1.0");
    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
    static final GenericContainer<?> S3 =
            new GenericContainer<>("adobe/s3mock:latest").withExposedPorts(9090)
                    .waitingFor(Wait.forListeningPort());
    static final GenericContainer<?> OPENSEARCH =
            new GenericContainer<>("opensearchproject/opensearch:2.19.1")
                    .withExposedPorts(9200)
                    .withEnv("discovery.type", "single-node")
                    .withEnv("DISABLE_SECURITY_PLUGIN", "true")
                    .withEnv("DISABLE_INSTALL_DEMO_CONFIG", "true")
                    .withEnv("OPENSEARCH_JAVA_OPTS", "-Xms512m -Xmx512m")
                    .waitingFor(Wait.forHttp("/").forPort(9200));

    static {
        POSTGRES.start();
        KAFKA.start();
        REDIS.start();
        S3.start();
        OPENSEARCH.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        r.add("spring.data.redis.host", REDIS::getHost);
        r.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        r.add("spring.data.redis.timeout", () -> "2s");
        r.add("app.media.endpoint", () -> "http://" + S3.getHost() + ":" + S3.getMappedPort(9090));
        r.add("app.search.url", () -> "http://" + OPENSEARCH.getHost() + ":" + OPENSEARCH.getMappedPort(9200));
        // Tiny threshold so a test can create a "celebrity" with 3 followers
        r.add("app.fanout.celebrity-threshold", () -> 2);
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    protected JsonMapper json;

    protected record Res(int status, JsonNode body) {}

    protected record TestUser(long id, String handle, String token) {}

    protected Res call(HttpMethod method, String path, String token, Object body, Map<String, String> headers) {
        RestClient.RequestBodySpec request = RestClient.create("http://localhost:" + port)
                .method(method)
                .uri(path)
                .headers(h -> {
                    if (token != null) h.setBearerAuth(token);
                    headers.forEach(h::set);
                });
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        // exchange() hands us 4xx answers instead of throwing, so tests can assert on them
        return request.exchange((req, res) -> {
            String text = res.bodyTo(String.class);
            return new Res(res.getStatusCode().value(),
                    text == null || text.isBlank() ? null : json.readTree(text));
        });
    }

    protected Res get(String path, TestUser u) {
        return call(HttpMethod.GET, path, u == null ? null : u.token(), null, Map.of());
    }

    protected Res post(String path, TestUser u, Object body) {
        return call(HttpMethod.POST, path, u == null ? null : u.token(), body, Map.of());
    }

    protected Res put(String path, TestUser u) {
        return call(HttpMethod.PUT, path, u.token(), null, Map.of());
    }

    protected Res delete(String path, TestUser u) {
        return call(HttpMethod.DELETE, path, u.token(), null, Map.of());
    }

    protected TestUser newUser() {
        String handle = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Res res = post("/v1/auth/register", null,
                Map.of("handle", handle, "email", handle + "@test.dev", "password", "password123"));
        return new TestUser(res.body().get("userId").asLong(), handle, res.body().get("token").asString());
    }
}