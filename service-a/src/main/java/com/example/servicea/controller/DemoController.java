package com.example.servicea.controller;

import com.example.servicea.model.Response;
import com.example.servicea.service.ServiceBClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DemoController {

    private final ServiceBClient serviceBClient;

    @GetMapping("/health")
    public String health() {
        return "Service A is running!";
    }

    /**
     * Demo Circuit Breaker Pattern
     * Test: Gọi endpoint này nhiều lần khi Service B down
     */
    @GetMapping("/circuit-breaker")
    public Response testCircuitBreaker() {
        return serviceBClient.callWithCircuitBreaker();
    }

    /**
     * Demo Retry Pattern
     * Test: Service B sẽ fail vài lần đầu rồi succeed
     */
    @GetMapping("/retry")
    public Response testRetry() {
        return serviceBClient.callWithRetry();
    }

    /**
     * Demo Rate Limiter Pattern
     * Test: Gọi endpoint này nhanh liên tiếp (>10 calls/giây)
     */
    @GetMapping("/rate-limiter")
    public Response testRateLimiter() {
        return serviceBClient.callWithRateLimiter();
    }

    /**
     * Demo Bulkhead Pattern
     * Test: Gọi endpoint này đồng thời nhiều lần (>5 concurrent calls)
     */
    @GetMapping("/bulkhead")
    public Response testBulkhead() {
        return serviceBClient.callWithBulkhead();
    }

    /**
     * Demo kết hợp tất cả patterns
     * Test: Endpoint này được bảo vệ bởi tất cả các patterns
     */
    @GetMapping("/all-patterns")
    public Response testAllPatterns() {
        return serviceBClient.callWithAllPatterns();
    }
}
