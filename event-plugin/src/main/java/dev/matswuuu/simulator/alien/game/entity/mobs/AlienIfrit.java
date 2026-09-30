package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.FireballGoal;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import net.minecraft.server.v1_12_R1.World;

/**
 * Ranged alien that fires burning fireballs at players from a distance.
 *
 * <p>Its only attack is {@link FireballGoal}, so the vanilla goal set is installed without a
 * melee goal. Everything else — follow range, health, speed, model and display name — is
 * supplied externally through {@link #applyProfile}.
 */
public class AlienIfrit extends AbstractEntity {

    /**
     * Priority of the firing goal. Lower runs first and takes the goal mutex; 3 sits above the
     * wander/look goals installed by {@link HostileGoals} so aiming beats idling.
     */
    private static final int FIREBALL_GOAL_PRIORITY = 3;

    /**
     * Created inside {@link #setupGoals()} rather than in a field initialiser, because
     * {@code setupGoals()} is invoked from the {@code AbstractEntity} constructor body, which
     * runs before any subclass field initialiser.
     */
    private FireballGoal fireballGoal;

    /**
     * @param world the world to spawn this mob in
     */
    public AlienIfrit(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.installRanged(this);
        this.fireballGoal = new FireballGoal(this);
        this.goalSelector.a(FIREBALL_GOAL_PRIORITY, this.fireballGoal);
    }

    /**
     * @return the firing goal, or {@code null} if {@link #setupGoals()} has not run yet
     */
    public FireballGoal getFireballGoal() {
        return this.fireballGoal;
    }

}
