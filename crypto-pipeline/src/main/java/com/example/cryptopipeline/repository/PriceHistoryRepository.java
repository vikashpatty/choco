package com.example.cryptopipeline.repository;

import com.example.cryptopipeline.document.PriceHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * MongoDB repository for PriceHistory documents.
 * Provides access to historical price data for sentiment analysis.
 */
@Repository
public interface PriceHistoryRepository extends MongoRepository<PriceHistory, String> {

    /**
     * Finds the last N price records for a symbol, ordered by timestamp descending.
     *
     * @param symbol The cryptocurrency symbol
     * @param limit The number of records to retrieve
     * @return List of the most recent price records
     */
    @Query(value = "{ 'symbol': ?0 }", sort = "{ 'timestamp': -1 }")
    List<PriceHistory> findLastNPricesBySymbol(String symbol, int limit);

    /**
     * Finds all price records for a symbol within a time range.
     *
     * @param symbol The cryptocurrency symbol
     * @param startTime The start timestamp
     * @param endTime The end timestamp
     * @return List of price records within the time range
     */
    @Query("{ 'symbol': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<PriceHistory> findBySymbolAndTimeRange(String symbol, Long startTime, Long endTime);

    /**
     * Deletes all price history records older than a specific timestamp.
     * Used for cleanup to maintain database size.
     *
     * @param timestamp The cutoff timestamp
     * @return Number of deleted records
     */
    @Query(value = "{ 'recorded_at': { $lt: ?0 } }", delete = true)
    Long deleteOlderThan(Long timestamp);
}
