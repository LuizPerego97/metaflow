package com.perego.metaflow.bodymeasurements.api.dto;

import com.perego.metaflow.bodymeasurements.application.EvolutionSummary;

import java.time.LocalDate;

/**
 * Lean response representation comparing two body measurements over a date period.
 */
public record EvolutionSummaryResponse(
        EvolutionPeriodResponse period,
        BodyMeasurementResponse startMeasurement,
        BodyMeasurementResponse endMeasurement,
        MeasurementDeltaResponse delta
) {

    public record EvolutionPeriodResponse(LocalDate from, LocalDate to) {
    }

    public static EvolutionSummaryResponse from(EvolutionSummary summary) {
        return new EvolutionSummaryResponse(
                new EvolutionPeriodResponse(summary.from(), summary.to()),
                BodyMeasurementResponse.from(summary.startMeasurement()),
                BodyMeasurementResponse.from(summary.endMeasurement()),
                MeasurementDeltaResponse.from(summary.delta())
        );
    }
}
