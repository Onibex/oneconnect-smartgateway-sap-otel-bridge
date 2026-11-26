/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.telemetry;

import com.onibex.sap.bridge.otel.domain.model.SapEventDTO;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.Logger;
import io.opentelemetry.api.logs.Severity;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Emits the OpenTelemetry telemetry (trace span + log record) for a SAP event.
 * This is the original behaviour of the bridge, extracted so it can be toggled
 * independently from the new oneconnect-logs telemetry.
 */
@Component
public class OtelTelemetryEmitter {

    private final Tracer tracer;
    private final Logger logger;

    public OtelTelemetryEmitter(OpenTelemetry otel) {
        this.tracer = otel.getTracer("sap-bridge");
        this.logger = otel.getLogsBridge().get("sap-bridge");
    }

    public void emit(SapEventDTO event) {
        Span span = tracer.spanBuilder(event.getService().getName() + "." + event.getType())
                .setSpanKind(SpanKind.INTERNAL)
                .setStartTimestamp(Instant.parse(event.getTimestamp()).toEpochMilli(), TimeUnit.MILLISECONDS)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            populateSpanAttributes(span, event);

            var logBuilder = logger.logRecordBuilder()
                    .setTimestamp(Instant.parse(event.getTimestamp()))
                    .setSeverity(mapSeverity(event.getSeverity()))
                    .setSeverityText(event.getSeverity())
                    .setBody(event.getMessage())
                    .setAttribute(AttributeKey.stringKey("sap.event_id"), event.getEvent_id())
                    .setAttribute(AttributeKey.stringKey("sap.service.name"), event.getService().getName())
                    .setAttribute(AttributeKey.stringKey("sap.type"), event.getType());

            if (event.getMetadata() != null) {
                event.getMetadata().forEach((k, v) -> {
                    if (v != null) {
                        logBuilder.setAttribute(AttributeKey.stringKey("sap.metadata." + k), v.toString());
                    }
                });
            }

            logBuilder.emit();

            if ("ERROR".equalsIgnoreCase(event.getSeverity())) {
                span.setStatus(StatusCode.ERROR, event.getMessage());
                if (event.getDetails() != null) {
                    if (event.getDetails().getStack() != null) {
                        span.setAttribute("sap.exception.stack_trace", event.getDetails().getStack());
                    }

                    var attrsBuilder = Attributes.builder();
                    if (event.getDetails().getError_code() != null) {
                        attrsBuilder.put(AttributeKey.stringKey("error.code"), event.getDetails().getError_code());
                    }
                    if (event.getDetails().getStack() != null) {
                        attrsBuilder.put(AttributeKey.stringKey("error.stack_trace"), event.getDetails().getStack());
                    }
                    if (event.getDetails().getQuery() != null) {
                        attrsBuilder.put(AttributeKey.stringKey("error.query"), event.getDetails().getQuery());
                    }

                    span.addEvent("sap.error", attrsBuilder.build());
                }
            }

        } finally {
            span.end();
        }
    }

    private void populateSpanAttributes(Span span, SapEventDTO event) {
        span.setAttribute("sap.event_id", event.getEvent_id());
        span.setAttribute("sap.timestamp", event.getTimestamp());
        span.setAttribute("sap.service.name", event.getService().getName());
        span.setAttribute("sap.service.version", event.getService().getVersion());
        span.setAttribute("sap.type", event.getType());
        span.setAttribute("sap.severity", event.getSeverity());
        span.setAttribute("sap.message", event.getMessage());

        if (event.getDetails() != null) {
            span.setAttribute("sap.details.query", event.getDetails().getQuery());
            span.setAttribute("sap.details.db", event.getDetails().getDb());
            span.setAttribute("sap.details.error_code", event.getDetails().getError_code());
        }

        if (event.getContext() != null) {
            span.setAttribute("sap.context.trace_id", event.getContext().getTrace_id());
            span.setAttribute("sap.context.user_id", event.getContext().getUser_id());
            span.setAttribute("sap.context.scope", event.getContext().getScope());
        }

        if (event.getMetadata() != null) {
            event.getMetadata().forEach((k, v) -> {
                if (v != null) {
                    span.setAttribute("sap.metadata." + k, v.toString());
                }
            });
        }
    }

    private Severity mapSeverity(String severity) {
        if (severity == null) return Severity.UNDEFINED_SEVERITY_NUMBER;
        return switch (severity.toUpperCase()) {
            case "ERROR", "CRITICAL", "FATAL" -> Severity.ERROR;
            case "WARN", "WARNING" -> Severity.WARN;
            case "INFO" -> Severity.INFO;
            case "DEBUG" -> Severity.DEBUG;
            case "TRACE" -> Severity.TRACE;
            default -> Severity.INFO;
        };
    }
}
