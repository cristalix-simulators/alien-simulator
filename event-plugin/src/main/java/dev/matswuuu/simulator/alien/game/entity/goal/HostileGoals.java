package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.PathfinderGoalFloat;
import net.minecraft.server.v1_12_R1.PathfinderGoalHurtByTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalLookAtPlayer;
import net.minecraft.server.v1_12_R1.PathfinderGoalMeleeAttack;
import net.minecraft.server.v1_12_R1.PathfinderGoalMoveTowardsTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalNearestAttackableTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalRandomLookaround;
import net.minecraft.server.v1_12_R1.PathfinderGoalRandomStroll;
import net.minecraft.server.v1_12_R1.PathfinderGoalSelector;

import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * The vanilla goal set shared by every hostile alien, so the mobs do not each hand-assemble it.
 *
 * <p>Priorities follow {@code EntityZombie.r()}: float, attack, wander, look, then the target
 * selector. The ranged set puts an approach goal in the slot the melee set uses for
 * {@code PathfinderGoalMeleeAttack}, because that is the only half of melee the ranged mobs still
 * need. No casts to {@code EntityCreature} are needed — {@code AbstractEntity} extends
 * {@code EntityZombie}, which extends {@code EntityMonster}, which extends
 * {@code EntityCreature}.
 */
public final class HostileGoals {

    /**
     * Path speed handed to {@link PathfinderGoalMoveTowardsTarget}. One is the vanilla value for a
     * full-speed approach and is the same figure the stroll goal is installed with, so the pair
     * reads as "walk at your own speed" rather than "sprint at the target, then crawl". Verified on
     * {@code NavigationAbstract.a(PathEntity, double)}: the argument is stored in the field
     * {@code NavigationAbstract.d}, so the mob's approach speed is this value rather than being
     * derived from {@code GenericAttributes.MOVEMENT_SPEED}.
     */
    private static final double APPROACH_SPEED = 1.0D;

    /**
     * Distance band, in blocks, inside which the ranged approach goal stops closing. Eight is
     * inside the firing range of both ranged mobs and well outside the ifrit's hold-fire radius,
     * so a ranged mob settles into a shooting position instead of walking into melee. Verified on
     * {@code PathfinderGoalMoveTowardsTarget}: {@code a()} refuses to start while the target is
     * nearer than this, and {@code b()} stops once the target is inside it, compared against
     * {@code Entity.h(Entity)}, which is the squared distance.
     */
    private static final float APPROACH_RANGE = 8.0F;

    private HostileGoals() {
    }

    /**
     * Installs melee-capable hostile goals.
     *
     * @param mob the mob to wire
     */
    public static void install(AbstractEntity mob) {
        mob.goalSelector.a(0, new PathfinderGoalFloat(mob));
        mob.goalSelector.a(2, new PathfinderGoalMeleeAttack(mob, 1.0D, true));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll(mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget(mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                mob, EntityHuman.class, true));
    }

    /**
     * Installs hostile goals without melee, for mobs that attack at range.
     *
     * <p>Dropping the melee goal drops its approach with it, so the set installs
     * {@link PathfinderGoalMoveTowardsTarget} in its place. Without it the mob acquired a target
     * out to its 32-block follow range and then never moved: {@code PathfinderGoalRandomStroll}
     * only picks a random nearby point, so a player 25 blocks away was a "target" that was never
     * engaged, and the mob only punished people who walked into its range.
     *
     * <p>Priority 2 is the slot {@link #install(AbstractEntity)} gives the melee attack, and it
     * beats the firing goals the mobs add at priority 3: the mob is evaluated for closing the gap
     * first and for shooting second. The two still run <em>together</em> rather than one excluding
     * the other, because the approach goal takes mutex bit 1 and the firing goals take bit 2 —
     * {@code PathfinderGoalSelector.b(PathfinderGoalSelectorItem)} falls through to the mutex test
     * for a candidate that is not strictly better, and {@code PathfinderGoal.isInterrupting()}
     * defaults to {@code true}, so the better-priority candidate is admitted outright. A mob
     * therefore keeps shooting while it walks, exactly as a vanilla zombie keeps walking while it
     * swings.
     *
     * <p>The firing range belongs to the mob's own firing goal rather than here, so this method
     * takes no distance parameter.
     *
     * @param mob the mob to wire
     */
    public static void installRanged(AbstractEntity mob) {
        mob.goalSelector.a(0, new PathfinderGoalFloat(mob));
        mob.goalSelector.a(2, new PathfinderGoalMoveTowardsTarget(
                mob, APPROACH_SPEED, APPROACH_RANGE));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll(mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget(mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                mob, EntityHuman.class, true));
    }

    /**
     * Replaces the whole target goal set with a single {@link AlienTargetGoal}, for events where
     * aliens march on a structure instead of hunting players.
     *
     * <p>The movement goals from {@link #install(AbstractEntity)} are left alone; only
     * {@code targetSelector} is cleared. Calling this on a mob built by
     * {@link dev.matswuuu.simulator.alien.game.entity.mobs.EggThief}, whose {@code setupGoals()}
     * installs no target goals at all, would silently turn a thief into a tower attacker — callers
     * must skip mobs with an empty target selector.
     *
     * <p>The goal registers itself as the mob's damage listener, because it is the thing that
     * consumes the event: retaliation is rung 1 of its target ladder, so a goal installed without
     * this line would be permanently silent about players hurting the mob, which is the one lever
     * players have for peeling it off the tower.
     *
     * <p>Safe to call on a mob that has already ticked. {@code clear()} alone would not be:
     * {@code PathfinderGoalSelector.clear()} empties only the registered set {@code b}, leaving the
     * running set {@code c} intact, so a previously running vanilla goal would stay in {@code c}
     * with its running flag still set, keep ticking, and keep re-asserting
     * {@code setGoalTarget(player, …)} every tick with no registered goal left to reset it — an
     * unstoppable and entirely silent re-target. All three fields are public, so all three are
     * cleared here. The running set is the field that carries the bug; {@code g} is cleared with it
     * for completeness, since it is public mutable state whose only writers in this fork are the
     * leash branch of {@code EntityCreature.cZ()} and the mount checks in
     * {@code EntityInsentient.B_()}, and both of those pass {@code goalSelector} — so
     * {@code targetSelector.g} is already permanently {@code 0} and this line is defensive rather
     * than load-bearing.
     *
     * <p>Each evicted goal is reset inside its own {@code try}/{@code catch}. {@code d()} is a
     * virtual call into whatever goal happens to be registered — and for a vanilla target goal that
     * is {@code PathfinderGoalTarget.d()}, which reaches
     * {@code setGoalTarget(null, FORGOT_TARGET, true)} and therefore fires
     * {@code EntityTargetLivingEntityEvent} into third-party plugin code. This method mutates the
     * selector in stages, so an escape from that loop would strand the mob with an empty registered
     * goal set, a half-drained running set, no damage listener and no {@link AlienTargetGoal} at
     * all — the exact state this method exists to prevent, and silently, because the throw would
     * surface somewhere else entirely. Same policy as {@link AbstractEntity#damageEntity}: contain
     * it, log it at {@code SEVERE}, and carry on so the installation still completes.
     *
     * @param mob           the mob to steer
     * @param towerSupplier supplies the structure to attack, or {@code null} when there is none
     */
    public static void installTowerTargeting(AbstractEntity mob,
                                             Supplier<? extends EntityLiving> towerSupplier) {
        mob.targetSelector.clear();
        // PathfinderGoalSelector.a(PathfinderGoal) is the proper removal path — it clears the
        // item's running flag, calls PathfinderGoal.d() and unregisters it — but it scans the
        // registered set b, which clear() has just emptied, and it stops at the first match. So
        // walk the running set directly and reset each evicted goal by hand before dropping the
        // items. Skipping this leaves mob.getGoalTarget() pointing at the old player until
        // AlienTargetGoal.startExecuting() runs, up to three ticks later. The running flag does not
        // need clearing here because the items themselves are discarded. d() is contained per goal
        // so that one misbehaving reset cannot abort the installation steps below it.
        for (PathfinderGoalSelector.PathfinderGoalSelectorItem item : mob.targetSelector.c) {
            try {
                item.a.d();
            } catch (RuntimeException e) {
                mob.world.getServer().getLogger()
                        .log(Level.SEVERE, "Alien target goal reset threw for " + mob, e);
            }
        }
        mob.targetSelector.c.clear();
        mob.targetSelector.g = 0;
        AlienTargetGoal goal = new AlienTargetGoal(mob, towerSupplier);
        mob.setDamageListener(goal);
        mob.targetSelector.a(1, goal);
    }

}
