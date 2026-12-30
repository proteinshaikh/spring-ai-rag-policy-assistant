package com.zeeshan.policy;

import org.springframework.web.bind.annotation.*;

/**
 * Says that the app is running. It does not check the AI provider: an outage there must not make
 * the host restart the app, and a check would use up the AI quota.
 */
@RestController
class HealthController {

    record Health(String status) {
    }

    @GetMapping("/health")
    Health health() {
        return new Health("UP");
    }
}
