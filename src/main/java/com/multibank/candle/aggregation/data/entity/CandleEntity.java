package com.multibank.candle.aggregation.data.entity;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a completed candlestick (OHLCV) entry for persistence.
 * Uses an EmbeddedId (composite primary key) combining symbol, interval, and time.
 */
@Entity
@Table(name = "candles")
public class CandleEntity {

    // --- Embedded Composite Primary Key ---
    @EmbeddedId
    private CandleId id;

    // --- Data Fields (Non-Key) ---
    private double open;
    private double high;
    private double low;
    private double close;
    private long volume; // Synthetic tick count or trade volume

    public CandleEntity() {
    }

    // Constructor used by the CandleAggregatorService to save a new candle
    public CandleEntity(String symbol, String interval, long time, double open, double high, double low, double close,
                        long volume) {
        this.id = new CandleId(symbol, interval, time);
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
    }

    // --- Getters and Setters (Important for JPA) ---
    public CandleId getId() { return id; }
    public void setId(CandleId id) { this.id = id; }

    // Helper getters to expose key components easily
    public String getSymbol() { return this.id.symbol; }
    public String getInterval() { return this.id.interval; }
    public long getTime() { return this.id.time; }

    public double getOpen() { return open; }
    public void setOpen(double open) { this.open = open; }
    public double getHigh() { return high; }
    public void setHigh(double high) { this.high = high; }
    public double getLow() { return low; }
    public void setLow(double low) { this.low = low; }
    public double getClose() { return close; }
    public void setClose(double close) { this.close = close; }
    public long getVolume() { return volume; }
    public void setVolume(long volume) { this.volume = volume; }

    /**
     * The composite primary key class embedded into the CandleEntity.
     */
    @Embeddable
    public static class CandleId implements Serializable {

        // These fields are the composite key components
        private String symbol;

        @Column(name = "candle_interval")
        private String interval;

        private long time; // Candle start time (UNIX seconds)

        public CandleId() {}

        public CandleId(String symbol, String interval, long time) {
            this.symbol = symbol;
            this.interval = interval;
            this.time = time;
        }

        // --- Getters/Setters (Required by JPA) ---
        public String getSymbol() { return symbol; }
        public void setSymbol(String symbol) { this.symbol = symbol; }
        public String getInterval() { return interval; }
        public void setInterval(String interval) { this.interval = interval; }
        public long getTime() { return time; }
        public void setTime(long time) { this.time = time; }


        // --- Required equals and hashCode implementation for composite key ---
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            CandleId candleId = (CandleId) o;
            return time == candleId.time && Objects.equals(symbol, candleId.symbol) && Objects.equals(interval, candleId.interval);
        }

        @Override
        public int hashCode() {
            return Objects.hash(symbol, interval, time);
        }
    }
}