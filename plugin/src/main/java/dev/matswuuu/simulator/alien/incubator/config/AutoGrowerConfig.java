package dev.matswuuu.simulator.alien.incubator.config;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class AutoGrowerConfig {

    @Min(1)
    private int inputEggsLimit;

}
