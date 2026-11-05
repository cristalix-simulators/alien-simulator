package dev.matswuuu.simulator.alien.alien;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;

import java.util.*;

@Data
public class AlienEvolution implements
        IdentifiableGameObject,
        HasRarity,
        HasStats,
        Comparable<AlienEvolution> {

    @SerializedName("id")
    private UUID id;
    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("rawStats")
    private Set<Stat> rawStats = new LinkedHashSet<>();
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("tier")
    private int tier = 1;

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
        return "";
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarity.super.getExtraDescription());
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public Set<Stat> getStats() {
        return rawStats;
    }

    @Override
    public Collection<Stat> getRawStats() {
        return rawStats;
    }

    @Override
    public int compareTo(AlienEvolution o) {
        return getRarity().compareTo(o.getRarity());
    }

}
