package com.example.cryptopipeline.controller;

import com.example.cryptopipeline.service.AnomalyDetectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing anomaly detection streaming job.
 * Provides endpoints to control and monitor the Spark Streaming service.
 */
@Slf4j
@RestController
@RequestMapping("/api/anomaly-detection")
public class AnomalyDetectionController {

    private final AnomalyDetectionService anomalyDetectionService;

    @Autowired
    public AnomalyDetectionController(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    /**
     * Starts the anomaly detection streaming job.
     * Initiates Spark Streaming job that processes data from 'market-data' Kafka topic.
     *
     * @return Response message indicating the job has started
     */
    @PostMapping("/start")
    public ResponseEntity<String> startAnomalyDetection() {
        try {
            log.info("Received request to start anomaly detection service");
            // Note: In production, implement proper state management to prevent duplicate starts
            new Thread(() -> {
                anomalyDetectionService.startAnomalyDetection();
            }, "AnomalyDetectionThread").start();
            return ResponseEntity.ok("Anomaly detection streaming job started");
        } catch (Exception e) {
            log.error("Error starting anomaly detection: ", e);
            return ResponseEntity.status(500).body("Error starting anomaly detection: " + e.getMessage());
        }
    }

    /**
     * Stops the anomaly detection streaming job.
     * Gracefully terminates the Spark Streaming job and releases resources.
     *
     * @return Response message indicating the job has stopped
     */
    @PostMapping("/stop")
    public ResponseEntity<String> stopAnomalyDetection() {
        try {
            log.info("Received request to stop anomaly detection service");
            anomalyDetectionService.stopAnomalyDetection();
            return ResponseEntity.ok("Anomaly detection streaming job stopped");
        } catch (Exception e) {
            log.error("Error stopping anomaly detection: ", e);
            return ResponseEntity.status(500).body("Error stopping anomaly detection: " + e.getMessage());
        }
    }

    /**
     * Gets the status of the anomaly detection streaming job.
     * Returns information about whether the job is active and processing data.
     *
     * @return Status information as JSON
     */
    @GetMapping("/status")
    public ResponseEntity<?> getStatus() {
        try {
            var query = anomalyDetectionService.getStreamingQuery();
            if (query == null) {
                return ResponseEntity.ok(new StatusResponse("inactive", "Streaming query has not been started"));
            }
            boolean isActive = query.isActive();
            String status = isActive ? "active" : "inactive";
            String message = isActive ? "Anomaly detection streaming job is running" : "Anomaly detection streaming job is not running";
            return ResponseEntity.ok(new StatusResponse(status, message));
        } catch (Exception e) {
            log.error("Error getting anomaly detection status: ", e);
            return ResponseEntity.status(500).body("Error getting status: " + e.getMessage());
        }
    }

    /**
     * Inner class for status response payload.
     */
    public static class StatusResponse {
        public String status;
        public String message;

        public StatusResponse(String status, String message) {
            this.status = status;
            this.message = message;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }
    }
}
