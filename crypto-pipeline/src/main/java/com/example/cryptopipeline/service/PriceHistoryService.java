package com.example.cryptopipeline.service;

import com.example.cryptopipeline.document.PriceHistory;
import com.example.cryptopipeline.repository.PriceHistoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for managing historical price data.
 * Maintains a rolling window of recent prices for LLM sentiment analysis.
 */
@Slf4j
@Service
public class PriceHistoryService {

    private final PriceHistoryRepository priceHistoryRepository;

    private static final long PRICE_HISTORY_RETENTION_MS = 24 * 60 * 60 * 1000; // 24 hours

    @Autowired
    public PriceHistoryService(PriceHistoryRepository priceHistoryRepository) {
        this.priceHistoryRepository = priceHistoryRepository;
    }

    /**
     * Records a new price point in the history.
     * Called for each market data point processed.
     *
     * @param symbol The cryptocurrency symbol
     * @param price The price value
     * @param timestamp The data point timestamp
     * @param isAnomaly Whether this price point was flagged as anomaly
     */
    public void recordPrice(String symbol, Double price, Long timestamp, Boolean isAnomaly) {
        try {
            PriceHistory priceHistory = PriceHistory.builder()
                    .symbol(symbol)
                    .price(price)
                    .timestamp(timestamp)
                    .isAnomaly(isAnomaly)
                    .recordedAt(System.currentTimeMillis())
                    .build();

            priceHistoryRepository.save(priceHistory);
            log.debug("Recorded price for {}: ${}", symbol, price);
        } catch (Exception e) {
            log.error("Error recording price history: ", e);
        }
    }

    /**
     * Retrieves the last N prices for a symbol.
     *
     * @param symbol The cryptocurrency symbol
     * @param limit The number of records to retrieve
     * @return List of recent price history records
     */
    public List<PriceHistory> getLastNPrices(String symbol, int limit) {
        try {
            return priceHistoryRepository.findLastNPricesBySymbol(symbol, limit);
        } catch (Exception e) {
            log.error("Error retrieving price history for {}: ", symbol, e);
            return List.of();
        }
    }

    /**
     * Retrieves prices within a time range.
     *
     * @param symbol The cryptocurrency symbol
     * @param startTime The start timestamp
     * @param endTime The end timestamp
     * @return List of price records within the range
     */
    public List<PriceHistory> getPricesByTimeRange(String symbol, Long startTime, Long endTime) {
        try {
            return priceHistoryRepository.findBySymbolAndTimeRange(symbol, startTime, endTime);
        } catch (Exception e) {
            log.error("Error retrieving price history for time range: ", e);
            return List.of();
        }
    }

    /**
     * Cleans up old price history records based on retention policy.
     * Should be called periodically (e.g., via scheduled task).
     *
     * @return Number of records deleted
     */
    public long cleanupOldPriceHistory() {
        try {
            long cutoffTime = System.currentTimeMillis() - PRICE_HISTORY_RETENTION_MS;
            Long deletedCount = priceHistoryRepository.deleteOlderThan(cutoffTime);
            log.info("Deleted {} old price history records", deletedCount);
            return deletedCount;
        } catch (Exception e) {
            log.error("Error cleaning up price history: ", e);
            return 0;
        }
    }

    /**
     * Calculates simple statistics on price history.
     *
     * @param symbol The cryptocurrency symbol
     * @param limit The number of records to analyze
     * @return Price statistics
     */
    public PriceStatistics calculateStatistics(String symbol, int limit) {
        try {
            List<PriceHistory> prices = getLastNPrices(symbol, limit);
            if (prices.isEmpty()) {
                return new PriceStatistics(0, 0, 0, 0, 0);
            }

            double[] priceArray = prices.stream()
                    .mapToDouble(PriceHistory::getPrice)
                    .toArray();

            double min = java.util.Arrays.stream(priceArray).min().orElse(0);
            double max = java.util.Arrays.stream(priceArray).max().orElse(0);
            double average = java.util.Arrays.stream(priceArray).average().orElse(0);
            double volatility = calculateVolatility(priceArray, average);

            return new PriceStatistics(min, max, average, volatility, prices.size());
        } catch (Exception e) {
            log.error("Error calculating price statistics: ", e);
            return new PriceStatistics(0, 0, 0, 0, 0);
        }
    }

    /**
     * Calculates standard deviation (volatility) of prices.
     *
     * @param prices Array of prices
     * @param average The average price
     * @return Standard deviation
     */
    private double calculateVolatility(double[] prices, double average) {
        if (prices.length < 2) return 0;
        double sumSquaredDiff = 0;
        for (double price : prices) {
            sumSquaredDiff += Math.pow(price - average, 2);
        }
        return Math.sqrt(sumSquaredDiff / prices.length);
    }

    /**
     * Inner class for price statistics.
     */
    public static class PriceStatistics {
        public double minPrice;
        public double maxPrice;
        public double averagePrice;
        public double volatility;
        public int sampleCount;

        public PriceStatistics(double minPrice, double maxPrice, double averagePrice, double volatility, int sampleCount) {
            this.minPrice = minPrice;
            this.maxPrice = maxPrice;
            this.averagePrice = averagePrice;
            this.volatility = volatility;
            this.sampleCount = sampleCount;
        }

        public double getMinPrice() { return minPrice; }
        public double getMaxPrice() { return maxPrice; }
        public double getAveragePrice() { return averagePrice; }
        public double getVolatility() { return volatility; }
        public int getSampleCount() { return sampleCount; }
    }
}
