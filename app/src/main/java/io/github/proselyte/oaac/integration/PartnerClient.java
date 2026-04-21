package io.github.proselyte.oaac.integration;

import io.github.proselyte.oaac.business.PartnerMode;
import io.github.proselyte.oaac.observability.ObservedOperationSupport;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PartnerClient {

    private final RestClient restClient;
    private final ObservedOperationSupport observedOperationSupport;

    public PartnerClient(RestClient partnerRestClient, ObservedOperationSupport observedOperationSupport) {
        this.restClient = partnerRestClient;
        this.observedOperationSupport = observedOperationSupport;
    }

    public PartnerProfile fetchProfile(String dashboardId, PartnerMode partnerMode) {
        return observedOperationSupport.recordPartnerCall(partnerMode, () ->
            restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/profile/{id}")
                    .queryParam("mode", partnerMode.value())
                    .build(dashboardId))
                .retrieve()
                .body(PartnerProfile.class)
        );
    }
}

