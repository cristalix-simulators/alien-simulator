package dev.matswuuu.simulator.alien.egg;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.time.Duration;
import java.util.*;

@Data
public class AlienEgg implements IdentifiableGameObject, HasRarity {

    public static final String TYPE = "egg";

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
    @SerializedName("growDuration")
    private Duration growDuration;
    @SerializedName("alien")
    private AlienDefinition alien;
    @SerializedName("evolutions")
    private Set<AlienEvolutionDefinition> evolutions = new HashSet<>();
    @SerializedName("evolutionRange")
    private IntRange evolutionRange;
    @SerializedName("skipGrowPrice")
    private IntRange skipGrowPrice;
    /** World ids the egg may be placed in. An empty set allows every world. */
    @SerializedName("placementAllowedWorlds")
    private Set<String> placementAllowedWorlds = new HashSet<>();

    @SerializedName("growMillis")
    private long growMillis;

    public static double getGrowProgress(long startTime, long endTime) {
        if (startTime == 0 || endTime == 0) {
            return 0;
        }

        long elapsed = System.currentTimeMillis() - startTime;
        double progress = (double) elapsed / (endTime - startTime);
        return Math.max(0, Math.min(1, progress));
    }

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
        extraDescription.addAll(alien.getDisplayStats());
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

    public long getGrowStartTime() {
        return System.currentTimeMillis() - growMillis;
    }

    public long getGrowEndTime(long startTime) {
        return startTime + getGrowDuration().toMillis();
    }

    public long getGrowEndTime() {
        return getGrowStartTime() + getGrowDuration().toMillis();
    }

    public double getGrowProgress(long startTime) {
        return getGrowProgress(startTime, getGrowEndTime(startTime));
    }

    public double getGrowProgress() {
        return getGrowProgress(getGrowStartTime());
    }

    public double getBaseWorkSeconds(long startTime) {
        return Math.max(0, System.currentTimeMillis() - startTime) / 1000D;
    }

    public int getCurrentSkipGrowPrice(long startTime) {
        double baseGrowSeconds = getGrowDuration().toMillis() / 1000D;
        double baseWork = getBaseWorkSeconds(startTime);
        if (baseWork >= baseGrowSeconds) {
            return 0;
        }

        double remainingFraction = Math.max(0, Math.min(1, (baseGrowSeconds - baseWork) / baseGrowSeconds));
        IntRange skipGrowPrice = getSkipGrowPrice();
        return Math.max(skipGrowPrice.getMin(), (int) Math.ceil(skipGrowPrice.getMax() * remainingFraction));
    }

    public int getCurrentSkipGrowPrice() {
        return getCurrentSkipGrowPrice(getGrowStartTime());
    }

    public boolean isPlacementAllowed(String worldId) {
        return placementAllowedWorlds.isEmpty() || placementAllowedWorlds.contains(worldId);
    }

}
