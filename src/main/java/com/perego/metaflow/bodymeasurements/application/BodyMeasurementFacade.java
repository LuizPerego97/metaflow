package com.perego.metaflow.bodymeasurements.application;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import com.perego.metaflow.bodymeasurements.domain.repository.BodyMeasurementRepository;
import com.perego.metaflow.shared.domain.DomainException;
import com.perego.metaflow.shared.exception.ConflictException;
import com.perego.metaflow.shared.exception.InvalidRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Application Facade coordinating body measurement registration, listing,
 * and evolution summary computation.
 *
 * <p>Business rules and invariants remain inside the pure domain layer; this class
 * focuses strictly on transaction boundaries and repository orchestration.</p>
 */
@Service
public class BodyMeasurementFacade {

    private final BodyMeasurementRepository bodyMeasurementRepository;

    public BodyMeasurementFacade(BodyMeasurementRepository bodyMeasurementRepository) {
        this.bodyMeasurementRepository = Objects.requireNonNull(bodyMeasurementRepository, "bodyMeasurementRepository");
    }

    @Transactional
    public BodyMeasurement recordBodyMeasurement(RecordMeasurementCommand command) {
        Objects.requireNonNull(command, "command");
        BodyMeasurement measurement = BodyMeasurement.record(
                command.recordedAt(),
                command.weightKg(),
                command.heightMeters(),
                command.waistCm(),
                command.chestCm(),
                command.armCm(),
                command.thighCm(),
                command.bodyFatPercentage(),
                command.notes()
        );

        boolean duplicateExists = bodyMeasurementRepository.findByRecordedAt(measurement.getRecordedAt()).stream()
                .anyMatch(existing -> existing.hasSameValuesAs(measurement));
        if (duplicateExists) {
            throw new ConflictException("An identical body measurement already exists.");
        }

        return bodyMeasurementRepository.save(measurement);
    }

    @Transactional(readOnly = true)
    public List<BodyMeasurement> listBodyMeasurements() {
        return bodyMeasurementRepository.findAllOrderByRecordedAtAsc();
    }

    @Transactional(readOnly = true)
    public EvolutionSummary getEvolutionSummary(LocalDate from, LocalDate to) {
        boolean hasPeriod = from != null || to != null;
        if (hasPeriod) {
            if (from == null || to == null) {
                throw new InvalidRequestException("Both 'from' and 'to' parameters must be provided together.");
            }
            if (from.isAfter(to)) {
                throw new InvalidRequestException("The 'from' date must not be after the 'to' date.");
            }

            List<BodyMeasurement> periodMeasurements =
                    bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(from, to);
            if (periodMeasurements.size() < 2) {
                throw new DomainException(
                        "At least two body measurements are required in the selected period to calculate evolution."
                );
            }

            BodyMeasurement start = periodMeasurements.getFirst();
            BodyMeasurement end = periodMeasurements.getLast();
            return new EvolutionSummary(from, to, start, end, end.compareWith(start));
        }

        List<BodyMeasurement> history = bodyMeasurementRepository.findAllOrderByRecordedAtAsc();
        if (history.size() < 2) {
            throw new DomainException(
                    "At least two body measurements are required to calculate evolution."
            );
        }

        BodyMeasurement start = history.get(history.size() - 2);
        BodyMeasurement end = history.getLast();
        return new EvolutionSummary(
                start.getRecordedAt(),
                end.getRecordedAt(),
                start,
                end,
                end.compareWith(start)
        );
    }
}
