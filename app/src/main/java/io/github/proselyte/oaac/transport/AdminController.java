package io.github.proselyte.oaac.transport;

import io.github.proselyte.oaac.business.AdminStatusService;
import io.github.proselyte.oaac.observability.MetricsContract;
import io.github.proselyte.oaac.transport.dto.AdminStatusResponse;
import io.micrometer.observation.annotation.Observed;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminStatusService adminStatusService;

    public AdminController(AdminStatusService adminStatusService) {
        this.adminStatusService = adminStatusService;
    }

    @Observed(name = MetricsContract.Observations.ENDPOINT_ADMIN_STATUS)
    @GetMapping("/status")
    public AdminStatusResponse status() {
        return adminStatusService.fetchStatus();
    }
}

