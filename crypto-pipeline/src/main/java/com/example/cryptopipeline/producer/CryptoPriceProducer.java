package com.example.cryptopipeline.producer;

import com.example.cryptopipeline.model.CryptoPrice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Kafka Producer for publishing cryptocurrency price data.
 * Simulates fetching live crypto prices at fixed intervals and sends them to Kafka topic.
 *
 * This component uses Spring's @Scheduled annotation to run a task every 2 seconds
 * that publishes simulated crypto price data to the 'market-data' Kafka topic.
 */
@Slf4j
@Component
public class CryptoPriceProducer {

    private static final String TOPIC_NAME = "market-data";
    private static final String[] SYMBOLS = {"BTC/USD", "ETH/USD", "XRP/USD", "LTC/USD", "ADA/USD"};

    private final KafkaTemplate<String, CryptoPrice> kafkaTemplate;
    private final Random random = new Random();

    @Autowired
    public CryptoPriceProducer(KafkaTemplate<String, CryptoPrice> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Scheduled task that runs every 2 seconds (2000 milliseconds).
     * Simulates fetching live crypto prices and sends them to Kafka.
     *
     * The method:
     * 1. Selects a random cryptocurrency symbol
     * 2. Generates a simulated price with minor fluctuations
     * 3. Creates a CryptoPrice object with current timestamp
     * 4. Publishes the message to the 'market-data' Kafka topic
     *
     * Execution is logged for monitoring purposes.
     */
    @Scheduled(fixedRate = 2000)
    public void publishCryptoPrice() {
        try {
            // Select a random symbol from the list
            String symbol = SYMBOLS[random.nextInt(SYMBOLS.length)];

            // Simulate fetching live price with minor fluctuations
            Double price = generateSimulatedPrice(symbol);

            // Create CryptoPrice object with current timestamp
            CryptoPrice cryptoPrice = CryptoPrice.builder()
                    .symbol(symbol)
                    .price(price)
                    .timestamp(System.currentTimeMillis())
                    .build();

            // Build and send message to Kafka topic
            Message<CryptoPrice> message = MessageBuilder
                    .withPayload(cryptoPrice)
                    .setHeader(KafkaHeaders.TOPIC, TOPIC_NAME)
                    .setHeader(KafkaHeaders.MESSAGE_KEY, symbol)
                    .build();

            kafkaTemplate.send(message);

            log.info("Published crypto price: {} = ${} at {}", 
                     cryptoPrice.getSymbol(), 
                     cryptoPrice.getPrice(), 
                     cryptoPrice.getTimestamp());

        } catch (Exception e) {
            log.error("Error publishing crypto price: ", e);
        }
    }

    /**
     * Simulates fetching live cryptocurrency prices.
     * In a real application, this would call an external API like CoinGecko or Binance.
     *
     * @param symbol The cryptocurrency symbol (e.g., BTC/USD)
     * @return A simulated price with minor random fluctuations
     */
    private Double generateSimulatedPrice(String symbol) {
        // Base prices for different cryptocurrencies
        double basePrice = switch (symbol) {
            case "BTC/USD" -> 45000 + (random.nextDouble() * 1000);
            case "ETH/USD" -> 2500 + (random.nextDouble() * 200);
            case "XRP/USD" -> 2.5 + (random.nextDouble() * 0.5);
            case "LTC/USD" -> 600 + (random.nextDouble() * 50);
            case "ADA/USD" -> 0.8 + (random.nextDouble() * 0.2);
            default -> 100 + (random.nextDouble() * 50);
        };

        return Math.round(basePrice * 100.0) / 100.0;
    }
}
