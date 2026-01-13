package com.example.cryptopipeline.service;

/**
 * Utility class for anomaly detection calculations.
 * Provides methods to detect price anomalies based on statistical thresholds.
 */
public class AnomalyDetectionUtil {

    private static final double ANOMALY_THRESHOLD = 0.05; // 5% threshold

    /**
     * Detects if current price is an anomaly based on the moving average.
     * An anomaly is flagged when the current price drops by more than 5%
     * compared to the 30-second moving average.
     *
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average price
     * @return true if anomaly detected, false otherwise
     */
    public static boolean isAnomalyDetected(Double currentPrice, Double movingAverage) {
        if (currentPrice == null || movingAverage == null || movingAverage == 0) {
            return false;
        }

        // Calculate percentage change: (current - average) / average
        double percentageChange = (currentPrice - movingAverage) / movingAverage;

        // Flag as anomaly if price drops more than 5% (i.e., < -5%)
        return percentageChange < -ANOMALY_THRESHOLD;
    }

    /**
     * Calculates the percentage change between current price and moving average.
     *
     * @param currentPrice The current price
     * @param movingAverage The 30-second moving average price
     * @return Percentage change (e.g., -0.05 for -5%)
     */
    public static double calculatePercentageChange(Double currentPrice, Double movingAverage) {
        if (currentPrice == null || movingAverage == null || movingAverage == 0) {
            return 0.0;
        }
        return (currentPrice - movingAverage) / movingAverage;
    }

    /**
     * Returns the anomaly threshold used for detection.
     *
     * @return Anomaly threshold (default: 0.05 or 5%)
     */
    public static double getAnomalyThreshold() {
        return ANOMALY_THRESHOLD;
    }
}
