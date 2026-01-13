package com.example.cryptopipeline.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Model class representing a cryptocurrency price data point.
 * This class is serialized to JSON and sent via Kafka.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CryptoPrice {

    @JsonProperty("symbol")
    private String symbol;

    @JsonProperty("price")
    private Double price;

    @JsonProperty("timestamp")
    private Long timestamp;
}
