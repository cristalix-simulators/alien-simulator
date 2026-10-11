package dev.matswuuu.simulator.alien.mine.config;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.bukkit.Material;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

@Data
public class OreDefinition implements GameObjectDefinition<Ore> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @DurationMin(seconds = 1)
    private Duration respawnInterval;
    @Min(0)
    private float hardness;
    @NotEmpty
    private Map<String, BigNumber> loot;
    @NotEmpty
    private Set<Material> materials;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return "";
    }

}
