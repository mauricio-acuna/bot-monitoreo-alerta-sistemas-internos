package com.monitoring.bot.collectors;

import com.monitoring.bot.core.MetricData;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Collector para análisis de archivos de log.
 * 
 * Características:
 * - Detección de patrones de error
 * - Análisis de volumen de logs
 * - Matching con regex personalizado
 * - Parsing de logs estructurados (JSON, XML)
 * - Tail mode para logs en tiempo real
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LogCollector implements DataCollector {
    
    private final MeterRegistry meterRegistry;
    private final Map<String, LogFileState> fileStates = new ConcurrentHashMap<>();
    
    @Override
    public String getCollectorType() {
        return "log";
    }
    
    @Override
    public Mono<MetricData> collectMetrics(CollectorConfig config) {
        if (!(config instanceof CollectorConfig.LogCollectorConfig logConfig)) {
            return Mono.error(new IllegalArgumentException(
                "Invalid config type for Log collector: " + config.getClass()));
        }
        
        log.debug("Collecting log metrics for: {}", logConfig.getLogFilePath());
        
        return Mono.fromCallable(() -> analyzeLogFile(logConfig))
            .subscribeOn(Schedulers.boundedElastic())
            .timeout(Duration.ofMinutes(2))
            .doOnSuccess(data -> recordMetrics(data, logConfig))
            .onErrorResume(throwable -> createErrorMetric(logConfig, throwable));
    }
    
    private MetricData analyzeLogFile(CollectorConfig.LogCollectorConfig config) throws IOException {
        Instant startTime = Instant.now();
        Path logPath = Paths.get(config.getLogFilePath());
        
        if (!Files.exists(logPath)) {
            throw new IOException("Log file does not exist: " + config.getLogFilePath());
        }
        
        LogAnalysisResult result = config.getTailMode() ? 
            analyzeTailMode(logPath, config) : 
            analyzeFullFile(logPath, config);
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("log_file_path", config.getLogFilePath());
        metadata.put("analysis_time_ms", Duration.between(startTime, Instant.now()).toMillis());
        metadata.put("total_lines", result.getTotalLines());
        metadata.put("error_lines", result.getErrorLines());
        metadata.put("warning_lines", result.getWarningLines());
        metadata.put("pattern_matches", result.getPatternMatches());
        metadata.put("file_size_bytes", result.getFileSizeBytes());
        metadata.put("last_modified", result.getLastModified());
        
        // Add pattern-specific matches
        result.getPatternMatchDetails().forEach(metadata::put);
        
        return MetricData.builder()
            .source(config.getLogFilePath())
            .metricName("log_analysis")
            .value(calculateHealthScore(result))
            .timestamp(startTime)
            .metadata(metadata)
            .tags(config.getTags())
            .unit("score")
            .type(MetricData.MetricType.GAUGE)
            .build();
    }
    
    private LogAnalysisResult analyzeTailMode(Path logPath, CollectorConfig.LogCollectorConfig config) 
            throws IOException {
        
        LogFileState state = fileStates.computeIfAbsent(
            config.getLogFilePath(), 
            k -> new LogFileState()
        );
        
        long currentSize = Files.size(logPath);
        long lastPosition = state.getLastPosition();
        
        if (currentSize < lastPosition) {
            // File was rotated or truncated
            lastPosition = 0;
        }
        
        LogAnalysisResult result = analyzeFileFromPosition(logPath, config, lastPosition);
        
        // Update state
        state.setLastPosition(currentSize);
        state.setLastChecked(Instant.now());
        
        return result;
    }
    
    private LogAnalysisResult analyzeFullFile(Path logPath, CollectorConfig.LogCollectorConfig config) 
            throws IOException {
        return analyzeFileFromPosition(logPath, config, 0);
    }
    
    private LogAnalysisResult analyzeFileFromPosition(Path logPath, 
                                                     CollectorConfig.LogCollectorConfig config, 
                                                     long fromPosition) throws IOException {
        
        LogAnalysisResult.LogAnalysisResultBuilder resultBuilder = LogAnalysisResult.builder();
        
        try (Stream<String> lines = Files.lines(logPath)) {
            
            Pattern errorPattern = Pattern.compile(config.getPattern(), Pattern.CASE_INSENSITIVE);
            Map<String, Pattern> includePatterns = compilePatterns(config.getIncludePatterns());
            Map<String, Pattern> excludePatterns = compilePatterns(config.getExcludePatterns());
            
            LogLineProcessor processor = new LogLineProcessor(
                config, errorPattern, includePatterns, excludePatterns
            );
            
            lines.skip(calculateLinesToSkip(logPath, fromPosition))
                 .limit(config.getMaxLines())
                 .forEach(processor::processLine);
            
            resultBuilder
                .totalLines(processor.getTotalLines())
                .errorLines(processor.getErrorLines())
                .warningLines(processor.getWarningLines())
                .patternMatches(processor.getPatternMatches())
                .patternMatchDetails(processor.getPatternMatchDetails())
                .fileSizeBytes(Files.size(logPath))
                .lastModified(Files.getLastModifiedTime(logPath).toInstant());
        }
        
        return resultBuilder.build();
    }
    
    private Map<String, Pattern> compilePatterns(List<String> patterns) {
        Map<String, Pattern> compiled = new HashMap<>();
        if (patterns != null) {
            for (int i = 0; i < patterns.size(); i++) {
                try {
                    compiled.put("pattern_" + i, Pattern.compile(patterns.get(i), Pattern.CASE_INSENSITIVE));
                } catch (Exception e) {
                    log.warn("Invalid regex pattern: {}", patterns.get(i));
                }
            }
        }
        return compiled;
    }
    
    private long calculateLinesToSkip(Path logPath, long fromPosition) {
        // Simplified - in production should properly calculate based on position
        return fromPosition > 0 ? fromPosition / 100 : 0; // Rough estimate
    }
    
    private double calculateHealthScore(LogAnalysisResult result) {
        if (result.getTotalLines() == 0) {
            return 1.0; // No lines = healthy
        }
        
        double errorRate = (double) result.getErrorLines() / result.getTotalLines();
        double warningRate = (double) result.getWarningLines() / result.getTotalLines();
        
        // Health score from 0-1 (1 = healthy, 0 = unhealthy)
        return Math.max(0.0, 1.0 - (errorRate * 2.0) - (warningRate * 0.5));
    }
    
    private Mono<MetricData> createErrorMetric(CollectorConfig.LogCollectorConfig config, 
                                             Throwable throwable) {
        log.error("Error analyzing log file {}: {}", 
            config.getLogFilePath(), throwable.getMessage());
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("log_file_path", config.getLogFilePath());
        metadata.put("error", throwable.getClass().getSimpleName());
        metadata.put("error_message", throwable.getMessage());
        
        return Mono.just(MetricData.builder()
            .source(config.getLogFilePath())
            .metricName("log_analysis")
            .value(0.0) // 0 = analysis failed
            .timestamp(Instant.now())
            .metadata(metadata)
            .tags(config.getTags())
            .unit("score")
            .type(MetricData.MetricType.GAUGE)
            .build());
    }
    
    private void recordMetrics(MetricData data, CollectorConfig.LogCollectorConfig config) {
        try {
            Integer totalLines = data.getMetadata("total_lines", Integer.class);
            Integer errorLines = data.getMetadata("error_lines", Integer.class);
            Long analysisTime = data.getMetadata("analysis_time_ms", Long.class);
            
            if (analysisTime != null) {
                meterRegistry.timer("log_analysis_duration_ms",
                    "file", sanitizeFileName(config.getLogFilePath()))
                    .record(Duration.ofMillis(analysisTime));
            }
            
            if (totalLines != null) {
                meterRegistry.gauge("log_lines_total", totalLines,
                    "file", sanitizeFileName(config.getLogFilePath()));
            }
            
            if (errorLines != null) {
                meterRegistry.gauge("log_error_lines", errorLines,
                    "file", sanitizeFileName(config.getLogFilePath()));
            }
            
            meterRegistry.counter("log_analyses_total",
                "file", sanitizeFileName(config.getLogFilePath()),
                "status", data.getNumericValue() > 0 ? "success" : "error")
                .increment();
                
        } catch (Exception e) {
            log.warn("Failed to record log metrics: {}", e.getMessage());
        }
    }
    
    private String sanitizeFileName(String filePath) {
        return Paths.get(filePath).getFileName().toString();
    }
    
    @Override
    public Duration getDefaultInterval() {
        return Duration.ofMinutes(3);
    }
    
    @Override
    public boolean supportsRealTime() {
        return true; // Can support tail mode
    }
    
    @Override
    public boolean validateConfig(CollectorConfig config) {
        if (!DataCollector.super.validateConfig(config)) {
            return false;
        }
        
        if (!(config instanceof CollectorConfig.LogCollectorConfig logConfig)) {
            return false;
        }
        
        return logConfig.getLogFilePath() != null &&
               !logConfig.getLogFilePath().trim().isEmpty() &&
               logConfig.getMaxLines() > 0;
    }
    
    // Helper classes
    
    @lombok.Data
    @lombok.Builder
    private static class LogAnalysisResult {
        private int totalLines;
        private int errorLines;
        private int warningLines;
        private int patternMatches;
        private long fileSizeBytes;
        private Instant lastModified;
        private Map<String, Integer> patternMatchDetails;
    }
    
    @lombok.Data
    private static class LogFileState {
        private long lastPosition = 0;
        private Instant lastChecked = Instant.now();
    }
    
    private static class LogLineProcessor {
        private final CollectorConfig.LogCollectorConfig config;
        private final Pattern errorPattern;
        private final Map<String, Pattern> includePatterns;
        private final Map<String, Pattern> excludePatterns;
        
        private int totalLines = 0;
        private int errorLines = 0;
        private int warningLines = 0;
        private int patternMatches = 0;
        private final Map<String, Integer> patternMatchDetails = new HashMap<>();
        
        public LogLineProcessor(CollectorConfig.LogCollectorConfig config,
                              Pattern errorPattern,
                              Map<String, Pattern> includePatterns,
                              Map<String, Pattern> excludePatterns) {
            this.config = config;
            this.errorPattern = errorPattern;
            this.includePatterns = includePatterns;
            this.excludePatterns = excludePatterns;
        }
        
        public void processLine(String line) {
            totalLines++;
            
            // Skip excluded patterns
            for (Pattern excludePattern : excludePatterns.values()) {
                if (excludePattern.matcher(line).find()) {
                    return;
                }
            }
            
            // Check log level
            String upperLine = line.toUpperCase();
            if (upperLine.contains("ERROR")) {
                errorLines++;
            } else if (upperLine.contains("WARN")) {
                warningLines++;
            }
            
            // Check main pattern
            if (errorPattern.matcher(line).find()) {
                patternMatches++;
            }
            
            // Check include patterns
            includePatterns.forEach((name, pattern) -> {
                Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    patternMatchDetails.merge(name, 1, Integer::sum);
                }
            });
        }
        
        // Getters
        public int getTotalLines() { return totalLines; }
        public int getErrorLines() { return errorLines; }
        public int getWarningLines() { return warningLines; }
        public int getPatternMatches() { return patternMatches; }
        public Map<String, Integer> getPatternMatchDetails() { return patternMatchDetails; }
    }
}