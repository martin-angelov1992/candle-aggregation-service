package com.multibank.candle.aggregation.rest;

import com.multibank.candle.aggregation.rest.dto.HistoryResponse;
import com.multibank.candle.aggregation.service.dto.Candle;
import com.multibank.candle.aggregation.service.CandleRetrievalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
public class HistoryController {

    private final CandleRetrievalService candleRetrievalService;

    public HistoryController(final CandleRetrievalService candleRetrievalService) {
        this.candleRetrievalService = candleRetrievalService;
    }

    /**
     * REST endpoint for historical candle data.
     * GET /history?symbol=BTC-USD&interval=1m&from=1620000000&to=1620000600
     */
    @GetMapping("/history")
    public ResponseEntity<HistoryResponse> getHistory(
            @RequestParam String symbol,
            @RequestParam String interval,
            @RequestParam long from, // UNIX seconds
            @RequestParam long to    // UNIX seconds
    ) {
        // 1. Retrieve data from the repository
        List<Candle> candles = candleRetrievalService.retrieveCandles(symbol, interval, from, to);

        // 2. Transform List<Candle> into the required column-oriented JSON structure
        HistoryResponse response = new HistoryResponse(
                "ok",
                candles.stream().map(Candle::time).collect(Collectors.toList()),
                candles.stream().map(Candle::open).collect(Collectors.toList()),
                candles.stream().map(Candle::high).collect(Collectors.toList()),
                candles.stream().map(Candle::low).collect(Collectors.toList()),
                candles.stream().map(Candle::close).collect(Collectors.toList()),
                candles.stream().map(Candle::volume).collect(Collectors.toList())
        );

        return ResponseEntity.ok(response);
    }
}