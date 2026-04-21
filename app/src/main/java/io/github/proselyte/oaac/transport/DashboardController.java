package io.github.proselyte.oaac.transport;

import io.github.proselyte.oaac.business.DashboardService;
import io.github.proselyte.oaac.business.PartnerMode;
import io.github.proselyte.oaac.observability.MetricsContract;
import io.github.proselyte.oaac.transport.dto.DashboardResponse;
import io.micrometer.observation.annotation.Observed;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Observed(name = MetricsContract.Observations.ENDPOINT_DASHBOARD)
    @GetMapping("/{id}")
    public DashboardResponse dashboard(
        @PathVariable String id,
        @RequestParam(defaultValue = "normal") String partnerMode,
        @RequestParam(required = false) String transactionMode
    ) {
        return dashboardService.composeDashboard(id, PartnerMode.from(partnerMode), transactionMode);
    }
}

