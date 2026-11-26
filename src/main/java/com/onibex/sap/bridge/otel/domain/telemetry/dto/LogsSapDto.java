/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.domain.telemetry.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Wire DTO sent to oneconnect-logs (POST /logs/reporter/controller-logs/logs-sap).
 * The field names/shape must match what oneconnect-logs expects so the SAP logs
 * are stored and queried exactly like producer/consumer logs.
 */
public class LogsSapDto {

    @JsonProperty("oneconnect_workspace_id")
    private String oneConnectWorkspaceId;
    private LogsInstantDto instant;
    private String thread;
    private String level;
    private String loggerName;
    private String message;
    private String timeStamp;
    private boolean endOfBatch;
    private String loggerFqcn;
    private long threadId;
    private int threadPriority;

    public String getOneConnectWorkspaceId() {
        return oneConnectWorkspaceId;
    }

    public void setOneConnectWorkspaceId(String oneConnectWorkspaceId) {
        this.oneConnectWorkspaceId = oneConnectWorkspaceId;
    }

    public LogsInstantDto getInstant() {
        return instant;
    }

    public void setInstant(LogsInstantDto instant) {
        this.instant = instant;
    }

    public String getThread() {
        return thread;
    }

    public void setThread(String thread) {
        this.thread = thread;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getLoggerName() {
        return loggerName;
    }

    public void setLoggerName(String loggerName) {
        this.loggerName = loggerName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimeStamp() {
        return timeStamp;
    }

    public void setTimeStamp(String timeStamp) {
        this.timeStamp = timeStamp;
    }

    public boolean isEndOfBatch() {
        return endOfBatch;
    }

    public void setEndOfBatch(boolean endOfBatch) {
        this.endOfBatch = endOfBatch;
    }

    public String getLoggerFqcn() {
        return loggerFqcn;
    }

    public void setLoggerFqcn(String loggerFqcn) {
        this.loggerFqcn = loggerFqcn;
    }

    public long getThreadId() {
        return threadId;
    }

    public void setThreadId(long threadId) {
        this.threadId = threadId;
    }

    public int getThreadPriority() {
        return threadPriority;
    }

    public void setThreadPriority(int threadPriority) {
        this.threadPriority = threadPriority;
    }
}
