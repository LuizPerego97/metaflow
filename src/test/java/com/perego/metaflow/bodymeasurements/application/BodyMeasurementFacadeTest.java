package com.perego.metaflow.bodymeasurements.application;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import com.perego.metaflow.bodymeasurements.domain.repository.BodyMeasurementRepository;
import com.perego.metaflow.shared.domain.DomainException;
import com.perego.metaflow.shared.exception.ConflictException;
import com.perego.metaflow.shared.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BodyMeasurementFacadeTest {

    @Mock
    private BodyMeasurementRepository bodyMeasurementRepository;

    private BodyMeasurementFacade bodyMeasurementFacade;

    @BeforeEach
    void setUp() {
        bodyMeasurementFacade = new BodyMeasurementFacade(bodyMeasurementRepository);
    }

    @Test
    void recordBodyMeasurementShouldRejectExactDuplicateAndAcceptDifferentValues() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        BodyMeasurement existing = measurement(date, "82.00", "86.00", "Morning");
        when(bodyMeasurementRepository.findByRecordedAt(date)).thenReturn(List.of(existing));

        RecordMeasurementCommand duplicate = command(date, "82.0", "86.0", "Morning");
        assertThrows(ConflictException.class, () -> bodyMeasurementFacade.recordBodyMeasurement(duplicate));
        verify(bodyMeasurementRepository, never()).save(any(BodyMeasurement.class));

        when(bodyMeasurementRepository.save(any(BodyMeasurement.class))).thenAnswer(inv -> inv.getArgument(0));
        RecordMeasurementCommand differentNotes = command(date, "82.00", "86.00", "Evening");
        assertNotNull(bodyMeasurementFacade.recordBodyMeasurement(differentNotes));

        RecordMeasurementCommand differentDate = command(date.plusDays(1), "82.00", "86.00", "Morning");
        when(bodyMeasurementRepository.findByRecordedAt(date.plusDays(1))).thenReturn(List.of());
        assertNotNull(bodyMeasurementFacade.recordBodyMeasurement(differentDate));
    }

    @Test
    void listBodyMeasurementsShouldReturnOrderedHistory() {
        BodyMeasurement first = measurement(LocalDate.of(2026, 11, 1), "85.00", "90.00", null);
        BodyMeasurement second = measurement(LocalDate.of(2026, 12, 1), "82.00", "86.00", null);
        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(first, second));

        List<BodyMeasurement> result = bodyMeasurementFacade.listBodyMeasurements();

        assertEquals(List.of(first, second), result);
    }

    @Test
    void getEvolutionSummaryWithoutPeriodShouldCompareTwoMostRecentMeasurements() {
        BodyMeasurement first = measurement(LocalDate.of(2026, 10, 1), "90.00", "94.00", null);
        BodyMeasurement second = measurement(LocalDate.of(2026, 11, 1), "87.00", "91.00", null);
        BodyMeasurement third = measurement(LocalDate.of(2026, 12, 1), "85.50", "89.00", null);
        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(first, second, third));

        EvolutionSummary summary = bodyMeasurementFacade.getEvolutionSummary(null, null);

        assertEquals(second.getRecordedAt(), summary.from());
        assertEquals(third.getRecordedAt(), summary.to());
        assertEquals(second, summary.startMeasurement());
        assertEquals(third, summary.endMeasurement());
        assertEquals(new BigDecimal("-1.50"), summary.delta().weightDeltaKg());
        assertEquals(new BigDecimal("-2.00"), summary.delta().waistDeltaCm());
    }

    @Test
    void getEvolutionSummaryWithPeriodShouldCompareFirstAndLastInclusive() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 24);
        BodyMeasurement start = measurement(from, "88.00", "92.00", null);
        BodyMeasurement middle = measurement(LocalDate.of(2026, 12, 12), "86.50", "90.00", null);
        BodyMeasurement end = measurement(to, "85.00", "88.50", null);
        when(bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(from, to))
                .thenReturn(List.of(start, middle, end));

        EvolutionSummary summary = bodyMeasurementFacade.getEvolutionSummary(from, to);

        assertEquals(from, summary.from());
        assertEquals(to, summary.to());
        assertEquals(start, summary.startMeasurement());
        assertEquals(end, summary.endMeasurement());
        assertEquals(new BigDecimal("-3.00"), summary.delta().weightDeltaKg());
        assertEquals(new BigDecimal("-3.50"), summary.delta().waistDeltaCm());
    }

    @Test
    void getEvolutionSummaryShouldValidatePeriodAndMinimumCount() {
        LocalDate d1 = LocalDate.of(2026, 12, 1);
        LocalDate d2 = LocalDate.of(2026, 12, 24);

        assertThrows(InvalidRequestException.class, () -> bodyMeasurementFacade.getEvolutionSummary(d1, null));
        assertThrows(InvalidRequestException.class, () -> bodyMeasurementFacade.getEvolutionSummary(null, d2));
        assertThrows(InvalidRequestException.class, () -> bodyMeasurementFacade.getEvolutionSummary(d2, d1));

        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(measurement(d1, "85.00", "90.00", null)));
        assertThrows(DomainException.class, () -> bodyMeasurementFacade.getEvolutionSummary(null, null));

        when(bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(d1, d2)).thenReturn(List.of());
        assertThrows(DomainException.class, () -> bodyMeasurementFacade.getEvolutionSummary(d1, d2));
    }

    private static BodyMeasurement measurement(LocalDate date, String weightKg, String waistCm, String notes) {
        return BodyMeasurement.record(
                date,
                new BigDecimal(weightKg),
                new BigDecimal("1.80"),
                new BigDecimal(waistCm),
                new BigDecimal("100.00"),
                new BigDecimal("38.00"),
                new BigDecimal("58.00"),
                new BigDecimal("18.00"),
                notes
        );
    }

    private static RecordMeasurementCommand command(LocalDate date, String weightKg, String waistCm, String notes) {
        return new RecordMeasurementCommand(
                date,
                new BigDecimal(weightKg),
                new BigDecimal("1.80"),
                new BigDecimal(waistCm),
                new BigDecimal("100.00"),
                new BigDecimal("38.00"),
                new BigDecimal("58.00"),
                new BigDecimal("18.00"),
                notes
        );
    }
}
