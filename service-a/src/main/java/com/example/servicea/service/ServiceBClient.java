package com.example.servicea.service;

import com.example.servicea.model.Response;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class ServiceBClient {

    private final RestTemplate restTemplate;
    
    @Value("${service-b.url}")
    private String serviceBUrl;

    public ServiceBClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Demo Circuit Breaker Pattern
     * Circuit breaker sẽ mở (open) khi failure rate > 50% trong 10 requests
     */
    @CircuitBreaker(name = "serviceB", fallbackMethod = "circuitBreakerFallback")
    public Response callWithCircuitBreaker() {
        log.info("Calling Service B with Circuit Breaker");
        return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
    }

    /**
     * Demo Retry Pattern
     * Sẽ retry tối đa 3 lần với exponential backoff
     */
    @Retry(name = "serviceB", fallbackMethod = "retryFallback")
    public Response callWithRetry() {
        log.info("Calling Service B with Retry");
        return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
    }

    /**
     * Demo Rate Limiter Pattern
     * Giới hạn 10 calls mỗi giây
     */
    @RateLimiter(name = "serviceB", fallbackMethod = "rateLimiterFallback")
    public Response callWithRateLimiter() {
        log.info("Calling Service B with Rate Limiter");
        return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
    }

    /**
     * Demo Bulkhead Pattern
     * Giới hạn tối đa 5 concurrent calls
     */
    @Bulkhead(name = "serviceB", fallbackMethod = "bulkheadFallback")
    public Response callWithBulkhead() {
        log.info("Calling Service B with Bulkhead");
        return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
    }

    /**
     * Demo kết hợp tất cả patterns
     * Thứ tự áp dụng: Retry -> CircuitBreaker -> RateLimiter -> Bulkhead
     */
    @Retry(name = "serviceB")
    @CircuitBreaker(name = "serviceB")
    @RateLimiter(name = "serviceB")
    @Bulkhead(name = "serviceB", fallbackMethod = "combinedFallback")
    public Response callWithAllPatterns() {
        log.info("Calling Service B with all patterns combined");
        return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
    }

    // Fallback methods
    private Response circuitBreakerFallback(Exception e) {
        log.error("Circuit Breaker activated! Error: {}", e.getMessage());
        return new Response(
            "Service B is unavailable (Circuit Breaker OPEN)", 
            "Fallback from Service A",
            System.currentTimeMillis()
        );
    }

    private Response retryFallback(Exception e) {
        log.error("All retry attempts failed! Error: {}", e.getMessage());
        return new Response(
            "Service B failed after retries", 
            "Fallback from Service A",
            System.currentTimeMillis()
        );
    }

    private Response rateLimiterFallback(Exception e) {
        log.error("Rate limit exceeded! Error: {}", e.getMessage());
        return new Response(
            "Too many requests to Service B", 
            "Fallback from Service A",
            System.currentTimeMillis()
        );
    }

    private Response bulkheadFallback(Exception e) {
        log.error("Bulkhead full! Error: {}", e.getMessage());
        return new Response(
            "Service B is too busy (Bulkhead full)", 
            "Fallback from Service A",
            System.currentTimeMillis()
        );
    }

    private Response combinedFallback(Exception e) {
        log.error("Combined patterns fallback! Error: {}", e.getMessage());
        return new Response(
            "Service B unavailable (protected by multiple patterns)", 
            "Fallback from Service A",
            System.currentTimeMillis()
        );
    }
}
