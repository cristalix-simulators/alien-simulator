package dev.matswuuu.simulator.alien.galacticboss.hydra.config;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.bukkit.entity.EntityType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.List;

@Data
public class HydraConfig {

    @NotBlank
    private String displayName;
    @NotBlank
    private String spawnPoint = "hydra-spawn";
    @NotNull
    private EntityType entityType = EntityType.ZOMBIE;
    @Positive
    private int hitboxSize;
    @Positive
    private double maxHealth;
    @NotNull
    private EntityModelDisplay modelDisplay;
    @NotBlank
    private String spawnAnimation;
    @NotNull
    private Duration spawnDuration;
    @NotNull
    private Duration invulnerableDuration;

    @NotNull
    private Vector leftHeadOffset;
    @NotNull
    private Vector midHeadOffset;
    @NotNull
    private Vector rightHeadOffset;

    @PositiveOrZero
    private int attackPauseMinTicks;
    @Positive
    private int attackPauseMaxTicks;
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double phase2Threshold;
    @PositiveOrZero
    private int comboDelayTicks;
    @PositiveOrZero
    private int comboCooldownTicks;

    @Valid
    @NotNull
    private AtomicSettings atomic;
    @Valid
    @NotNull
    private RailgunSettings railgun;
    @Valid
    @NotNull
    private MissileSettings missile;
    @Valid
    @NotNull
    private VacuumSettings vacuum;
    @Valid
    @NotNull
    private CrossBeamSettings crossBeam;
    @Valid
    @NotNull
    private SummonSettings summon;
    @Valid
    @NotNull
    private RewardSettings reward;

    @Data
    public static class AtomicSettings {

        @Positive
        private int warningTicks;
        @Positive
        private double radius;
        @Positive
        private double damage;
    }

    @Data
    public static class RailgunSettings {

        @Positive
        private int warningTicks;
        @Positive
        private double width;
        @Positive
        private double range;
        @Positive
        private double damage;
    }

    @Data
    public static class MissileSettings {

        @Positive
        private int minCount;
        @Positive
        private int maxCount;
        @Positive
        private double speed;
        @DecimalMin("0.0")
        @DecimalMax("1.0")
        private double turnRate;
        @Positive
        private double directDamage;
        @PositiveOrZero
        private double splashDamage;
        @Positive
        private double splashRadius;
        @Positive
        private int launchIntervalTicks;
        @Positive
        private int lifetimeTicks;
    }

    @Data
    public static class VacuumSettings {

        @Positive
        private int durationTicks;
        @Positive
        private double radius;
        @PositiveOrZero
        private double pullStrength;
        @PositiveOrZero
        private double coreRadius;
        @PositiveOrZero
        private double coreDamagePerSecond;
    }

    @Data
    public static class CrossBeamSettings {

        @Positive
        private int warningTicks;
        @PositiveOrZero
        private int beamPauseTicks;
        @Positive
        private double width;
        @Positive
        private double range;
        @Positive
        private double damage;
    }

    @Data
    public static class SummonSettings {

        @Positive
        private int minCount;
        @Positive
        private int maxCount;
        @NotNull
        private EntityType parasiteType;
        @Positive
        private double parasiteMaxHealth;
        @PositiveOrZero
        private double parasiteDamage;
        @Positive
        private double parasiteMovementSpeed;
        @DecimalMin("0.0")
        @DecimalMax("1.0")
        private double damageReduction;
        @Positive
        private int cooldownTicks;
        private EntityModelDisplay parasiteModel;
    }

    @Data
    public static class RewardSettings {

        @PositiveOrZero
        private int participationPoints;
        @NotNull
        @NotEmpty
        private List<Integer> topPlaceBonuses;
    }

}
