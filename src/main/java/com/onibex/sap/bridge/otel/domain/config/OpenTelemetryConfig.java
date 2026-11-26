/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.exporter.otlp.logs.OtlpGrpcLogRecordExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.BatchLogRecordProcessor;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.exporter.otlp.trace.OtlpGrpcSpanExporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenTelemetryConfig {

    @Value("${otel.exporter.otlp.endpoint:http://otel-collector:4317}")
    private String otlpEndpoint;

    @Value("${otel.exporter.otlp.protocol:grpc}") // grpc o http
    private String otlpProtocol;

    @Value("${otel.service.name:sap-bridge}")
    private String serviceName;

    @Value("${otel.service.environment:prod}")
    private String environment;

    @Bean(destroyMethod = "close")
    public OpenTelemetry openTelemetry() {
        // Define los metadatos del servicio (nombre, entorno, versión, etc.)
        Resource resource = Resource.getDefault()
                .merge(Resource.create(
                        Attributes.of(
                                AttributeKey.stringKey("service.name"), serviceName,
                                AttributeKey.stringKey("deployment.environment"), environment
                        )
                ));

        // Crea los exporters adecuados (gRPC o HTTP)
        var spanExporter = otlpProtocol.equalsIgnoreCase("http")
                ? OtlpHttpSpanExporter.builder().setEndpoint(otlpEndpoint).build()
                : OtlpGrpcSpanExporter.builder().setEndpoint(otlpEndpoint).build();

        var logExporter = otlpProtocol.equalsIgnoreCase("http")
                ? OtlpHttpLogRecordExporter.builder().setEndpoint(otlpEndpoint).build()
                : OtlpGrpcLogRecordExporter.builder().setEndpoint(otlpEndpoint).build();

        // Configura el TracerProvider
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(BatchSpanProcessor.builder(spanExporter).build())
                .setResource(resource)
                .build();

        // Configura el LoggerProvider
        SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                .addLogRecordProcessor(BatchLogRecordProcessor.builder(logExporter).build())
                .setResource(resource)
                .build();

        // Crea el SDK y lo registra globalmente
        return OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setLoggerProvider(loggerProvider)
                .buildAndRegisterGlobal();
    }
}
