package com.multibank.candle.aggregation.service;

public record CandleKey(
        String symbol,
        String interval // e.g., "1m", "5m"
) {}