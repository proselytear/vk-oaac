package io.github.proselyte.oaac.config;

import java.time.Duration;

import io.github.proselyte.oaac.business.TransactionStrategy;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "demo")
public class DemoProperties {

    private TransactionStrategy defaultTransactionStrategy = TransactionStrategy.RELEASE_BEFORE_HTTP;
    private Duration partnerConnectTimeout = Duration.ofMillis(500);
    private Duration partnerReadTimeout = Duration.ofMillis(2500);
    private Duration readinessCacheTtl = Duration.ofSeconds(5);

    public TransactionStrategy getDefaultTransactionStrategy() {
        return defaultTransactionStrategy;
    }

    public void setDefaultTransactionStrategy(TransactionStrategy defaultTransactionStrategy) {
        this.defaultTransactionStrategy = defaultTransactionStrategy;
    }

    public Duration getPartnerConnectTimeout() {
        return partnerConnectTimeout;
    }

    public void setPartnerConnectTimeout(Duration partnerConnectTimeout) {
        this.partnerConnectTimeout = partnerConnectTimeout;
    }

    public Duration getPartnerReadTimeout() {
        return partnerReadTimeout;
    }

    public void setPartnerReadTimeout(Duration partnerReadTimeout) {
        this.partnerReadTimeout = partnerReadTimeout;
    }

    public Duration getReadinessCacheTtl() {
        return readinessCacheTtl;
    }

    public void setReadinessCacheTtl(Duration readinessCacheTtl) {
        this.readinessCacheTtl = readinessCacheTtl;
    }
}

