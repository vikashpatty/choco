package com.example.cryptopipeline.controller;

import com.example.cryptopipeline.service.LlmMarketSentimentService;
import com.example.cryptopipeline.service.PriceHistoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for LLM-powered market sentiment analysis.
 * Provides endpoints to generate sentiment analysis and query price history.
 */
@Slf4j
@RestController
@RequestMapping("/api/sentiment")
public class MarketSentimentController {

    private final LlmMarketSentimentService llmMarketSentimentService;
    private final PriceHistoryService priceHistoryService;

    @Autowired
    public MarketSentimentController(
            LlmMarketSentimentService llmMarketSentimentService,
            PriceHistoryService priceHistoryService) {
        this.llmMarketSentimentService = llmMarketSentimentService;
        this.priceHistoryService = priceHistoryService;
    }

    /**
     * Generates market sentiment analysis for a specific cryptocurrency.
     * Uses LLM to analyze the last 10 price points and current market conditions.
     *
     * @param symbol The cryptocurrency symbol (e.g., "BTC/USD")
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average
     * @param percentageChange The percentage change from moving average
     * @return Market sentiment analysis as a single sentence
     */
    @PostMapping("/analyze")
    public ResponseEntity<?> generateSentiment(
            @RequestParam("symbol") String symbol,
            @RequestParam("currentPrice") Double currentPrice,
            @RequestParam("movingAverage") Double movingAverage,
            @RequestParam("percentageChange") Double percentageChange) {
        try {
            log.info("Generating sentiment for {} at price {}", symbol, currentPrice);
            String sentiment = llmMarketSentimentService.analyzeSentiment(symbol, currentPrice, movingAverage, percentageChange);
            
            Map<String, Object> response = new HashMap<>();
            response.put("symbol", symbol);
            response.put("currentPrice", currentPrice);
            response.put("movingAverage", movingAverage);
            response.put("percentageChange", percentageChange);
            response.put("sentiment", sentiment);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error generating sentiment: ", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    /**
     * Generates sentiment with custom analysis type.
     * Supports multiple analysis perspectives: technical, risk, momentum.
     *
     * @param symbol The cryptocurrency symbol
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average
     * @param percentageChange The percentage change
     * @param analysisType The type of analysis ("technical", "risk", "momentum")
     * @return Contextual market sentiment analysis
     */
    @PostMapping("/analyze/context")
    public ResponseEntity<?> generateContextualSentiment(
            @RequestParam("symbol") String symbol,
            @RequestParam("currentPrice") Double currentPrice,
            @RequestParam("movingAverage") Double movingAverage,
            @RequestParam("percentageChange") Double percentageChange,
            @RequestParam("analysisType") String analysisType) {
        try {
            log.info("Generating {} sentiment for {}", analysisType, symbol);
            String sentiment = llmMarketSentimentService.analyzeSentimentWithContext(
                    symbol, currentPrice, movingAverage, percentageChange, analysisType);
            
            Map<String, Object> response = new HashMap<>();
            response.put("symbol", symbol);
            response.put("analysisType", analysisType);
            response.put("sentiment", sentiment);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error generating contextual sentiment: ", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    /**
     * Retrieves price history and statistics for a symbol.
     * Useful for understanding recent price trends.
     *
     * @param symbol The cryptocurrency symbol
     * @param limit The number of recent prices to retrieve (default: 10)
     * @return Price history and statistics
     */
    @GetMapping("/price-history/{symbol}")
    public ResponseEntity<?> getPriceHistory(
            @PathVariable String symbol,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        try {
            log.info("Retrieving price history for {}", symbol);
            var priceHistory = priceHistoryService.getLastNPrices(symbol, limit);
            var statistics = priceHistoryService.calculateStatistics(symbol, limit);
            
            Map<String, Object> response = new HashMap<>();
            response.put("symbol", symbol);
            response.put("priceHistory", priceHistory);
            response.put("statistics", statistics);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving price history: ", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    /**
     * Gets price statistics for a symbol.
     * Includes min, max, average, and volatility calculations.
     *
     * @param symbol The cryptocurrency symbol
     * @param limit The number of prices to analyze (default: 10)
     * @return Price statistics
     */
    @GetMapping("/statistics/{symbol}")
    public ResponseEntity<?> getPriceStatistics(
            @PathVariable String symbol,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        try {
            log.info("Calculating statistics for {}", symbol);
            var statistics = priceHistoryService.calculateStatistics(symbol, limit);
            
            Map<String, Object> response = new HashMap<>();
            response.put("symbol", symbol);
            response.put("statistics", statistics);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error calculating statistics: ", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    /**
     * Cleanup endpoint to remove old price history records.
     * Should be called periodically via scheduled task.
     *
     * @return Number of records deleted
     */
    @PostMapping("/cleanup")
    public ResponseEntity<?> cleanupPriceHistory() {
        try {
            log.info("Cleaning up old price history");
            long deletedCount = priceHistoryService.cleanupOldPriceHistory();
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Cleanup completed");
            response.put("deletedCount", deletedCount);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error cleaning up price history: ", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }
}
