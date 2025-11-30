package com.multibank.candle.aggregation.service;

import com.multibank.candle.aggregation.data.repository.CandleRepository;
import com.multibank.candle.aggregation.service.dto.Candle;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CandleRetrievalService {
    private final CandleRepository repository;

    public CandleRetrievalService(CandleRepository repository) {
        this.repository = repository;
    }

    public List<Candle> retrieveCandles(String symbol,
                                        String interval,
                                        long from,
                                        long to) {
        return repository.findById_SymbolAndId_IntervalAndId_TimeGreaterThanEqualAndId_TimeLessThanEqualOrderById_TimeAsc(
                symbol, interval, from, to).stream()
                .map(c -> new Candle(c.getTime(), c.getOpen(), c.getHigh(), c.getLow(), c.getClose(),
                        c.getVolume()))
                .toList();
    }
}
