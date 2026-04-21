package io.github.proselyte.oaac.config;

import java.net.http.HttpClient;

import io.github.proselyte.oaac.observability.CachedDatabaseReadinessHealthIndicator;
import io.github.proselyte.oaac.observability.CardinalityGuardMeterFilter;
import io.github.proselyte.oaac.data.DashboardRepository;
import io.github.proselyte.oaac.observability.ObservedOperationSupport;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DemoProperties.class)
public class AppConfiguration {

    @Bean
    RestClient partnerRestClient(
        RestClient.Builder builder,
        DemoProperties demoProperties,
        @Value("${partner.base-url}") String partnerBaseUrl
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(demoProperties.getPartnerConnectTimeout())
            .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(demoProperties.getPartnerReadTimeout());

        return builder
            .baseUrl(partnerBaseUrl)
            .requestFactory(requestFactory)
            .build();
    }

    @Bean
    MeterFilter cardinalityGuardMeterFilter() {
        return new CardinalityGuardMeterFilter();
    }

    @Bean("databaseReadiness")
    HealthIndicator databaseReadinessHealthIndicator(
        DashboardRepository dashboardRepository,
        ObservedOperationSupport observedOperationSupport,
        DemoProperties demoProperties
    ) {
        return new CachedDatabaseReadinessHealthIndicator(
            dashboardRepository,
            observedOperationSupport,
            demoProperties.getReadinessCacheTtl()
        );
    }
}

