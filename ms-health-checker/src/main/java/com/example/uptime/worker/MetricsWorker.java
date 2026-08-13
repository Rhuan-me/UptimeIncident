package com.example.uptime.worker;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Worker component subscribed to the "fetch-service-metrics" job type.
 * Simulates metric collection (CPU usage, response time, and memory) for an unhealthy service.
 */
@Component
public class MetricsWorker {

    /**
     * Handles the metric fetching step in the BPMN process.
     * Extracts existing variables or applies default metrics to be analyzed downstream.
     *
     * @param client the Zeebe job client
     * @param job    the activated job containing process instance metadata and variables
     * @return a map of metrics injected into the process instance variables
     */
    @JobWorker(type = "fetch-service-metrics")
    public Map<String, Object> handleFetchMetrics(final JobClient client, final ActivatedJob job) {
        Map<String, Object> vars = job.getVariablesAsMap();
        String serviceName = (String) vars.getOrDefault("service_name", "unknown-service");

        // Retrieve process variables if provided during trigger, otherwise apply defaults
        Object cpuUsage = vars.getOrDefault("cpu_usage", 92.5);
        Object responseTime = vars.getOrDefault("response_time", 3500);
        Object memoryUsage = vars.getOrDefault("memory_usage", 2048);

        System.out.printf("[Spring Boot Worker] Fetching metrics for service '%s': CPU = %s%%, Response Time = %sms%n",
                serviceName, cpuUsage, responseTime);

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("cpu_usage", cpuUsage);
        metrics.put("response_time", responseTime);
        metrics.put("memory_usage", memoryUsage);
        return metrics;
    }
}
