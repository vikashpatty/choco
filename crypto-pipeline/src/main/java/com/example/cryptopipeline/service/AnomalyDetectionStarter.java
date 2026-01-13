package com.example.cryptopipeline.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Component for managing the anomaly detection service lifecycle.
 * Automatically starts the Spark Streaming job when the Spring Boot application is ready.
 */
@Slf4j
@Component
public class AnomalyDetectionStarter {

    private final AnomalyDetectionService anomalyDetectionService;

    @Autowired
    public AnomalyDetectionStarter(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    /**
     * Starts the anomaly detection streaming job after Spring Boot application is ready.
     * This ensures all dependencies are initialized before starting the Spark job.
     *
     * Note: In production, you may want to control this via configuration properties
     * (e.g., spring.crypto.anomaly-detection.enabled=true) or trigger it via an endpoint.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void startAnomalyDetectionOnApplicationStart() {
        try {
            log.info("Application is ready, starting anomaly detection service...");
            // Run in a separate thread to prevent blocking the Spring Boot startup
            Thread anomalyThread = new Thread(() -> {
                anomalyDetectionService.startAnomalyDetection();
            }, "AnomalyDetectionThread");
            anomalyThread.setDaemon(false);  // Keep JVM alive while this thread is running
            anomalyThread.start();
        } catch (Exception e) {
            log.error("Failed to start anomaly detection service: ", e);
        }
    }
}
