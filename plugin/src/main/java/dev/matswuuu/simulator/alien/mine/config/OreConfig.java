package dev.matswuuu.simulator.alien.mine.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.alien.mine.config.evolite.EvoliteDefinition;
import dev.matswuuu.simulator.alien.mine.config.pickaxe.OrePickaxeDefinition;
import dev.matswuuu.simulator.alien.mine.config.rawitem.RawOreItemDefinition;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerProperties;
import dev.matswuuu.simulator.alien.mine.config.ufo.UfoDefinition;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.*;

@Data
public class OreConfig implements GameObjectConfig {

    @NotNull
    private Set<OreDefinition> ores = Collections.emptySet();
    @NotNull
    private Set<RawOreItemDefinition> rawOres = Collections.emptySet();
    @NotEmpty
    private Set<OrePickaxeDefinition> pickaxes;
    @NotNull
    private Set<UfoDefinition> ufos = Collections.emptySet();
    @NotNull
    private Set<EvoliteDefinition> evolites = Collections.emptySet();
    @NotNull
    private Set<MineRefresherDefinition> mineRefreshers = Collections.emptySet();
    @NotNull
    private OreRecyclerProperties recycler;
    @Max(1)
    @Min(0)
    private double offlineRecyclingPercent;
    @Max(1)
    @Min(0)
    private double mineralDoublerChance;
    private SoundProperties oreMineSound;
    private SoundProperties addInputOresSound;
    private SoundProperties successRecycleSound;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        var definitions = new HashSet<GameObjectDefinition<?>>();
        definitions.addAll(ores);
        definitions.addAll(rawOres);
        definitions.addAll(pickaxes);
        definitions.addAll(ufos);
        definitions.addAll(evolites);
        definitions.addAll(mineRefreshers);
        return definitions;
    }

}
