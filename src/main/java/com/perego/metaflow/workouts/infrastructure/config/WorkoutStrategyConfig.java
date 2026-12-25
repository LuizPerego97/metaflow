package com.perego.metaflow.workouts.infrastructure.config;

import com.perego.metaflow.workouts.domain.strategy.CardioVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.HypertrophyVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.StrengthVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.VolumeCalculationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers pure domain volume calculation strategies as Spring-managed singleton beans,
 * keeping the {@code domain} package completely free of framework annotations.
 */
@Configuration
public class WorkoutStrategyConfig {

    @Bean
    public VolumeCalculationStrategy hypertrophyVolumeStrategy() {
        return new HypertrophyVolumeStrategy();
    }

    @Bean
    public VolumeCalculationStrategy strengthVolumeStrategy() {
        return new StrengthVolumeStrategy();
    }

    @Bean
    public VolumeCalculationStrategy cardioVolumeStrategy() {
        return new CardioVolumeStrategy();
    }
}
