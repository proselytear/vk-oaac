package io.github.proselyte.oaac.integration;

public record PartnerProfile(
    String dashboardId,
    String partnerState,
    String advisor,
    String recommendation,
    int riskScore,
    long processingMs
) {
}

