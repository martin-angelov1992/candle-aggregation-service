package com.multibank.candle.aggregation.data.repository;

import com.multibank.candle.aggregation.data.entity.CandleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * Spring Data JPA Repository for managing CandleEntity persistence.
 * * It extends JpaRepository, using the entity (CandleEntity) and its
 * composite ID type (CandleEntity.CandleId) as the type arguments.
 */
@Repository
public interface CandleRepository extends JpaRepository<CandleEntity, CandleEntity.CandleId> {

    /**
     * Retrieves historical candles for a specific symbol and interval within a time range.
     * * FIX: Using qualified paths (Id_Symbol, Id_Interval, Id_Time) to access fields
     * nested within the @EmbeddedId to resolve the PathElementException.
     * * @param symbol The trading instrument symbol (e.g., BTC-USD).
     * @param interval The candle timeframe (e.g., "1m").
     * @param from Start time (UNIX seconds, inclusive).
     * @param to End time (UNIX seconds, inclusive).
     * @return A list of matching CandleEntity objects, ordered by time ascending.
     */
    List<CandleEntity> findById_SymbolAndId_IntervalAndId_TimeGreaterThanEqualAndId_TimeLessThanEqualOrderById_TimeAsc(
            String symbol,
            String interval,
            long from,
            long to
    );
}