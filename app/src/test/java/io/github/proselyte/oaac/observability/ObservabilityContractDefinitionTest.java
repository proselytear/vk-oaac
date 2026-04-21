package io.github.proselyte.oaac.observability;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import static org.assertj.core.api.Assertions.assertThat;

class ObservabilityContractDefinitionTest {

    @Test
    @SuppressWarnings("unchecked")
    void contractListsAllCustomMetersFromCode() {
        InputStream inputStream = getClass().getResourceAsStream("/observability-contract.yml");
        assertThat(inputStream).isNotNull();

        Map<String, Object> document = new Yaml().load(inputStream);
        Map<String, Object> metrics = (Map<String, Object>) document.get("metrics");
        List<Map<String, Object>> required = (List<Map<String, Object>>) metrics.get("required");

        List<String> meterNames = required.stream()
            .map(entry -> (String) entry.get("name"))
            .toList();

        assertThat(meterNames).contains(
            MetricsContract.Meters.ENDPOINT_REQUESTS,
            MetricsContract.Meters.ENDPOINT_LATENCY,
            MetricsContract.Meters.DASHBOARD_COMPOSITION,
            MetricsContract.Meters.PARTNER_CLIENT_REQUESTS,
            MetricsContract.Meters.PARTNER_CLIENT_LATENCY,
            MetricsContract.Meters.TX_CONNECTION_HOLD,
            MetricsContract.Meters.READINESS_DB_LATENCY
        );
    }
}

