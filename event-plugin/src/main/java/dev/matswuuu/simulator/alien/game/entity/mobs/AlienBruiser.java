package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.World;

/**
 * Melee alien built around brute force: it hits hard enough to throw a victim back and to burn
 * away the victim's sprint.
 *
 * <p>Unlike {@link MagmaBrute} this mob keeps no state of its own — every effect is derived from
 * the hit that just landed — so it needs no goal beyond the shared hostile set.
 */
public class AlienBruiser extends AbstractEntity {

    /**
     * Knockback applied to the victim, as a fraction of the normalised push direction.
     */
    private static final double KNOCKBACK_STRENGTH = 1.0D;

    /**
     * Exhaustion added to a human victim per hit. {@code 0.1F} is the vanilla cost of one tick of
     * sprinting, so a single hit costs a sprinting player roughly a second of sprint.
     */
    private static final float EXHAUSTION_PER_HIT = 0.1F;

    /**
     * Vertical component of the knockback, matching the vanilla upward kick.
     */
    private static final double KNOCKBACK_LIFT = 0.35D;

    /**
     * Below this squared horizontal distance the bruiser and its victim are treated as coincident
     * and no direction can be derived, so a zero vector is used instead of a normalised one.
     */
    private static final double COINCIDENT_DISTANCE_SQUARED = 1.0E-4D;

    public AlienBruiser(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.install(this);
    }

    /**
     * Vanilla melee entry point, extended with knockback and exhaustion.
     *
     * @param target the entity being attacked
     * @return whether the hit landed; the effects apply only on a landed hit
     */
    @Override
    public boolean B(Entity target) {
        boolean hit = super.B(target);
        if (!hit) {
            return false;
        }

        knockback(target);

        // foodData is server-side NMS state with no Bukkit API, so it can only be reached here.
        if (target instanceof EntityHuman human) {
            human.foodData.exhaustionLevel += EXHAUSTION_PER_HIT;
        }
        return true;
    }

    /**
     * Pushes the victim directly away from this mob, with a slight upward lift.
     *
     * @param target the entity being pushed
     */
    private void knockback(Entity target) {
        double dx = target.locX - this.locX;
        double dz = target.locZ - this.locZ;
        double lengthSquared = dx * dx + dz * dz;

        if (lengthSquared < COINCIDENT_DISTANCE_SQUARED) {
            dx = 0.0D;
            dz = 0.0D;
        } else {
            double length = Math.sqrt(lengthSquared);
            dx /= length;
            dz /= length;
        }

        // Entity.f(double, double, double) is the vanilla knockback method, renamed in this fork.
        target.f(dx * KNOCKBACK_STRENGTH, KNOCKBACK_LIFT, dz * KNOCKBACK_STRENGTH);
    }

}
