package com.example.serviceb.controller;

import com.example.serviceb.model.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api")
@Slf4j
public class DataController {

    private final AtomicInteger requestCounter = new AtomicInteger(0);

    @GetMapping("/health")
    public String health() {
        return "Service B is running!";
    }

    /**
     * Endpoint chính - trả về data
     * Có thể điều khiển hành vi bằng query parameters
     */
    @GetMapping("/data")
    public Response getData(
            @RequestParam(required = false, defaultValue = "false") boolean fail,
            @RequestParam(required = false, defaultValue = "0") int delay) {
        
        int count = requestCounter.incrementAndGet();
        log.info("Request #{} received - fail={}, delay={}", count, fail, delay);

        // Simulate delay nếu được yêu cầu
        if (delay > 0) {
            try {
                Thread.sleep(delay);
                log.info("Delayed {} ms", delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Simulate failure nếu được yêu cầu
        if (fail) {
            log.error("Simulating failure for request #{}", count);
            throw new RuntimeException("Simulated error from Service B");
        }

        return new Response(
            "Data from Service B - Request #" + count,
            "Service B",
            System.currentTimeMillis()
        );
    }

    /**
     * Endpoint để test Retry Pattern
     * Sẽ fail 2 lần đầu, success lần thứ 3
     */
    @GetMapping("/data-flaky")
    public Response getFlakyData() {
        int count = requestCounter.incrementAndGet();
        log.info("Flaky request #{} received", count);

        // Fail 2 lần đầu, success từ lần thứ 3
        if (count % 3 != 0) {
            log.error("Flaky endpoint failing for request #{}", count);
            throw new RuntimeException("Temporary error from Service B");
        }

        log.info("Flaky endpoint succeeding for request #{}", count);
        return new Response(
            "Success after retries - Request #" + count,
            "Service B (Flaky endpoint)",
            System.currentTimeMillis()
        );
    }

    /**
     * Endpoint để test Circuit Breaker
     * Sẽ fail 100% trong 30 giây đầu
     */
    @GetMapping("/data-unreliable")
    public Response getUnreliableData() {
        int count = requestCounter.incrementAndGet();
        log.info("Unreliable request #{} received", count);

        // 80% chance of failure để test Circuit Breaker
        if (Math.random() < 0.8) {
            log.error("Unreliable endpoint failing for request #{}", count);
            throw new RuntimeException("Service B is temporarily unavailable");
        }

        return new Response(
            "Lucky success - Request #" + count,
            "Service B (Unreliable endpoint)",
            System.currentTimeMillis()
        );
    }

    /**
     * Endpoint chậm để test Timeout và Bulkhead
     */
    @GetMapping("/data-slow")
    public Response getSlowData() throws InterruptedException {
        int count = requestCounter.incrementAndGet();
        log.info("Slow request #{} received", count);

        // Delay 3 giây
        Thread.sleep(3000);

        return new Response(
            "Slow response - Request #" + count,
            "Service B (Slow endpoint)",
            System.currentTimeMillis()
        );
    }

    /**
     * Reset counter để test lại từ đầu
     */
    @GetMapping("/reset")
    public String reset() {
        int oldCount = requestCounter.getAndSet(0);
        log.info("Counter reset from {} to 0", oldCount);
        return "Counter reset from " + oldCount + " to 0";
    }
}
