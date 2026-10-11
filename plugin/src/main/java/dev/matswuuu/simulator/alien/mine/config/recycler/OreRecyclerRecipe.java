package dev.matswuuu.simulator.alien.mine.config.recycler;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class OreRecyclerRecipe {

    @NotBlank
    private String inputItemName;
    @NotBlank
    private String outputItemName;
    @NotNull
    private BigNumber outputItemCount = new BigNumber(1);
    @DurationMin(seconds = 0)
    private Duration processDuration;

}
