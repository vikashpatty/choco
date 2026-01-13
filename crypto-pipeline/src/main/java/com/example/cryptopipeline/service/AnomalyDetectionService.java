package com.example.cryptopipeline.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.streaming.StreamingQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static org.apache.spark.sql.functions.*;

/**
 * Spark Streaming service for consuming crypto market data from Kafka and performing
 * real-time anomaly detection.
 *
 * Functionality:
 * 1. Reads market data from 'market-data' Kafka topic
 * 2. Applies watermark for handling late-arriving data
 * 3. Calculates 30-second moving average of price per symbol
 * 4. Detects anomalies when price drops > 5% compared to moving average
 * 5. Outputs enriched DataFrame with 'isAnomaly' boolean flag
 *
 * The service uses Spark Structured Streaming for low-latency, fault-tolerant processing.
 */
@Slf4j
@Service
public class AnomalyDetectionService {

    private final SparkSession sparkSession;
    private final MongoMarketAlertService mongoMarketAlertService;
    private final LlmMarketSentimentService llmMarketSentimentService;
    private final PriceHistoryService priceHistoryService;
    private StreamingQuery anomalyDetectionQuery;

    @Value("${spring.data.mongodb.database:crypto-pipeline}")
    private String mongoDbName;

    @Value("${spark.mongodb.output.uri:mongodb://localhost:27017}")
    private String mongoUri;

    @Value("${app.llm.enabled:true}")
    private boolean llmEnabled;

    private static final String KAFKA_TOPIC = "market-data";
    private static final String KAFKA_BOOTSTRAP_SERVERS = "localhost:9092";
    private static final String MONGO_COLLECTION = "market_alerts";
    private static final String WINDOW_DURATION = "30 seconds";
    private static final String WATERMARK_DURATION = "10 seconds";
    private static final double ANOMALY_THRESHOLD = 0.05; // 5%

    @Autowired
    public AnomalyDetectionService(
            SparkSession sparkSession,
            MongoMarketAlertService mongoMarketAlertService,
            LlmMarketSentimentService llmMarketSentimentService,
            PriceHistoryService priceHistoryService) {
        this.sparkSession = sparkSession;
        this.mongoMarketAlertService = mongoMarketAlertService;
        this.llmMarketSentimentService = llmMarketSentimentService;
        this.priceHistoryService = priceHistoryService;
    }

    /**
     * Starts the anomaly detection streaming job.
     * Reads from Kafka, applies transformations, detects anomalies, and writes to MongoDB.
     *
     * In production, this can be triggered at application startup or via an endpoint.
     * The method runs asynchronously and can be managed via the StreamingQuery object.
     * 
     * Data pipeline:
     * 1. Read from 'market-data' Kafka topic
     * 2. Parse JSON market data
     * 3. Apply watermark for handling late-arriving data
     * 4. Calculate 30-second moving average per symbol
     * 5. Detect anomalies (price drop > 5% vs moving average)
     * 6. Write results to MongoDB 'market_alerts' collection
     * 7. Also write to console for real-time debugging
     */
    public void startAnomalyDetection() {
        try {
            log.info("Starting anomaly detection service...");

            // Read from Kafka topic
            Dataset<Row> kafkaData = sparkSession
                    .readStream()
                    .format("kafka")
                    .option("kafka.bootstrap.servers", KAFKA_BOOTSTRAP_SERVERS)
                    .option("subscribe", KAFKA_TOPIC)
                    .option("startingOffsets", "latest")
                    .load();

            // Parse JSON from Kafka message value
            Dataset<Row> parsedData = kafkaData
                    .selectExpr("CAST(value AS STRING) as jsonString", "timestamp")
                    .select(
                            from_json(col("jsonString"),
                                    "symbol STRING, price DOUBLE, timestamp LONG")
                                    .alias("data"),
                            col("timestamp").alias("kafka_timestamp")
                    )
                    .select("data.symbol", "data.price", "data.timestamp")
                    .withColumn("event_timestamp", col("timestamp"));

            // Apply watermark for handling late-arriving data
            Dataset<Row> watermarkedData = parsedData
                    .withWatermark("event_timestamp", WATERMARK_DURATION);

            // Calculate 30-second moving average per symbol using window function
            Dataset<Row> withMovingAverage = watermarkedData
                    .withColumn(
                            "moving_avg",
                            avg("price")
                                    .over(org.apache.spark.sql.expressions.Window
                                            .partitionBy("symbol")
                                            .orderBy("event_timestamp")
                                            .rangeBetween(
                                                    -30 * 1000, // 30 seconds in milliseconds
                                                    0
                                            )
                                    )
                    );

            // Calculate percentage change and detect anomalies
            Dataset<Row> withAnomalyDetection = withMovingAverage
                    .withColumn(
                            "percentage_change",
                            (col("price") - col("moving_avg")) / col("moving_avg")
                    )
                    .withColumn(
                            "isAnomaly",
                            col("percentage_change") < lit(-ANOMALY_THRESHOLD)
                    )
                    .select(
                            col("symbol"),
                            col("price"),
                            col("timestamp"),
                            col("moving_avg").alias("moving_average_30s"),
                            col("percentage_change"),
                            col("isAnomaly")
                    );

            // Write results to MongoDB using foreachBatch for reliable writes
            anomalyDetectionQuery = withAnomalyDetection
                    .writeStream()
                    .foreachBatch((batchDF, batchId) -> {
                        try {
                            long batchCount = batchDF.count();
                            log.info("Processing batch {} with {} records", batchId, batchCount);

                            // Collect rows for processing
                            java.util.List<org.apache.spark.sql.Row> rows = batchDF.collectAsList();

                            // Process each record: save to MongoDB and generate sentiment for anomalies
                            java.util.List<com.example.cryptopipeline.document.MarketAlert> alertsWithSentiment = new java.util.ArrayList<>();

                            for (org.apache.spark.sql.Row row : rows) {
                                String symbol = row.getString(row.fieldIndex("symbol"));
                                Double price = row.getDouble(row.fieldIndex("price"));
                                Long timestamp = row.getLong(row.fieldIndex("timestamp"));
                                Double movingAverage = row.getDouble(row.fieldIndex("moving_average_30s"));
                                Double percentageChange = row.getDouble(row.fieldIndex("percentage_change"));
                                Boolean isAnomaly = row.getBoolean(row.fieldIndex("isAnomaly"));

                                // Record price in history for future LLM analysis
                                priceHistoryService.recordPrice(symbol, price, timestamp, isAnomaly);

                                // Convert row to MarketAlert
                                com.example.cryptopipeline.document.MarketAlert alert = 
                                    mongoMarketAlertService.convertRowToMarketAlert(row);

                                // Generate LLM market sentiment if anomaly detected and LLM is enabled
                                if (isAnomaly && llmEnabled) {
                                    try {
                                        String sentiment = llmMarketSentimentService.analyzeSentiment(
                                                symbol, price, movingAverage, percentageChange);
                                        alert.setMarketSentiment(sentiment);
                                        alert.setLlmAnalysisTimestamp(System.currentTimeMillis());
                                        log.info("Generated sentiment for anomaly {}: {}", symbol, sentiment);
                                    } catch (Exception e) {
                                        log.warn("Failed to generate LLM sentiment for {}: {}", symbol, e.getMessage());
                                        alert.setMarketSentiment("LLM analysis failed: " + e.getMessage());
                                    }
                                }

                                alertsWithSentiment.add(alert);
                            }

                            // Save all alerts (with or without sentiment) to MongoDB
                            mongoMarketAlertService.saveMarketAlertsBatch(alertsWithSentiment);

                        } catch (Exception e) {
                            log.error("Error writing batch {} to MongoDB: ", batchId, e);
                        }
                    })
                    .option("checkpointLocation", "/tmp/spark-anomaly-checkpoint-mongo")
                    .start();

            // Also write to console for real-time monitoring
            withAnomalyDetection
                    .writeStream()
                    .format("console")
                    .option("checkpointLocation", "/tmp/spark-anomaly-checkpoint-console")
                    .option("numRows", 20)
                    .option("truncate", false)
                    .outputMode("append")
                    .start();

            log.info("Anomaly detection streaming job started successfully. Writing to MongoDB collection: {}.{}",
                     mongoDbName, MONGO_COLLECTION);

            // Await termination (keep the stream running)
            anomalyDetectionQuery.awaitTermination();

        } catch (Exception e) {
            log.error("Error starting anomaly detection service: ", e);
            throw new RuntimeException("Failed to start anomaly detection", e);
        }
    }

    /**
     * Stops the anomaly detection streaming job gracefully.
     */
    public void stopAnomalyDetection() {
        try {
            if (anomalyDetectionQuery != null && anomalyDetectionQuery.isActive()) {
                anomalyDetectionQuery.stop();
                log.info("Anomaly detection streaming job stopped");
            }
        } catch (Exception e) {
            log.error("Error stopping anomaly detection service: ", e);
        }
    }

    /**
     * Returns the current status of the streaming query.
     *
     * @return StreamingQuery object containing status information
     */
    public StreamingQuery getStreamingQuery() {
        return anomalyDetectionQuery;
    }

    /**
     * Processes a micro-batch of data with anomaly detection logic.
     * This method can be used for batch processing or testing purposes.
     *
     * @param batchData Dataset containing a batch of crypto price records
     * @return Dataset with anomaly detection results (includes isAnomaly flag)
     */
    public Dataset<Row> processBatch(Dataset<Row> batchData) {
        // Calculate moving average (30-second window per symbol)
        Dataset<Row> withMovingAverage = batchData
                .groupBy(window(col("timestamp"), "30 seconds"), col("symbol"))
                .agg(avg("price").alias("moving_average"))
                .select(
                        col("symbol"),
                        col("moving_average"),
                        col("window.start").alias("window_start")
                );

        // Join original data with moving average
        Dataset<Row> joined = batchData.join(
                withMovingAverage,
                batchData.col("symbol").equalTo(withMovingAverage.col("symbol"))
                        .and(col("timestamp").geq(withMovingAverage.col("window_start"))),
                "left"
        );

        // Detect anomalies
        Dataset<Row> withAnomalies = joined
                .withColumn(
                        "percentage_change",
                        (col("price") - col("moving_average")) / col("moving_average")
                )
                .withColumn(
                        "isAnomaly",
                        col("percentage_change") < lit(-ANOMALY_THRESHOLD)
                )
                .select(
                        col("symbol"),
                        col("price"),
                        col("timestamp"),
                        col("moving_average"),
                        col("percentage_change"),
                        col("isAnomaly")
                );

        return withAnomalies;
    }
}
