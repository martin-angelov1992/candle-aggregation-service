package com.multibank.candle.aggregation.kafka.listener;


import com.multibank.candle.aggregation.kafka.message.BidAskEvent;
import com.multibank.candle.aggregation.service.CandleAggregatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka Listener responsible for ingesting BidAskEvent messages from the market data topic.
 * * It assumes messages are serialized, likely using JSON (e.g., Spring's KafkaJsonSerializer/Deserializer),
 * and maps the payload directly to the BidAskEvent record.
 */
@Component
public class KafkaMarketDataListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaMarketDataListener.class);

    // The aggregation service where the processing logic resides
    private final CandleAggregatorService aggregationService;

    // A list of supported intervals, allowing the listener to fan out the event.
    // In a production system, this would be injected from configuration.
    private static final String[] SUPPORTED_INTERVALS = {"1s", "5s", "1m", "5m", "1h"};

    public KafkaMarketDataListener(CandleAggregatorService aggregationService) {
        this.aggregationService = aggregationService;
    }

    /**
     * Listens for messages on the 'market-data-events' topic.
     * The container factory specified in application.properties handles concurrency
     * (multiple listener threads) and deserialization.
     * * @param event The deserialized BidAskEvent record from Kafka.
     */
    @KafkaListener(
            topics = "${app.kafka.topic.market-data}",
            groupId = "${spring.kafka.consumer.group-id}",
            concurrency = "${app.kafka.concurrency:3}" // Allows multiple threads to process partitions
    )
    public void handleBidAskEvent(BidAskEvent event) {
        // Log the received event for observability (Non-Functional Requirement 5)
        log.info("Received event for {} at {}. Bid/Ask: {}/{}",
                event.symbol(), event.timestamp(), event.bid(), event.ask());

        // Process the event for ALL required intervals concurrently.
        // This ensures a single raw event updates all derived candle timeframes
        // (1s, 1m, 1h, etc.) efficiently.
        for (String interval : SUPPORTED_INTERVALS) {
            try {
                // The aggregation service handles the thread-safe OHLC update logic
                aggregationService.processEvent(event, interval);
            } catch (Exception e) {
                // Log and handle errors during aggregation, perhaps sending the event
                // to a Dead Letter Queue (DLQ) topic for later inspection.
                log.error("Failed to process event for {} and interval {}: {}",
                        event.symbol(), interval, e.getMessage(), e);
            }
        }
    }
}