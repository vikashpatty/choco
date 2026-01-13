package com.example.cryptopipeline.service;

import com.example.cryptopipeline.document.MarketAlert;
import com.example.cryptopipeline.repository.MarketAlertRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing market alerts in MongoDB.
 * Handles both Spark DataFrame writes and Spring Data MongoDB operations.
 */
@Slf4j
@Service
public class MongoMarketAlertService {

    private final MarketAlertRepository marketAlertRepository;
    private final MongoTemplate mongoTemplate;
    private final String mongoUri;

    @Autowired
    public MongoMarketAlertService(
            MarketAlertRepository marketAlertRepository,
            MongoTemplate mongoTemplate,
            String mongoConnectionUri) {
        this.marketAlertRepository = marketAlertRepository;
        this.mongoTemplate = mongoTemplate;
        this.mongoUri = mongoConnectionUri;
    }

    /**
     * Saves a Spark DataFrame directly to MongoDB using Mongo-Spark connector.
     * This is the primary method for writing streaming data to MongoDB.
     *
     * @param dataFrame The Spark DataFrame containing processed market data with anomaly flags
     * @param mongoDbName The target MongoDB database name
     * @param collectionName The target collection name (usually "market_alerts")
     */
    public void saveDataFrameToMongoDB(Dataset<Row> dataFrame, String mongoDbName, String collectionName) {
        try {
            log.info("Saving DataFrame to MongoDB collection: {}.{}", mongoDbName, collectionName);

            dataFrame
                    .write()
                    .format("com.mongodb.spark.sql.DefaultSource")
                    .option("spark.mongodb.output.uri", mongoUri + "/" + mongoDbName + "." + collectionName)
                    .option("spark.mongodb.output.writeModel", "InsertOne")
                    .mode("append")
                    .save();

            log.info("Successfully saved DataFrame to MongoDB collection: {}.{}", mongoDbName, collectionName);

        } catch (Exception e) {
            log.error("Error saving DataFrame to MongoDB: ", e);
            throw new RuntimeException("Failed to save DataFrame to MongoDB", e);
        }
    }

    /**
     * Saves a single MarketAlert document to MongoDB using Spring Data MongoDB.
     *
     * @param marketAlert The MarketAlert document to save
     * @return The saved MarketAlert document
     */
    public MarketAlert saveMarketAlert(MarketAlert marketAlert) {
        try {
            if (marketAlert.getCreatedAt() == null) {
                marketAlert.setCreatedAt(System.currentTimeMillis());
            }
            // Determine alert severity based on anomaly flag and percentage change
            if (marketAlert.getIsAnomaly()) {
                if (marketAlert.getPercentageChange() < -0.10) {
                    marketAlert.setAlertSeverity("CRITICAL");
                } else {
                    marketAlert.setAlertSeverity("WARNING");
                }
            } else {
                marketAlert.setAlertSeverity("NORMAL");
            }

            MarketAlert saved = marketAlertRepository.save(marketAlert);
            log.debug("Saved market alert: {} = {} (anomaly: {})", 
                     saved.getSymbol(), saved.getPrice(), saved.getIsAnomaly());
            return saved;
        } catch (Exception e) {
            log.error("Error saving market alert: ", e);
            throw new RuntimeException("Failed to save market alert", e);
        }
    }

    /**
     * Saves multiple MarketAlert documents to MongoDB in batch.
     *
     * @param marketAlerts List of MarketAlert documents to save
     * @return List of saved MarketAlert documents
     */
    public List<MarketAlert> saveMarketAlertsBatch(List<MarketAlert> marketAlerts) {
        try {
            log.info("Saving batch of {} market alerts to MongoDB", marketAlerts.size());

            // Set timestamps and alert severity for all alerts
            long currentTime = System.currentTimeMillis();
            marketAlerts.forEach(alert -> {
                if (alert.getCreatedAt() == null) {
                    alert.setCreatedAt(currentTime);
                }
                if (alert.getIsAnomaly()) {
                    alert.setAlertSeverity(alert.getPercentageChange() < -0.10 ? "CRITICAL" : "WARNING");
                } else {
                    alert.setAlertSeverity("NORMAL");
                }
            });

            List<MarketAlert> saved = marketAlertRepository.saveAll(marketAlerts);
            log.info("Successfully saved {} market alerts to MongoDB", saved.size());
            return saved;
        } catch (Exception e) {
            log.error("Error saving market alerts batch: ", e);
            throw new RuntimeException("Failed to save market alerts batch", e);
        }
    }

    /**
     * Converts a Spark DataFrame Row to a MarketAlert document.
     * Used internally for DataFrame-to-MongoDB conversion.
     *
     * @param row The Spark DataFrame Row
     * @return MarketAlert document
     */
    public MarketAlert convertRowToMarketAlert(Row row) {
        Double percentageChange = 0.0;
        try {
            percentageChange = row.getDouble(row.fieldIndex("percentage_change"));
        } catch (Exception e) {
            log.warn("Could not retrieve percentage_change from row");
        }

        Boolean isAnomaly = false;
        try {
            isAnomaly = row.getBoolean(row.fieldIndex("isAnomaly"));
        } catch (Exception e) {
            log.warn("Could not retrieve isAnomaly from row");
        }

        String alertSeverity = isAnomaly ? 
                (percentageChange < -0.10 ? "CRITICAL" : "WARNING") : "NORMAL";

        return MarketAlert.builder()
                .symbol(row.getString(row.fieldIndex("symbol")))
                .price(row.getDouble(row.fieldIndex("price")))
                .timestamp(row.getLong(row.fieldIndex("timestamp")))
                .movingAverage30s(row.getDouble(row.fieldIndex("moving_average_30s")))
                .percentageChange(percentageChange)
                .isAnomaly(isAnomaly)
                .createdAt(System.currentTimeMillis())
                .alertSeverity(alertSeverity)
                .build();
    }

    /**
     * Retrieves all anomaly-flagged alerts from MongoDB.
     *
     * @return List of anomaly alerts
     */
    public List<MarketAlert> findAllAnomalies() {
        try {
            List<MarketAlert> anomalies = marketAlertRepository.findByIsAnomalyTrue();
            log.info("Retrieved {} anomalies from MongoDB", anomalies.size());
            return anomalies;
        } catch (Exception e) {
            log.error("Error retrieving anomalies: ", e);
            throw new RuntimeException("Failed to retrieve anomalies", e);
        }
    }

    /**
     * Retrieves all alerts for a specific symbol.
     *
     * @param symbol The cryptocurrency symbol
     * @return List of market alerts for the symbol
     */
    public List<MarketAlert> findBySymbol(String symbol) {
        try {
            return marketAlertRepository.findBySymbol(symbol);
        } catch (Exception e) {
            log.error("Error retrieving alerts for symbol {}: ", symbol, e);
            throw new RuntimeException("Failed to retrieve alerts for symbol", e);
        }
    }

    /**
     * Retrieves all alerts created within a specific time range.
     *
     * @param startTime The start timestamp (in milliseconds)
     * @param endTime The end timestamp (in milliseconds)
     * @return List of market alerts within the time range
     */
    public List<MarketAlert> findByTimeRange(Long startTime, Long endTime) {
        try {
            return marketAlertRepository.findByCreatedAtBetween(startTime, endTime);
        } catch (Exception e) {
            log.error("Error retrieving alerts for time range: ", e);
            throw new RuntimeException("Failed to retrieve alerts for time range", e);
        }
    }

    /**
     * Retrieves all critical-severity alerts (price drop > 10%).
     *
     * @return List of critical alerts
     */
    public List<MarketAlert> findCriticalAlerts() {
        try {
            return marketAlertRepository.findByAlertSeverity("CRITICAL");
        } catch (Exception e) {
            log.error("Error retrieving critical alerts: ", e);
            throw new RuntimeException("Failed to retrieve critical alerts", e);
        }
    }

    /**
     * Gets statistics on anomaly detection results.
     * Useful for monitoring and reporting.
     *
     * @return Map containing anomaly statistics
     */
    public AnomalyStats getAnomalyStats() {
        try {
            List<MarketAlert> allAlerts = marketAlertRepository.findAll();
            long anomalyCount = allAlerts.stream().filter(MarketAlert::getIsAnomaly).count();
            long normalCount = allAlerts.size() - anomalyCount;
            long criticalCount = allAlerts.stream()
                    .filter(a -> "CRITICAL".equals(a.getAlertSeverity())).count();

            return AnomalyStats.builder()
                    .totalAlerts(allAlerts.size())
                    .anomalies(anomalyCount)
                    .normal(normalCount)
                    .critical(criticalCount)
                    .anomalyPercentage((double) anomalyCount / allAlerts.size() * 100)
                    .build();
        } catch (Exception e) {
            log.error("Error calculating anomaly stats: ", e);
            throw new RuntimeException("Failed to calculate anomaly stats", e);
        }
    }

    /**
     * Inner class for anomaly statistics.
     */
    public static class AnomalyStats {
        public long totalAlerts;
        public long anomalies;
        public long normal;
        public long critical;
        public double anomalyPercentage;

        public AnomalyStats(long totalAlerts, long anomalies, long normal, long critical, double anomalyPercentage) {
            this.totalAlerts = totalAlerts;
            this.anomalies = anomalies;
            this.normal = normal;
            this.critical = critical;
            this.anomalyPercentage = anomalyPercentage;
        }

        public static class Builder {
            private long totalAlerts;
            private long anomalies;
            private long normal;
            private long critical;
            private double anomalyPercentage;

            public Builder totalAlerts(long totalAlerts) {
                this.totalAlerts = totalAlerts;
                return this;
            }

            public Builder anomalies(long anomalies) {
                this.anomalies = anomalies;
                return this;
            }

            public Builder normal(long normal) {
                this.normal = normal;
                return this;
            }

            public Builder critical(long critical) {
                this.critical = critical;
                return this;
            }

            public Builder anomalyPercentage(double anomalyPercentage) {
                this.anomalyPercentage = anomalyPercentage;
                return this;
            }

            public AnomalyStats build() {
                return new AnomalyStats(totalAlerts, anomalies, normal, critical, anomalyPercentage);
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public long getTotalAlerts() { return totalAlerts; }
        public long getAnomalies() { return anomalies; }
        public long getNormal() { return normal; }
        public long getCritical() { return critical; }
        public double getAnomalyPercentage() { return anomalyPercentage; }
    }
}
