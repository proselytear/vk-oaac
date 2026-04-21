package io.github.proselyte.oaac.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@Testcontainers
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ActuatorPrometheusIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("oaac")
        .withUsername("oaac")
        .withPassword("oaac");

    static WireMockServer wireMock = new WireMockServer(wireMockConfig().dynamicPort());

    static {
        wireMock.start();
        wireMock.stubFor(get(urlPathMatching("/partner-api/profile/.*"))
            .withQueryParam("mode", equalTo("normal"))
            .willReturn(okJson("""
                {
                  "dashboardId": "dash-001",
                  "partnerState": "healthy",
                  "advisor": "partner-core",
                  "recommendation": "scale-up",
                  "riskScore": 12,
                  "processingMs": 120
                }
                """)));
    }

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate restTemplate;

    @AfterAll
    static void tearDownWireMock() {
        wireMock.stop();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("partner.base-url", () -> wireMock.baseUrl() + "/partner-api");
        registry.add("management.tracing.enabled", () -> false);
        registry.add("management.tracing.export.enabled", () -> false);
    }

    @Test
    void actuatorPrometheusContainsContractSeriesAndTemplatedUris() {
        restTemplate.getForEntity(
            "http://localhost:" + port + "/api/v1/dashboard/dash-001?partnerMode=normal&transactionMode=hold_connection",
            String.class
        );
        restTemplate.getForEntity("http://localhost:" + port + "/api/v1/admin/status", String.class);
        restTemplate.getForEntity("http://localhost:" + port + "/actuator/health/readiness", String.class);

        String scrape = restTemplate.getForObject(
            "http://localhost:" + port + "/actuator/prometheus",
            String.class
        );

        assertThat(scrape)
            .contains("http_server_requests_seconds_count")
            .contains("oaac_endpoint_requests_total")
            .contains("oaac_partner_client_requests_total")
            .contains("oaac_readiness_db_latency_seconds_count")
            .contains("uri=\"/api/v1/dashboard/{id}\"")
            .doesNotContain("uri=\"/api/v1/dashboard/dash-001\"");
    }
}
