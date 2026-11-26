/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.telemetry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onibex.sap.bridge.otel.domain.config.TelemetryProperties;
import com.onibex.sap.bridge.otel.domain.model.ContextInfo;
import com.onibex.sap.bridge.otel.domain.model.Details;
import com.onibex.sap.bridge.otel.domain.model.SapEventDTO;
import com.onibex.sap.bridge.otel.domain.telemetry.dto.LogsInstantDto;
import com.onibex.sap.bridge.otel.domain.telemetry.dto.LogsSapDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Emits a log-shaped copy of a SAP event to oneconnect-logs, mirroring the way
 * data-engineering00/01 push their logs. SAP specific details are embedded into
 * the message so the row stays shaped like a regular log (logs_sap table).
 */
@Component
public class LogsTelemetryEmitter {

    private static final Logger log = LoggerFactory.getLogger(LogsTelemetryEmitter.class);

    /** Must match oneconnect-logs FORMAT_DATE used when parsing timeStamp. */
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss").withZone(ZoneOffset.UTC);

    private static final int MAX_MESSAGE_LENGTH = 10000;
    private static final String LOGGER_FQCN = "com.onibex.sap.bridge.otel";
    private static final String THREAD_NAME = "sap-bridge";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final TelemetryProperties telemetryProperties;
    private final RestClient restClient;

    public LogsTelemetryEmitter(TelemetryProperties telemetryProperties) {
        this.telemetryProperties = telemetryProperties;
        this.restClient = RestClient.create();
    }

    public void emit(SapEventDTO event) {
        TelemetryProperties.Logs logsCfg = telemetryProperties.getLogs();
        if (logsCfg.getEndpoint() == null || logsCfg.getEndpoint().isBlank()) {
            log.warn("telemetry.logs.enabled=true but no endpoint configured; skipping SAP log export");
            return;
        }

        try {
            LogsSapDto dto = toLogsSapDto(event, logsCfg.getWorkspaceId());
            restClient.post()
                    .uri(logsCfg.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(dto))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // Do not fail the request: OTel telemetry (when enabled) still carries the event.
            log.error("Failed to export SAP event {} to oneconnect-logs: {}", event.getEvent_id(), e.getMessage());
        }
    }

    private LogsSapDto toLogsSapDto(SapEventDTO event, String workspaceId) {
        Instant ts = Instant.parse(event.getTimestamp());

        LogsSapDto dto = new LogsSapDto();
        dto.setOneConnectWorkspaceId(workspaceId);
        dto.setInstant(new LogsInstantDto(ts.getEpochSecond(), ts.getNano()));
        dto.setThread(THREAD_NAME);
        dto.setLevel(mapLevel(event.getSeverity()));
        dto.setLoggerName(event.getService() != null ? event.getService().getName() : "sap");
        dto.setMessage(buildMessage(event));
        dto.setTimeStamp(TIMESTAMP_FORMAT.format(ts));
        dto.setEndOfBatch(true);
        dto.setLoggerFqcn(LOGGER_FQCN);
        dto.setThreadId(0L);
        dto.setThreadPriority(0);
        return dto;
    }

    /**
     * Maps a SAP severity to one of the log levels the frontend filters by
     * (WARN, ERROR, FATAL), passing through INFO/DEBUG/TRACE otherwise.
     */
    private String mapLevel(String severity) {
        if (severity == null) return "INFO";
        return switch (severity.toUpperCase()) {
            case "CRITICAL", "FATAL" -> "FATAL";
            case "ERROR" -> "ERROR";
            case "WARN", "WARNING" -> "WARN";
            case "DEBUG" -> "DEBUG";
            case "TRACE" -> "TRACE";
            default -> "INFO";
        };
    }

    /**
     * Builds the log message embedding the SAP specific fields (type, error_code,
     * db, query, trace_id, stack, metadata) since they are not stored as columns.
     */
    private String buildMessage(SapEventDTO event) {
        StringBuilder sb = new StringBuilder();
        if (event.getType() != null) {
            sb.append("[type=").append(event.getType()).append("] ");
        }
        if (event.getMessage() != null) {
            sb.append(event.getMessage());
        }

        Details details = event.getDetails();
        if (details != null) {
            appendField(sb, "error_code", details.getError_code());
            appendField(sb, "db", details.getDb());
            appendField(sb, "duration_ms", details.getDuration_ms() != null ? details.getDuration_ms().toString() : null);
            appendField(sb, "query", details.getQuery());
            appendField(sb, "stack", details.getStack());
        }

        ContextInfo context = event.getContext();
        if (context != null) {
            appendField(sb, "trace_id", context.getTrace_id());
            appendField(sb, "span_id", context.getSpan_id());
            appendField(sb, "user_id", context.getUser_id());
            appendField(sb, "request_id", context.getRequest_id());
        }

        appendField(sb, "event_id", event.getEvent_id());

        // Append the full SAP metadata as-is (serialized to JSON) so nothing is lost,
        // including nested objects and empty fields (e.g. possible_cause, possible_fix).
        if (event.getMetadata() != null && !event.getMetadata().isEmpty()) {
            appendField(sb, "metadata", toJson(event.getMetadata()));
        }

        String message = sb.toString();
        if (message.length() > MAX_MESSAGE_LENGTH) {
            message = message.substring(0, MAX_MESSAGE_LENGTH);
        }
        return message;
    }

    private void appendField(StringBuilder sb, String key, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(" | ").append(key).append("=").append(value);
        }
    }

    /** Serializes the metadata map to a compact JSON string, falling back to toString on failure. */
    private String toJson(Object value) {
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            log.warn("Failed to serialize SAP metadata to JSON, falling back to toString: {}", e.getMessage());
            return value.toString();
        }
    }
}
