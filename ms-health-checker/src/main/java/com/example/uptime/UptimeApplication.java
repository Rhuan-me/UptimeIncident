package com.example.uptime;

import io.camunda.zeebe.spring.client.annotation.Deployment;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the ms-health-checker Spring Boot application.
 * Automatically deploys the incident-management BPMN model to the Zeebe broker on startup.
 */
@SpringBootApplication
@Deployment(resources = "classpath:bpmn/incident-management.bpmn")
public class UptimeApplication {

    /**
     * Bootstraps the Spring Boot application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(UptimeApplication.class, args);
    }
}
