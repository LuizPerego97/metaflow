package com.perego.metaflow.bodymeasurements.api.controller;

import com.perego.metaflow.bodymeasurements.api.dto.BodyMeasurementResponse;
import com.perego.metaflow.bodymeasurements.api.dto.EvolutionSummaryResponse;
import com.perego.metaflow.bodymeasurements.api.dto.RecordBodyMeasurementRequest;
import com.perego.metaflow.bodymeasurements.application.BodyMeasurementFacade;
import com.perego.metaflow.bodymeasurements.application.EvolutionSummary;
import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * REST controller exposing body measurement registration, listing, and period evolution tracking endpoints.
 */
@RestController
@RequestMapping("/api/v1/measurements")
@Tag(name = "Body Measurements", description = "Body weight, anthropometric metrics, BMI, and evolution deltas")
public class BodyMeasurementController {

    private final BodyMeasurementFacade bodyMeasurementFacade;

    public BodyMeasurementController(BodyMeasurementFacade bodyMeasurementFacade) {
        this.bodyMeasurementFacade = bodyMeasurementFacade;
    }

    @PostMapping
    @Operation(summary = "Record weight and body measurements")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Body measurement recorded"),
            @ApiResponse(responseCode = "400", description = "Invalid request body or fields"),
            @ApiResponse(responseCode = "409", description = "An identical body measurement already exists")
    })
    public ResponseEntity<BodyMeasurementResponse> recordMeasurement(
            @Valid @RequestBody RecordBodyMeasurementRequest request
    ) {
        BodyMeasurement recorded = bodyMeasurementFacade.recordBodyMeasurement(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(recorded.getId())
                .toUri();
        return ResponseEntity.created(location).body(BodyMeasurementResponse.from(recorded));
    }

    @GetMapping
    @Operation(summary = "List all body measurements ordered by date ascending")
    @ApiResponse(responseCode = "200", description = "Body measurements returned")
    public ResponseEntity<List<BodyMeasurementResponse>> listMeasurements() {
        List<BodyMeasurementResponse> response = bodyMeasurementFacade.listBodyMeasurements().stream()
                .map(BodyMeasurementResponse::from)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/evolution")
    @Operation(
            summary = "Compare body measurement evolution",
            description = "Without parameters, compares the two most recent measurements. "
                    + "With both 'from' and 'to' (inclusive), compares the first and last measurements in that period."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Evolution comparison calculated"),
            @ApiResponse(responseCode = "400", description = "Invalid period parameters"),
            @ApiResponse(responseCode = "422", description = "Fewer than two measurements available to compare")
    })
    public ResponseEntity<EvolutionSummaryResponse> getEvolutionSummary(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to
    ) {
        EvolutionSummary summary = bodyMeasurementFacade.getEvolutionSummary(from, to);
        return ResponseEntity.ok(EvolutionSummaryResponse.from(summary));
    }
}
