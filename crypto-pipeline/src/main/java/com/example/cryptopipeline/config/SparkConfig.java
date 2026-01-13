package com.example.cryptopipeline.config;

import org.apache.spark.sql.SparkSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spark configuration class for creating and managing SparkSession.
 * Configures Spark with optimizations for streaming and SQL operations.
 */
@Configuration
public class SparkConfig {

    /**
     * Creates a SparkSession bean with optimizations for streaming and SQL processing.
     * Configures:
     * - App name for Spark UI
     * - Shuffle partitions for distributed processing
     * - Adaptive query execution for performance
     *
     * @return Configured SparkSession
     */
    @Bean
    public SparkSession sparkSession() {
        return SparkSession
                .builder()
                .appName("crypto-pipeline-spark")
                .master("local[*]")  // Use all available cores; change to Spark cluster URL in production
                .config("spark.sql.shuffle.partitions", 4)
                .config("spark.sql.adaptive.enabled", "true")
                .config("spark.sql.adaptive.coalescePartitions.enabled", "true")
                .config("spark.streaming.kafka.maxRatePerPartition", 1000)
                .getOrCreate();
    }
}
