package com.monitoring.core.collector;

import com.monitoring.core.model.Metric;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Repositorio reactivo para operaciones con métricas
 */
@Repository
public interface MetricRepository extends ReactiveCrudRepository<Metric, Long> {
    
    /**
     * Encuentra métricas por nombre en un rango de tiempo
     */
    @Query("SELECT * FROM metrics WHERE name = :name AND timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    Flux<Metric> findByNameAndTimestampBetween(
        @Param("name") String name, 
        @Param("start") Instant start, 
        @Param("end") Instant end
    );
    
    /**
     * Encuentra métricas por source en un rango de tiempo
     */
    @Query("SELECT * FROM metrics WHERE source = :source AND timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    Flux<Metric> findBySourceAndTimestampBetween(
        @Param("source") String source, 
        @Param("start") Instant start, 
        @Param("end") Instant end
    );
    
    /**
     * Encuentra las últimas N métricas por nombre
     */
    @Query("SELECT * FROM metrics WHERE name = :name ORDER BY timestamp DESC LIMIT :limit")
    Flux<Metric> findTopByNameOrderByTimestampDesc(@Param("name") String name, @Param("limit") int limit);
    
    /**
     * Cuenta métricas por source
     */
    @Query("SELECT COUNT(*) FROM metrics WHERE source = :source")
    Mono<Long> countBySource(@Param("source") String source);
    
    /**
     * Elimina métricas más antiguas que la fecha especificada
     */
    @Query("DELETE FROM metrics WHERE timestamp < :before")
    Mono<Void> deleteByTimestampBefore(@Param("before") Instant before);
    
    /**
     * Obtiene estadísticas agregadas por nombre de métrica
     */
    @Query("""
        SELECT name, 
               COUNT(*) as count, 
               AVG(CAST(value AS DECIMAL)) as avg_value,
               MIN(CAST(value AS DECIMAL)) as min_value,
               MAX(CAST(value AS DECIMAL)) as max_value
        FROM metrics 
        WHERE name = :name AND timestamp BETWEEN :start AND :end
        GROUP BY name
    """)
    Mono<MetricStatistics> getStatisticsByName(
        @Param("name") String name, 
        @Param("start") Instant start, 
        @Param("end") Instant end
    );
    
    /**
     * Record para estadísticas de métricas
     */
    record MetricStatistics(
        String name,
        Long count,
        Double avgValue,
        Double minValue,
        Double maxValue
    ) {}
}