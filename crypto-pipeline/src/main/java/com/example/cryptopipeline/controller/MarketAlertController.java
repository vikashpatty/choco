package com.example.cryptopipeline.controller;

import com.example.cryptopipeline.document.MarketAlert;
import com.example.cryptopipeline.service.MongoMarketAlertService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing and querying market alerts from MongoDB.
 * Provides endpoints to retrieve anomaly alerts, statistics, and historical data.
 */
@Slf4j
@RestController
@RequestMapping("/api/market-alerts")
public class MarketAlertController {

    private final MongoMarketAlertService mongoMarketAlertService;

    @Autowired
    public MarketAlertController(MongoMarketAlertService mongoMarketAlertService) {
        this.mongoMarketAlertService = mongoMarketAlertService;
    }

    /**
     * Retrieves all anomaly-flagged alerts from MongoDB.
     * Filters records where isAnomaly = true.
     *
     * @return List of anomaly market alerts
     */
    @GetMapping("/anomalies")
    public ResponseEntity<List<MarketAlert>> getAllAnomalies() {
        try {
            log.info("Fetching all anomaly alerts from MongoDB");
            List<MarketAlert> anomalies = mongoMarketAlertService.findAllAnomalies();
            return ResponseEntity.ok(anomalies);
        } catch (Exception e) {
            log.error("Error fetching anomalies: ", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Retrieves all critical-severity alerts (price drop > 10%).
     * These represent the most significant price anomalies.
     *
     * @return List of critical market alerts
     */
    @GetMapping("/critical")
    public ResponseEntity<List<MarketAlert>> getCriticalAlerts() {
        try {
            log.info("Fetching critical alerts from MongoDB");
            List<MarketAlert> criticalAlerts = mongoMarketAlertService.findCriticalAlerts();
            return ResponseEntity.ok(criticalAlerts);
        } catch (Exception e) {
            log.error("Error fetching critical alerts: ", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Retrieves all alerts for a specific cryptocurrency symbol.
     * Includes both normal and anomaly-flagged records.
     *
     * @param symbol The cryptocurrency symbol (e.g., "BTC/USD")
     * @return List of market alerts for the symbol
     */
    @GetMapping("/symbol/{symbol}")
    public ResponseEntity<List<MarketAlert>> getAlertsBySymbol(@PathVariable String symbol) {
        try {
            log.info("Fetching alerts for symbol: {}", symbol);
            List<MarketAlert> alerts = mongoMarketAlertService.findBySymbol(symbol);
            return ResponseEntity.ok(alerts);
        } catch (Exception e) {
            log.error("Error fetching alerts for symbol {}: ", symbol, e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Retrieves alerts created within a specific time range.
     * Useful for historical analysis and trend detection.
     *
     * @param startTime The start timestamp in milliseconds
     * @param endTime The end timestamp in milliseconds
     * @return List of market alerts within the time range
     */
    @GetMapping("/time-range")
    public ResponseEntity<List<MarketAlert>> getAlertsByTimeRange(
            @RequestParam("startTime") Long startTime,
            @RequestParam("endTime") Long endTime) {
        try {
            log.info("Fetching alerts for time range: {} to {}", startTime, endTime);
            List<MarketAlert> alerts = mongoMarketAlertService.findByTimeRange(startTime, endTime);
            return ResponseEntity.ok(alerts);
        } catch (Exception e) {
            log.error("Error fetching alerts for time range: ", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Gets statistics on anomaly detection results.
     * Returns counts of total alerts, anomalies, normal records, critical alerts,
     * and anomaly percentage.
     *
     * @return Anomaly statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getAnomalyStats() {
        try {
            log.info("Calculating anomaly statistics");
            MongoMarketAlertService.AnomalyStats stats = mongoMarketAlertService.getAnomalyStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Error calculating anomaly stats: ", e);
            return ResponseEntity.status(500).body("Error calculating statistics: " + e.getMessage());
        }
    }

    /**
     * Saves a single market alert to MongoDB.
     * Used for manual alert creation or testing purposes.
     *
     * @param marketAlert The market alert to save
     * @return The saved market alert with generated ID
     */
    @PostMapping("/save")
    public ResponseEntity<MarketAlert> saveMarketAlert(@RequestBody MarketAlert marketAlert) {
        try {
            log.info("Saving market alert for symbol: {}", marketAlert.getSymbol());
            MarketAlert saved = mongoMarketAlertService.saveMarketAlert(marketAlert);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            log.error("Error saving market alert: ", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Health check endpoint for market alerts service.
     * Returns status information about the MongoDB connection and collection.
     *
     * @return Health status response
     */
    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        try {
            MongoMarketAlertService.AnomalyStats stats = mongoMarketAlertService.getAnomalyStats();
            return ResponseEntity.ok(new HealthResponse("healthy", "MongoDB market_alerts collection is accessible", stats.getTotalAlerts()));
        } catch (Exception e) {
            log.error("Health check failed: ", e);
            return ResponseEntity.status(503).body(new HealthResponse("unhealthy", "MongoDB is not accessible: " + e.getMessage(), 0L));
        }
    }

    /**
     * Inner class for health check response.
     */
    public static class HealthResponse {
        public String status;
        public String message;
        public Long totalRecords;

        public HealthResponse(String status, String message, Long totalRecords) {
            this.status = status;
            this.message = message;
            this.totalRecords = totalRecords;
        }

        public String getStatus() { return status; }
        public String getMessage() { return message; }
        public Long getTotalRecords() { return totalRecords; }
    }
}
