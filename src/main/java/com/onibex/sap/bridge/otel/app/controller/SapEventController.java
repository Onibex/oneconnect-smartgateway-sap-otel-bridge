/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - SAP OTEL Bridge.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.sap.bridge.otel.app.controller;

import com.onibex.sap.bridge.otel.domain.model.SapEventDTO;
import com.onibex.sap.bridge.otel.domain.service.SapEventProcessor;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(
        value = "/api/v1/sap-events/${sapproperties.id}",
        produces = "application/json"
)
public class SapEventController {

    private final SapEventProcessor processor;

    public SapEventController(SapEventProcessor processor) {
        this.processor = processor;
    }

    @PostMapping
    public ResponseEntity<?> receiveEvent(@Valid @RequestBody SapEventDTO event) {
        processor.process(event);
        return ResponseEntity.accepted().body(
                Map.of(
                        "status", "accepted",
                        "event_id", event.getEvent_id()
                )
        );
    }

    @GetMapping
    public ResponseEntity<?> checkConnection() {
        return ResponseEntity.ok(
                Map.of("status", "ok")
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();

        return ResponseEntity.badRequest().body(
                Map.of("errors", errors)
        );
    }
}
