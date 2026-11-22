package dev.matswuuu.simulator.alien.alien;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.*;

@Data
public class Alien implements IdentifiableGameObject, HasRarity, HasStats {

    public static final String TYPE = "alien";

    @SerializedName("id")
    private UUID id;
    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("productionAmount")
    private BigNumber productionAmount;
    @SerializedName("evolutions")
    private Set<AlienEvolution> evolutions = new LinkedHashSet<>();
    @SerializedName("rawStats")
    private Set<Stat> rawStats = new LinkedHashSet<>();
    @SerializedName("tier")
    private int tier;
    /**
     * A locked alien is never merged, neither manually nor automatically.
     */
    @SerializedName("locked")
    private boolean locked;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarity.super.getExtraDescription());
        extraDescription.add(SimulatorI18n.of(AlienI18n.ALIEN_TIER, NumberUtils.toRoman(getTier())));
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public Collection<Stat> getStats() {
        Map<String, Stat> stats = new HashMap<>();
        for (Stat stat : this.rawStats) {
            stats.put(stat.getName(), stat.copy());
        }

        for (AlienEvolution evolution : evolutions) {
            for (Stat stat : evolution.getStats()) {
                Stat existing = stats.get(stat.getName());
                if (existing != null && existing.canMerge(stat)) {
                    existing.merge(stat);
                } else {
                    stats.put(stat.getName(), stat.copy());
                }
            }
        }

        return stats.values();
    }

    @Override
    public Collection<Stat> getRawStats() {
        return rawStats;
    }

    public boolean canMerge(Alien other) {
        if (isLocked() || other.isLocked()) {
            return false;
        }
        if (!Objects.equals(getName(), other.getName())) {
            return false;
        }
        if (getTier() != other.getTier()) {
            return false;
        }
        return getRarity() == other.getRarity();
    }

}
