package io.github.proselyte.oaac.integration;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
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
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TraceCorrelationLoggingIT {

    private static final Pattern JSON_FIELD_PATTERN = Pattern.compile("\"%s\":\"([^\"]+)\"");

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
        registry.add("management.tracing.export.enabled", () -> false);
    }

    @Test
    void heavyRequestLogsContainTraceIdAndSpanIdForNestedOperations(CapturedOutput output) {
        restTemplate.getForEntity(
            "http://localhost:" + port + "/api/v1/dashboard/dash-001?partnerMode=normal&transactionMode=hold_connection",
            String.class
        );

        String endpointLine = findLogLine(output, "Observed operation started: oaac.endpoint.dashboard");
        String partnerLine = findLogLine(output, "Observed operation started: oaac.partner.call");

        String endpointTraceId = extractJsonField(endpointLine, "traceId");
        String endpointSpanId = extractJsonField(endpointLine, "spanId");
        String partnerTraceId = extractJsonField(partnerLine, "traceId");
        String partnerSpanId = extractJsonField(partnerLine, "spanId");

        assertThat(endpointTraceId).isNotBlank();
        assertThat(partnerTraceId).isEqualTo(endpointTraceId);
        assertThat(endpointSpanId).isNotBlank();
        assertThat(partnerSpanId).isNotBlank().isNotEqualTo(endpointSpanId);
    }

    @Test
    void adminRequestLogsContainTraceIdAndSpanId(CapturedOutput output) {
        restTemplate.getForEntity("http://localhost:" + port + "/api/v1/admin/status", String.class);

        String adminLine = findLogLine(output, "Observed operation started: oaac.endpoint.admin-status");

        assertThat(extractJsonField(adminLine, "traceId")).isNotBlank();
        assertThat(extractJsonField(adminLine, "spanId")).isNotBlank();
    }

    private static String findLogLine(CapturedOutput output, String messageFragment) {
        return output.getOut()
            .lines()
            .filter(line -> line.contains(messageFragment))
            .reduce((first, second) -> second)
            .orElseThrow(() -> new AssertionError("Missing log line containing: " + messageFragment));
    }

    private static String extractJsonField(String jsonLine, String fieldName) {
        Matcher matcher = Pattern.compile(JSON_FIELD_PATTERN.pattern().formatted(fieldName)).matcher(jsonLine);
        assertThat(matcher.find())
            .as("Expected JSON log field '%s' in line: %s", fieldName, jsonLine)
            .isTrue();
        return matcher.group(1);
    }
}
