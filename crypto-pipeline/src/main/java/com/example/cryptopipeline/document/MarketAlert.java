package com.example.cryptopipeline.document;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * MongoDB document model for market alerts (processed market data with anomaly detection results).
 * Stored in the 'market_alerts' collection.
 *
 * This document represents a record of processed cryptocurrency price data with anomaly flags,
 * enriched with LLM-generated market sentiment analysis for contextual insights.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "market_alerts")
public class MarketAlert {

    @Id
    private String id;

    @Field("symbol")
    @JsonProperty("symbol")
    private String symbol;

    @Field("price")
    @JsonProperty("price")
    private Double price;

    @Field("timestamp")
    @JsonProperty("timestamp")
    private Long timestamp;

    @Field("moving_average_30s")
    @JsonProperty("moving_average_30s")
    private Double movingAverage30s;

    @Field("percentage_change")
    @JsonProperty("percentage_change")
    private Double percentageChange;

    @Field("is_anomaly")
    @JsonProperty("isAnomaly")
    private Boolean isAnomaly;

    @Field("created_at")
    private Long createdAt;

    @Field("alert_severity")
    @JsonProperty("alert_severity")
    private String alertSeverity; // "NORMAL", "WARNING", "CRITICAL"

    @Field("market_sentiment")
    @JsonProperty("market_sentiment")
    private String marketSentiment; // LLM-generated market sentiment analysis

    @Field("llm_analysis_timestamp")
    private Long llmAnalysisTimestamp; // Timestamp of when LLM analysis was generated
}
