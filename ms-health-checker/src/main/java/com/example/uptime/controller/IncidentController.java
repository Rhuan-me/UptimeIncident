package com.example.uptime.controller;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ProcessInstanceResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller responsible for initiating and monitoring incident remediation workflows.
 * Exposes endpoints to trigger the Camunda 8 Zeebe BPMN process and returns the final evaluated outcome.
 */
@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final ZeebeClient zeebeClient;

    /**
     * Constructs the IncidentController with the auto-configured ZeebeClient.
     *
     * @param zeebeClient the Zeebe client instance used for broker communication
     */
    public IncidentController(ZeebeClient zeebeClient) {
        this.zeebeClient = zeebeClient;
    }

    /**
     * Triggers the Incident Management BPMN workflow synchronously and waits for completion.
     *
     * @param request optional payload containing service details and custom metrics (e.g. cpu_usage, response_time)
     * @return ResponseEntity with the workflow execution results, evaluated severity, and recommended action
     */
    @PostMapping("/trigger")
    public ResponseEntity<Map<String, Object>> triggerIncident(@RequestBody(required = false) Map<String, Object> request) {
        Map<String, Object> req = request != null ? request : Map.of();
        Map<String, Object> variables = new HashMap<>();

        // Service identifiers
        variables.put("service_name", req.getOrDefault("service_name", "auth-service"));
        variables.put("error_code", req.getOrDefault("error_code", "503_SERVICE_UNAVAILABLE"));

        // Optional custom metrics overrides
        if (req.containsKey("cpu_usage")) {
            variables.put("cpu_usage", req.get("cpu_usage"));
        }
        if (req.containsKey("response_time")) {
            variables.put("response_time", req.get("response_time"));
        }
        if (req.containsKey("memory_usage")) {
            variables.put("memory_usage", req.get("memory_usage"));
        }

        // Start workflow instance and await the completed outcome synchronously
        ProcessInstanceResult result = zeebeClient.newCreateInstanceCommand()
                .bpmnProcessId("incident-management-process")
                .latestVersion()
                .variables(variables)
                .withResult()
                .send()
                .join();

        Map<String, Object> finalVariables = result.getVariablesAsMap();

        Map<String, Object> response = new HashMap<>();
        response.put("processInstanceKey", result.getProcessInstanceKey());
        response.put("bpmnProcessId", result.getBpmnProcessId());
        response.put("version", result.getVersion());
        response.put("status", "COMPLETED");
        response.put("message", "Incident workflow completed successfully");
        response.put("severity", finalVariables.get("severity"));
        response.put("recommended_action", finalVariables.get("recommended_action"));
        response.put("evaluated_metrics", Map.of(
                "service_name", finalVariables.getOrDefault("service_name", "auth-service"),
                "cpu_usage", finalVariables.getOrDefault("cpu_usage", 0.0),
                "response_time", finalVariables.getOrDefault("response_time", 0),
                "memory_usage", finalVariables.getOrDefault("memory_usage", 0)
        ));

        return ResponseEntity.ok(response);
    }
}
