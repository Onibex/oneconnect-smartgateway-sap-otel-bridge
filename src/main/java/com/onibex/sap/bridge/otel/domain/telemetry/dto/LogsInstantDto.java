/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.telemetry.dto;

/**
 * Timestamp components (epoch second + nanosecond) matching the oneconnect-logs wire format.
 */
public class LogsInstantDto {

    private long epochSecond;
    private long nanoOfSecond;

    public LogsInstantDto() {
    }

    public LogsInstantDto(long epochSecond, long nanoOfSecond) {
        this.epochSecond = epochSecond;
        this.nanoOfSecond = nanoOfSecond;
    }

    public long getEpochSecond() {
        return epochSecond;
    }

    public void setEpochSecond(long epochSecond) {
        this.epochSecond = epochSecond;
    }

    public long getNanoOfSecond() {
        return nanoOfSecond;
    }

    public void setNanoOfSecond(long nanoOfSecond) {
        this.nanoOfSecond = nanoOfSecond;
    }
}
