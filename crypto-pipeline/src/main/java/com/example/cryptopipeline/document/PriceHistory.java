package com.example.cryptopipeline.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * MongoDB document for storing historical price data.
 * Used to maintain a rolling window of recent prices for LLM sentiment analysis.
 * Stored in the 'price_history' collection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "price_history")
public class PriceHistory {

    @Id
    private String id;

    @Field("symbol")
    private String symbol;

    @Field("price")
    private Double price;

    @Field("timestamp")
    private Long timestamp;

    @Field("recorded_at")
    private Long recordedAt;

    @Field("is_anomaly")
    private Boolean isAnomaly;
}
