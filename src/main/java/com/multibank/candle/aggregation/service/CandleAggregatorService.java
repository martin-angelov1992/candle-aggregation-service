package com.multibank.candle.aggregation.service;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.multibank.candle.aggregation.data.entity.CandleEntity;
import com.multibank.candle.aggregation.data.repository.CandleRepository;
import com.multibank.candle.aggregation.kafka.message.BidAskEvent;
import com.multibank.candle.aggregation.service.dto.Candle;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class CandleAggregatorService {

    private static final Logger log = LoggerFactory.getLogger(CandleAggregatorService.class);

    // Stores the *in-progress* candle for each unique stream (Key: Symbol, Interval)
    // AtomicReference is used to ensure thread-safe swapping of the Candle object
    private final ConcurrentHashMap<CandleKey, AtomicReference<Candle>> currentCandles = new ConcurrentHashMap<>();

    private final CandleRepository repository;

    public CandleAggregatorService(CandleRepository repository) {
        this.repository = repository;
    }

    // Converts the application-layer Candle record to the persistence-layer CandleEntity
    private CandleEntity toEntity(String symbol, String interval, Candle candle) {
        return new CandleEntity(
                symbol,
                interval,
                candle.time(),
                candle.open(),
                candle.high(),
                candle.low(),
                candle.close(),
                candle.volume()
        );
    }

    // Public entry point for all incoming events
    public void processEvent(BidAskEvent event, String interval) {
        // Calculate the mid-price as the trading price
        double price = (event.bid() + event.ask()) / 2.0;

        long alignedTime = getCandleStartTime(event.timestamp(), interval);
        CandleKey key = new CandleKey(event.symbol(), interval);

        // Get the AtomicReference for the specific Candle stream
        AtomicReference<Candle> currentRef = currentCandles.computeIfAbsent(
                key,
                k -> {
                    // Initialize a new candle with the current price and volume 1
                    Candle newCandle = new Candle(alignedTime, price, price, price, price, 1);
                    // log.debug("Starting new candle for {}/{} at {}", key.symbol(), key.interval(), alignedTime);
                    return new AtomicReference<>(newCandle);
                }
        );

        // Loop to safely update the candle using Compare-and-Swap (CAS)
        while (true) {
            Candle oldCandle = currentRef.get();
            Candle newCandle;

            if (alignedTime > oldCandle.time()) {
                // 1. Time for a new candle! Finalize the old one and start new.

                // Finalize, map to entity, and save the completed candle (persistence operation)
                CandleEntity completedCandle = toEntity(key.symbol(), key.interval(), oldCandle);
                repository.save(completedCandle);

                log.info("FINALIZED Candle: {}/{}/{} O:{} H:{} L:{} C:{} V:{}",
                        key.symbol(), key.interval(), oldCandle.time(),
                        oldCandle.open(), oldCandle.high(), oldCandle.low(), oldCandle.close(), oldCandle.volume());

                // Start a new candle
                newCandle = new Candle(alignedTime, price, price, price, price, 1);
            } else if (alignedTime == oldCandle.time()) {
                // 2. Update the existing candle
                newCandle = new Candle(
                        oldCandle.time(),
                        oldCandle.open(),
                        Math.max(oldCandle.high(), price), // Update High
                        Math.min(oldCandle.low(), price),  // Update Low
                        price,                             // Update Close
                        oldCandle.volume() + 1             // Increment Volume
                );
            } else {
                // Event is late. Log and discard.
                log.warn("Late event for {}/{} at {}. Expected time >= {}",
                        key.symbol(), key.interval(), event.timestamp(), oldCandle.time());
                return;
            }

            // Atomically replace the old candle with the new one. If another thread
            // modified it, the loop restarts (CAS operation).
            if (currentRef.compareAndSet(oldCandle, newCandle)) {
                break;
            }
        }
    }

    /**
     * Converts a simple string interval (e.g., "1m", "5s") into seconds.
     * @param interval The interval string.
     * @return Duration in seconds.
     */
    public static long getDurationInSeconds(String interval) {
        String unit = interval.substring(interval.length() - 1);
        int value = Integer.parseInt(interval.substring(0, interval.length() - 1));
        return switch (unit) {
            case "s" -> value;
            case "m" -> value * 60L;
            case "h" -> value * 60L * 60L;
            default -> throw new IllegalArgumentException("Unsupported interval: " + interval);
        };
    }

    /**
     * Aligns a timestamp to the start time of the given interval.
     * @param timestamp The event timestamp (UNIX seconds).
     * @param interval The interval string.
     * @return The aligned candle start time (UNIX seconds).
     */
    public static long getCandleStartTime(long timestamp, String interval) {
        long duration = getDurationInSeconds(interval);
        return (timestamp / duration) * duration;
    }
}