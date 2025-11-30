package com.multibank.candle.aggregation.kafka.message;

public record BidAskEvent(
        String symbol,
        double bid,
        double ask,
        long timestamp // UNIX seconds
) {}