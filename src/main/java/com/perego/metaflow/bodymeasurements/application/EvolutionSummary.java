package com.perego.metaflow.bodymeasurements.application;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import com.perego.metaflow.bodymeasurements.domain.model.MeasurementDelta;

import java.time.LocalDate;

/**
 * Immutable read model comparing two body measurements over an explicit or derived date period.
 */
public record EvolutionSummary(
        LocalDate from,
        LocalDate to,
        BodyMeasurement startMeasurement,
        BodyMeasurement endMeasurement,
        MeasurementDelta delta
) {
}
