package com.example.cryptopipeline.repository;

import com.example.cryptopipeline.document.MarketAlert;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * MongoDB repository for MarketAlert documents.
 * Provides CRUD operations and custom queries for the market_alerts collection.
 */
@Repository
public interface MarketAlertRepository extends MongoRepository<MarketAlert, String> {

    /**
     * Finds all market alerts for a specific cryptocurrency symbol.
     *
     * @param symbol The cryptocurrency symbol (e.g., "BTC/USD")
     * @return List of market alerts for the symbol
     */
    List<MarketAlert> findBySymbol(String symbol);

    /**
     * Finds all anomaly-flagged alerts.
     *
     * @return List of market alerts where isAnomaly is true
     */
    List<MarketAlert> findByIsAnomalyTrue();

    /**
     * Finds all normal (non-anomaly) alerts.
     *
     * @return List of market alerts where isAnomaly is false
     */
    List<MarketAlert> findByIsAnomalyFalse();

    /**
     * Finds all alerts for a symbol with anomaly flag.
     *
     * @param symbol The cryptocurrency symbol
     * @param isAnomaly The anomaly flag
     * @return List of matching market alerts
     */
    List<MarketAlert> findBySymbolAndIsAnomaly(String symbol, Boolean isAnomaly);

    /**
     * Finds all alerts with a specific alert severity level.
     *
     * @param alertSeverity The severity level ("NORMAL", "WARNING", "CRITICAL")
     * @return List of alerts with the specified severity
     */
    List<MarketAlert> findByAlertSeverity(String alertSeverity);

    /**
     * Finds all alerts created after a specific timestamp.
     *
     * @param createdAt The timestamp (in milliseconds)
     * @return List of alerts created after the timestamp
     */
    @Query("{ 'created_at': { $gt: ?0 } }")
    List<MarketAlert> findByCreatedAtAfter(Long createdAt);

    /**
     * Finds all alerts within a time range.
     *
     * @param startTime The start timestamp (in milliseconds)
     * @param endTime The end timestamp (in milliseconds)
     * @return List of alerts within the time range
     */
    @Query("{ 'created_at': { $gte: ?0, $lte: ?1 } }")
    List<MarketAlert> findByCreatedAtBetween(Long startTime, Long endTime);
}
