package com.example.cryptopipeline.service;

import com.example.cryptopipeline.document.PriceHistory;
import com.example.cryptopipeline.repository.PriceHistoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.chat.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.openai.OpenAiChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for generating market sentiment analysis using Spring AI and LLM (OpenAI GPT-4).
 * Analyzes historical price data to provide contextual insights when anomalies are detected.
 */
@Slf4j
@Service
public class LlmMarketSentimentService {

    private final OpenAiChatClient chatClient;
    private final PriceHistoryRepository priceHistoryRepository;

    private static final int PRICE_HISTORY_WINDOW = 10; // Last 10 price points
    private static final String SENTIMENT_ANALYSIS_TEMPLATE =
            """
            Analyze the following cryptocurrency price data for {symbol} and provide a brief market sentiment analysis in ONE sentence.
            
            Recent Price History (last {count} data points):
            {priceHistory}
            
            Current Price: ${currentPrice}
            30-Second Moving Average: ${movingAverage}
            Percentage Change: {percentageChange}%
            
            Based on this data, provide a concise one-sentence market sentiment analysis that captures:
            - Direction of trend (up, down, or sideways)
            - Volatility level (stable, moderate, or high)
            - Potential market direction
            
            Respond with ONLY the one-sentence sentiment analysis, nothing else.
            """;

    @Autowired
    public LlmMarketSentimentService(
            OpenAiChatClient chatClient,
            PriceHistoryRepository priceHistoryRepository) {
        this.chatClient = chatClient;
        this.priceHistoryRepository = priceHistoryRepository;
    }

    /**
     * Generates market sentiment analysis using LLM based on historical price data.
     * Called when an anomaly is detected to provide contextual market analysis.
     *
     * @param symbol The cryptocurrency symbol (e.g., "BTC/USD")
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average
     * @param percentageChange The percentage change from moving average
     * @return Market sentiment analysis as a single sentence
     */
    public String analyzeSentiment(String symbol, Double currentPrice, Double movingAverage, Double percentageChange) {
        try {
            log.info("Generating market sentiment for {} at price {}", symbol, currentPrice);

            // Retrieve last N price points for context
            List<PriceHistory> priceHistory = priceHistoryRepository.findLastNPricesBySymbol(symbol, PRICE_HISTORY_WINDOW);

            if (priceHistory.isEmpty()) {
                log.warn("No price history available for symbol: {}", symbol);
                return "Insufficient historical data for sentiment analysis.";
            }

            // Format price history for LLM
            String formattedPriceHistory = formatPriceHistory(priceHistory);

            // Create prompt with dynamic values
            PromptTemplate promptTemplate = new PromptTemplate(SENTIMENT_ANALYSIS_TEMPLATE);
            Map<String, Object> variables = new HashMap<>();
            variables.put("symbol", symbol);
            variables.put("count", priceHistory.size());
            variables.put("priceHistory", formattedPriceHistory);
            variables.put("currentPrice", String.format("%.2f", currentPrice));
            variables.put("movingAverage", String.format("%.2f", movingAverage));
            variables.put("percentageChange", String.format("%.4f", percentageChange * 100));

            Prompt prompt = promptTemplate.create(variables);

            // Call LLM to get sentiment analysis
            ChatResponse response = chatClient.call(prompt);
            String sentiment = response.getResult().getOutput().getContent().trim();

            log.info("Generated sentiment for {}: {}", symbol, sentiment);
            return sentiment;

        } catch (Exception e) {
            log.error("Error generating market sentiment for {}: ", symbol, e);
            return "Error analyzing market sentiment: " + e.getMessage();
        }
    }

    /**
     * Formats price history data for LLM consumption.
     * Creates a readable string representation of recent prices.
     *
     * @param priceHistory List of PriceHistory objects
     * @return Formatted price history string
     */
    private String formatPriceHistory(List<PriceHistory> priceHistory) {
        // Reverse to show chronological order (oldest to newest)
        return priceHistory.stream()
                .sorted((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()))
                .map(ph -> String.format("Price: $%.2f (ts: %d)", ph.getPrice(), ph.getTimestamp()))
                .collect(Collectors.joining("\n"));
    }

    /**
     * Advanced sentiment analysis with custom system message.
     * Useful for different analysis perspectives (technical, fundamental, etc.)
     *
     * @param symbol The cryptocurrency symbol
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average
     * @param percentageChange The percentage change
     * @param analysisType The type of analysis ("technical", "fundamental", "risk", etc.)
     * @return Market sentiment analysis
     */
    public String analyzeSentimentWithContext(
            String symbol,
            Double currentPrice,
            Double movingAverage,
            Double percentageChange,
            String analysisType) {
        try {
            List<PriceHistory> priceHistory = priceHistoryRepository.findLastNPricesBySymbol(symbol, PRICE_HISTORY_WINDOW);

            if (priceHistory.isEmpty()) {
                return "Insufficient historical data for sentiment analysis.";
            }

            String formattedPriceHistory = formatPriceHistory(priceHistory);

            // Custom prompt based on analysis type
            String customPrompt = buildCustomPrompt(analysisType, symbol, currentPrice, movingAverage, percentageChange, formattedPriceHistory);

            Prompt prompt = new Prompt(customPrompt);
            ChatResponse response = chatClient.call(prompt);

            return response.getResult().getOutput().getContent().trim();

        } catch (Exception e) {
            log.error("Error in advanced sentiment analysis for {}: ", symbol, e);
            return "Error performing advanced analysis: " + e.getMessage();
        }
    }

    /**
     * Builds custom prompt based on analysis type.
     *
     * @param analysisType The type of analysis
     * @param symbol The symbol
     * @param currentPrice The current price
     * @param movingAverage The moving average
     * @param percentageChange The percentage change
     * @param priceHistory The formatted price history
     * @return Custom prompt string
     */
    private String buildCustomPrompt(String analysisType, String symbol, Double currentPrice,
                                    Double movingAverage, Double percentageChange, String priceHistory) {
        return switch (analysisType.toLowerCase()) {
            case "technical" -> String.format("""
                    As a technical analyst, analyze %s's price action. Price: $%.2f, MA: $%.2f, Change: %.2f%%
                    Recent prices: %s
                    Provide one-sentence technical assessment.""",
                    symbol, currentPrice, movingAverage, percentageChange * 100, priceHistory);

            case "risk" -> String.format("""
                    Assess the risk level for %s. Current volatility indicators from prices: %s
                    Provide one-sentence risk assessment.""",
                    symbol, priceHistory);

            case "momentum" -> String.format("""
                    Analyze momentum for %s. Price trend: $%.2f with MA $%.2f (change: %.2f%%)
                    Recent movement: %s
                    Provide one-sentence momentum assessment.""",
                    symbol, currentPrice, movingAverage, percentageChange * 100, priceHistory);

            default -> String.format("""
                    General analysis for %s: Price $%.2f, Average $%.2f, Change %.2f%%
                    History: %s
                    One-sentence assessment.""",
                    symbol, currentPrice, movingAverage, percentageChange * 100, priceHistory);
        };
    }

    /**
     * Batch sentiment analysis for multiple anomalies.
     * Useful for analyzing multiple anomalies detected in a batch.
     *
     * @param anomalies Map of symbol to price data
     * @return Map of symbol to sentiment analysis
     */
    public Map<String, String> analyzeBatchSentiments(Map<String, AnomalyData> anomalies) {
        return anomalies.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> analyzeSentiment(
                                entry.getKey(),
                                entry.getValue().currentPrice,
                                entry.getValue().movingAverage,
                                entry.getValue().percentageChange)
                ));
    }

    /**
     * Data class for batch sentiment analysis.
     */
    public static class AnomalyData {
        public Double currentPrice;
        public Double movingAverage;
        public Double percentageChange;

        public AnomalyData(Double currentPrice, Double movingAverage, Double percentageChange) {
            this.currentPrice = currentPrice;
            this.movingAverage = movingAverage;
            this.percentageChange = percentageChange;
        }
    }
}
