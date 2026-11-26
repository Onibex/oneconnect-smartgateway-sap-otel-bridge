/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.service;

import com.onibex.sap.bridge.otel.domain.config.TelemetryProperties;
import com.onibex.sap.bridge.otel.domain.model.SapEventDTO;
import com.onibex.sap.bridge.otel.domain.telemetry.LogsTelemetryEmitter;
import com.onibex.sap.bridge.otel.domain.telemetry.OtelTelemetryEmitter;
import org.springframework.stereotype.Service;

/**
 * Receives a validated SAP event and fans it out to the enabled telemetry outputs.
 * Each output is toggled independently via {@code telemetry.otel.enabled} and
 * {@code telemetry.logs.enabled}.
 */
@Service
public class SapEventProcessor {

    private final TelemetryProperties telemetryProperties;
    private final OtelTelemetryEmitter otelTelemetryEmitter;
    private final LogsTelemetryEmitter logsTelemetryEmitter;

    public SapEventProcessor(TelemetryProperties telemetryProperties,
                             OtelTelemetryEmitter otelTelemetryEmitter,
                             LogsTelemetryEmitter logsTelemetryEmitter) {
        this.telemetryProperties = telemetryProperties;
        this.otelTelemetryEmitter = otelTelemetryEmitter;
        this.logsTelemetryEmitter = logsTelemetryEmitter;
    }

    public void process(SapEventDTO event) {
        if (telemetryProperties.getOtel().isEnabled()) {
            otelTelemetryEmitter.emit(event);
        }
        if (telemetryProperties.getLogs().isEnabled()) {
            logsTelemetryEmitter.emit(event);
        }
    }
}
