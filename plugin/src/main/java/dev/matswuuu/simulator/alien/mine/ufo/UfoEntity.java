package dev.matswuuu.simulator.alien.mine.ufo;

import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.SimpleFakeLivingEntity;
import dev.matswuuu.fakeentity.pathfinding.MovementType;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import ru.cristalix.core.model.BedrockModelParameters;
import ru.cristalix.core.network.packages.autohelper.AutoHelperMessagePackage;

@Slf4j
public class UfoEntity extends SimpleFakeLivingEntity {

    public static final int RETRY_DELAY_TICKS = 100;
    public static final double FLYING_CLEARANCE = 6.0D;
    private static final double FLIGHT_SPEED = 60;

    private final EntityModelDisplay modelDisplay;
    private Location lastTarget;
    private boolean navigationRequested;
    private int navigationRetryTicks;
    private boolean loggedPathfindingFailure;

    public UfoEntity(FakeEntityAPI api,
                     Location location,
                     EntityModelDisplay modelDisplay) {
        super(api, FakeEntityType.of(EntityType.ZOMBIE), location);
        this.modelDisplay = modelDisplay;
        setSpeed(FLIGHT_SPEED);
        setMovementType(MovementType.FLYING);
        setFlyingClearance(FLYING_CLEARANCE);
        setNoGravity(true);
        setSilent(true);
        setNoAI(true);
        setMaxHealth(999);
        setHealth(999);
    }

    @Override
    public void spawn() {
        super.spawn();
        updateCustomNBT(nbt -> {
            if (StringUtils.isNotBlank(modelDisplay.getPath())) {
                nbt.setString(modelDisplay.getVersionNbt(), modelDisplay.getPath());
            }
            if (StringUtils.isNotBlank(modelDisplay.getTexturePath())) {
                nbt.setString(BedrockModelParameters.TEXTURE, modelDisplay.getTexturePath());
            }
            if (StringUtils.isNotBlank(modelDisplay.getAnimation())) {
                nbt.setString(BedrockModelParameters.ANIMATION, modelDisplay.getAnimation());
            }
            return nbt;
        });
    }

    @Override
    public void onTick() {
        if (getNavigator().isActive()) {
            navigationRequested = false;
            navigationRetryTicks = 0;
            loggedPathfindingFailure = false;
        }
    }

    public void navigateTo(Location target, double speed) {
        if (target == null) {
            return;
        }
        boolean sameTarget = lastTarget != null && lastTarget.distanceSquared(target) < 1.0;
        if (sameTarget && getNavigator().isActive()) {
            return;
        }
        if (sameTarget && navigationRequested && navigationRetryTicks++ < RETRY_DELAY_TICKS) {
            return;
        }
        if (sameTarget && navigationRequested && !loggedPathfindingFailure) {
            loggedPathfindingFailure = true;
            log.warn("UFO pathfinding failed to start. entityId={}, location={}, target={}",
                    getEntityId(), getLocation(), target);
        }
        lastTarget = target;
        navigationRequested = true;
        navigationRetryTicks = 0;
        moveTo(target, speed);
    }

    public void stopNavigation() {
        lastTarget = null;
        navigationRequested = false;
        navigationRetryTicks = 0;
        stopMoving();
    }

    public boolean isWithinDistance(Location location, double maxDistance) {
        Location current = getLocation();
        double dx = current.getX() - location.getX();
        double dy = current.getY() - location.getY();
        double dz = current.getZ() - location.getZ();
        return (dx * dx + dy * dy + dz * dz) <= maxDistance * maxDistance;
    }

}
