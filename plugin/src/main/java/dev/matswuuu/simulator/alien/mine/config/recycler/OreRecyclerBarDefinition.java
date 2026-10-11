package dev.matswuuu.simulator.alien.mine.config.recycler;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OreRecyclerBarDefinition {

    @Size(min = 2, max = 2)
    private double[] size;
    @NotBlank
    private String location;

}
