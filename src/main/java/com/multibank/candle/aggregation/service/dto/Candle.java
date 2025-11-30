package com.multibank.candle.aggregation.service.dto;

public record Candle(
        long time,
        double open,
        double high,
        double low,
        double close,
        long volume
) {}