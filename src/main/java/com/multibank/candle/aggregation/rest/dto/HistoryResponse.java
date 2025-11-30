package com.multibank.candle.aggregation.rest.dto;

import java.util.List;

public record HistoryResponse(
        String s,
        List<Long> t, // Time
        List<Double> o, // Open
        List<Double> h, // High
        List<Double> l, // Low
        List<Double> c, // Close
        List<Long> v // Volume
) {}