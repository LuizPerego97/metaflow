package com.perego.metaflow.bodymeasurements.domain.model;

import com.perego.metaflow.shared.domain.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BodyMeasurementTest {

    @Test
    void calculateBmiShouldReturnRoundedValueWithBigDecimalPrecision() {
        BodyMeasurement measurement = BodyMeasurement.record(
                LocalDate.of(2026, 12, 1),
                new BigDecimal("82.50"),
                new BigDecimal("1.80"),
                new BigDecimal("86.00"),
                new BigDecimal("102.00"),
                new BigDecimal("38.50"),
                new BigDecimal("58.00"),
                new BigDecimal("16.50"),
                "  Morning fasted  "
        );

        assertNotNull(measurement.getId());
        assertEquals(new BigDecimal("25.46"), measurement.calculateBmi());
        assertEquals("Morning fasted", measurement.getNotes());
    }

    @Test
    void compareWithShouldComputeAllDeltasIncludingOptionalBodyFat() {
        BodyMeasurement baseline = BodyMeasurement.record(
                LocalDate.of(2026, 11, 1),
                new BigDecimal("85.00"),
                new BigDecimal("1.80"),
                new BigDecimal("90.00"),
                new BigDecimal("100.00"),
                new BigDecimal("38.00"),
                new BigDecimal("57.00"),
                new BigDecimal("19.00"),
                null
        );
        BodyMeasurement current = BodyMeasurement.record(
                LocalDate.of(2026, 12, 1),
                new BigDecimal("82.00"),
                new BigDecimal("1.80"),
                new BigDecimal("86.50"),
                new BigDecimal("101.50"),
                new BigDecimal("38.50"),
                new BigDecimal("58.00"),
                new BigDecimal("16.20"),
                null
        );

        MeasurementDelta delta = current.compareWith(baseline);

        assertEquals(new BigDecimal("-3.00"), delta.weightDeltaKg());
        assertEquals(new BigDecimal("-3.50"), delta.waistDeltaCm());
        assertEquals(new BigDecimal("1.50"), delta.chestDeltaCm());
        assertEquals(new BigDecimal("0.50"), delta.armDeltaCm());
        assertEquals(new BigDecimal("1.00"), delta.thighDeltaCm());
        assertEquals(new BigDecimal("-0.92"), delta.bmiDelta());
        assertEquals(new BigDecimal("-2.80"), delta.bodyFatDeltaPercentage());
    }

    @Test
    void compareWithShouldReturnNullBodyFatDeltaWhenEitherMeasurementOmitsIt() {
        BodyMeasurement previous = BodyMeasurement.record(
                LocalDate.of(2026, 11, 1),
                new BigDecimal("80.00"),
                new BigDecimal("1.75"),
                new BigDecimal("84.00"),
                new BigDecimal("98.00"),
                new BigDecimal("36.00"),
                new BigDecimal("55.00"),
                null,
                "   "
        );
        BodyMeasurement current = BodyMeasurement.record(
                LocalDate.of(2026, 12, 1),
                new BigDecimal("79.00"),
                new BigDecimal("1.75"),
                new BigDecimal("83.00"),
                new BigDecimal("99.00"),
                new BigDecimal("36.50"),
                new BigDecimal("55.50"),
                new BigDecimal("15.00"),
                null
        );

        MeasurementDelta delta = current.compareWith(previous);

        assertNull(previous.getNotes());
        assertNull(delta.bodyFatDeltaPercentage());
        assertEquals(new BigDecimal("-1.00"), delta.weightDeltaKg());
    }

    @Test
    void recordShouldRejectZeroOrNegativeMeasurementsAndInvalidBodyFat() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        assertThrows(DomainException.class, () -> BodyMeasurement.record(
                date, BigDecimal.ZERO, new BigDecimal("1.80"), new BigDecimal("85"),
                new BigDecimal("100"), new BigDecimal("38"), new BigDecimal("58"), null, null
        ));
        assertThrows(DomainException.class, () -> BodyMeasurement.record(
                date, new BigDecimal("80"), new BigDecimal("-1.80"), new BigDecimal("85"),
                new BigDecimal("100"), new BigDecimal("38"), new BigDecimal("58"), null, null
        ));
        assertThrows(DomainException.class, () -> BodyMeasurement.record(
                date, new BigDecimal("80"), new BigDecimal("1.80"), BigDecimal.ZERO,
                new BigDecimal("100"), new BigDecimal("38"), new BigDecimal("58"), null, null
        ));
        assertThrows(DomainException.class, () -> BodyMeasurement.record(
                date, new BigDecimal("80"), new BigDecimal("1.80"), new BigDecimal("85"),
                new BigDecimal("100"), new BigDecimal("38"), new BigDecimal("58"), new BigDecimal("100.01"), null
        ));
        assertThrows(DomainException.class, () -> BodyMeasurement.record(
                date, new BigDecimal("80"), new BigDecimal("1.80"), new BigDecimal("85"),
                new BigDecimal("100"), new BigDecimal("38"), new BigDecimal("58"), BigDecimal.ZERO, null
        ));
    }

    @Test
    void hasSameValuesAsShouldIgnoreIdAndBigDecimalScaleAndCompareAllFields() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        BodyMeasurement baseline = BodyMeasurement.record(
                date, new BigDecimal("82.50"), new BigDecimal("1.80"), new BigDecimal("86.00"),
                new BigDecimal("102.00"), new BigDecimal("38.50"), new BigDecimal("58.00"),
                new BigDecimal("16.50"), "Morning"
        );
        BodyMeasurement identicalDifferentScale = BodyMeasurement.record(
                date, new BigDecimal("82.5"), new BigDecimal("1.8"), new BigDecimal("86"),
                new BigDecimal("102"), new BigDecimal("38.5"), new BigDecimal("58"),
                new BigDecimal("16.5"), "  Morning  "
        );
        BodyMeasurement differentDate = BodyMeasurement.record(
                date.plusDays(1), new BigDecimal("82.50"), new BigDecimal("1.80"), new BigDecimal("86.00"),
                new BigDecimal("102.00"), new BigDecimal("38.50"), new BigDecimal("58.00"),
                new BigDecimal("16.50"), "Morning"
        );
        BodyMeasurement differentNotes = BodyMeasurement.record(
                date, new BigDecimal("82.50"), new BigDecimal("1.80"), new BigDecimal("86.00"),
                new BigDecimal("102.00"), new BigDecimal("38.50"), new BigDecimal("58.00"),
                new BigDecimal("16.50"), "Evening"
        );
        BodyMeasurement differentBodyFatNull = BodyMeasurement.record(
                date, new BigDecimal("82.50"), new BigDecimal("1.80"), new BigDecimal("86.00"),
                new BigDecimal("102.00"), new BigDecimal("38.50"), new BigDecimal("58.00"),
                null, "Morning"
        );

        assertTrue(baseline.hasSameValuesAs(identicalDifferentScale));
        assertFalse(baseline.hasSameValuesAs(differentDate));
        assertFalse(baseline.hasSameValuesAs(differentNotes));
        assertFalse(baseline.hasSameValuesAs(differentBodyFatNull));
        assertFalse(baseline.hasSameValuesAs(null));
    }
}
