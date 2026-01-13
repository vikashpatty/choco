package com.example.cryptopipeline.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * MongoDB configuration class for Spring Data MongoDB and Spark-to-MongoDB operations.
 * Configures MongoClient and MongoTemplate beans for database operations.
 */
@Slf4j
@Configuration
@EnableMongoRepositories(basePackages = "com.example.cryptopipeline.repository")
public class MongoConfig {

    @Value("${spring.data.mongodb.uri:mongodb://localhost:27017/crypto-pipeline}")
    private String mongoUri;

    @Value("${spring.data.mongodb.database:crypto-pipeline}")
    private String databaseName;

    /**
     * Creates a MongoClient bean for MongoDB connection.
     * Uses MongoDB URI from application.properties or defaults to local instance.
     *
     * @return Configured MongoClient
     */
    @Bean
    public MongoClient mongoClient() {
        log.info("Creating MongoClient with URI: {}", mongoUri);
        return MongoClients.create(mongoUri);
    }

    /**
     * Creates a MongoTemplate bean for Spring Data MongoDB operations.
     * Used for save, find, update, and delete operations on MongoDB collections.
     *
     * @param mongoClient The MongoClient bean
     * @return Configured MongoTemplate
     */
    @Bean
    public MongoTemplate mongoTemplate(MongoClient mongoClient) {
        log.info("Creating MongoTemplate for database: {}", databaseName);
        return new MongoTemplate(mongoClient, databaseName);
    }

    /**
     * Returns the MongoDB database name for Spark-to-MongoDB operations.
     * Used by Mongo-Spark connector to determine target database.
     *
     * @return Database name
     */
    @Bean
    public String mongoDbName() {
        return databaseName;
    }

    /**
     * Returns the MongoDB URI for Spark connector configuration.
     * Used when configuring Spark DataFrame writes to MongoDB.
     *
     * @return MongoDB connection URI
     */
    @Bean
    public String mongoConnectionUri() {
        return mongoUri;
    }
}
