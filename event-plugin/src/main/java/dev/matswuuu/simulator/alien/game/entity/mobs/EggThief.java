package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.EggTheftGoal;
import dev.matswuuu.simulator.alien.game.entity.goal.FleeGoal;
import dev.matswuuu.simulator.alien.game.entity.hook.Stealable;
import dev.matswuuu.simulator.alien.game.entity.hook.StealableProvider;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import net.minecraft.server.v1_12_R1.PathfinderGoalFloat;
import net.minecraft.server.v1_12_R1.PathfinderGoalRandomStroll;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Steals a {@link Stealable} from the hosting event, flees with it, carries it until the countdown
 * runs out, rests, and then goes looking for the next one.
 *
 * <p>The mob cycles through three phases, held in {@link State}:
 *
 * <ol>
 *     <li>{@link State#HUNTING} — {@link EggTheftGoal} asks the host {@link StealableProvider}
 *     for the nearest stealable and paths to it.</li>
 *     <li>{@link State#FLEEING} — {@link FleeGoal} runs away from the nearest player while
 *     {@link #tickAbilities()} counts the carry down. Movement speed is multiplied by
 *     {@link #STEAL_SPEED_MULTIPLIER} for the duration.</li>
 *     <li>{@link State#FINISHED} — the carry ended and the host was told. The thief rests for
 *     {@link #REST_TICKS}, then goes back to {@link State#HUNTING}, so one thief keeps stealing for
 *     the whole round instead of standing still once its first countdown runs out.</li>
 * </ol>
 *
 * <h2>Nothing about a thief is persisted</h2>
 * A thief — like every other {@link AbstractEntity} — is deliberately an <em>unregistered</em> NMS
 * subclass, and an unregistered subclass has no save id, so the chunk save writes nothing and the
 * overrides that would write it never run. The chain, all verified against
 * {@code diamondpaper-1.5.4.jar}:
 *
 * <ul>
 *     <li>{@code Entity.d(NBTTagCompound)} — the chunk-save entry — reads {@code getSaveID()} and
 *     returns {@code false} without calling {@code save(tag)} when it is {@code null};</li>
 *     <li>{@code getSaveID()} is {@code final} and returns {@code getMinecraftKeyString()}, which
 *     is filled in by {@code getMinecraftKey()}, which asks
 *     {@code EntityTypes.getKey(Entity)};</li>
 *     <li>that ends in {@code EntityTypes.getName(Class)} → {@code RegistryMaterials.b(Object)},
 *     which is a plain {@code Map.get} on the registry's reverse map and so only ever answers for
 *     a class the server knows. The class-hierarchy fallback that lets an unregistered subclass
 *     borrow its parent's <em>numeric</em> id — {@code InheritedRegistryMaterials.a(Class)}, the
 *     direction the spawn packet uses — has no counterpart in the <em>key</em> direction.</li>
 * </ul>
 *
 * <p>Registering a real save id is rejected by the design: the client has no renderer for an
 * unknown entity id, so the mob would be invisible to every player. Persistence is therefore out of
 * reach for this class, and everything it implies belongs to the hosting event:
 *
 * <ul>
 *     <li>the host owns the thief's lifecycle and has to spawn a fresh one after a chunk unload or
 *     a restart; there is no saved thief to come back;</li>
 *     <li>the host owns the carried item as well. If a thief is removed while carrying one, no
 *     {@link StealableProvider#onDropped(Stealable, Location)} is ever called, so the host has to
 *     resolve the item itself. Nothing here rebuilds a carry from a location — there is no state to
 *     rebuild it from, and a rebuilt carry would carry a {@code null} handle back into the host;</li>
 *     <li>the {@link #STEAL_SPEED_MULTIPLIER} boost is not restored across a reload, and does not
 *     need to be: a re-created thief starts from the profile's movement speed, which is the
 *     unboosted value, so there is nothing to put back.</li>
 * </ul>
 *
 * <h2>No provider means no behaviour</h2>
 * An event with nothing to steal simply never calls
 * {@link AbstractEntity#setStealableProvider(StealableProvider)} — {@code star-expedition} is
 * such an event. {@link #locateStealable(double)} then returns empty, the hunt goal never starts,
 * and the thief wanders. It must idle, not throw.
 *
 * <h2>Goal construction</h2>
 * All three goals are built inside {@link #setupGoals()}, which {@link AbstractEntity}'s
 * constructor calls <em>before</em> any field initialiser of this class runs. The fields are
 * therefore not {@code final} and are not initialised inline; see the field Javadoc.
 *
 * <h2>Priorities and mutex bits</h2>
 * The three movement goals all live on mutex bit 1 — {@link PathfinderGoalRandomStroll} claims it in
 * its own constructor, and {@link EggTheftGoal} and {@link FleeGoal} each claim it explicitly — and
 * the priorities decide which of them gets the mob. {@code
 * PathfinderGoalSelector.b(PathfinderGoalSelectorItem)} only applies the mutex test to a candidate
 * that is not strictly better than a goal already running, so the thief walking to an egg (priority
 * 1) and the thief running for its life (priority 2) both displace the wander (priority 3) instead
 * of the other way round. The wander is therefore what moves a thief that has nothing to do: no
 * provider, no reachable egg, or the rest between two steals.
 *
 * <p>Sharing one bit is the point. Each goal here drives {@code navigation} directly, so two of them
 * running at once means two path requests on the same tick and a mob that walks in two directions at
 * once. {@link PathfinderGoalFloat} keeps bit 4 and runs alongside all three, which is what lets a
 * thief that falls into water swim instead of sinking while it thinks about eggs.
 *
 * <h2>Host callbacks</h2>
 * Every {@link StealableProvider} method is invoked through {@link #invokeHost(String, Runnable)},
 * which contains any {@link RuntimeException} the host throws and reports it through the server
 * logger. A broken host degrades the thief's behaviour, never the server tick.
 */
@Getter
public class EggThief extends AbstractEntity {

    /**
     * Radius, in blocks, the hunt goal searches for a stealable around itself.
     */
    public static final double SEARCH_RADIUS = 24.0D;

    /**
     * Factor applied to {@link GenericAttributes#MOVEMENT_SPEED} for the whole carry, so the
     * thief is visibly faster while it holds the item.
     */
    public static final double STEAL_SPEED_MULTIPLIER = 1.6D;

    /**
     * How long a stolen item may be carried before it is gone, in ticks. 600 ticks is 30 seconds
     * at 20 ticks per second — long enough to run away, short enough that a thief cannot park in
     * a corner and hold the arena hostage.
     */
    public static final int CARRY_DURATION_TICKS = 600;

    /**
     * Distance, in blocks, within which the hunt goal considers the stealable reached and takes
     * it. Not a hitbox test: the thief stops this far short, which reads better than walking into
     * the item to pick it up.
     */
    public static final double STEAL_REACH = 1.5D;

    /**
     * How far, in blocks, the thief tries to get from a player in one flee leg.
     */
    public static final double FLEE_DISTANCE = 24.0D;

    /**
     * How long, in ticks, a thief rests after a carry ended before it starts hunting again. 40
     * ticks is two seconds: long enough for the wander goal to carry it away from where it dropped
     * the item, short enough that a round with eggs on the ground never goes quiet.
     */
    public static final int REST_TICKS = 40;

    /**
     * Path speed multiplier of the wander goal. One is the mob's own movement speed, which is what
     * {@code EntityZombie.r()} gives its own stroll goal, so the thief never visibly sprints while
     * it has nothing better to do.
     */
    private static final double WANDER_SPEED = 1.0D;

    /**
     * Where the thief is in the steal, flee, done cycle.
     */
    public enum State {

        /**
         * Looking for a stealable. The initial state.
         */
        HUNTING,

        /**
         * Carrying a stealable and running from players.
         */
        FLEEING,

        /**
         * The carry ended — expired, or dropped by death. Nothing happens until the rest is over.
         */
        FINISHED
    }

    private State state;

    /**
     * The item currently carried, or {@code null} when not carrying one.
     */
    private Stealable carried;

    /**
     * Ticks left on the carry countdown. Only meaningful while {@link #state} is
     * {@link State#FLEEING}.
     */
    private int carryTicksLeft;

    /**
     * Ticks left of the rest between two steals. Only meaningful while {@link #state} is
     * {@link State#FINISHED}, and never counted down on a thief that died: it is already on its way
     * out of the world, and the host has been told about the item by {@link #onDeath(DamageSource)}.
     */
    private int restTicksLeft;

    /**
     * The movement speed the mob had before the steal boost, restored when the carry ends.
     *
     * <p>Zero doubles as "nothing captured yet". A mob's movement speed is always positive, so
     * zero is not a value that needs restoring, and a zero here can never freeze the mob.
     */
    private double baseMovementSpeed;

    /**
     * The hunt goal. Built in {@link #setupGoals()}, so not {@code final} and not inline-initialised.
     */
    private EggTheftGoal theftGoal;

    /**
     * The flee goal. Built in {@link #setupGoals()}, so not {@code final} and not inline-initialised.
     */
    private FleeGoal fleeGoal;

    /**
     * @param world the world the thief is spawned into
     */
    public EggThief(World world) {
        super(world);
        // Assigned here rather than in a field initialiser: super() already ran setupGoals(),
        // and the field initialisers only run once that call has returned.
        this.state = State.HUNTING;
    }

    @Override
    protected void setupGoals() {
        // No HostileGoals.install(...) here on purpose. A thief that is busy carrying an item
        // must not stop to punch a player, and it must not acquire a target at all. That also
        // rules out the melee, look-at and wander goals HostileGoals brings with it, which is why
        // the wander below is installed by hand.
        this.goalSelector.a(0, new PathfinderGoalFloat(this));

        this.theftGoal = new EggTheftGoal(this, SEARCH_RADIUS);
        this.goalSelector.a(1, this.theftGoal);

        this.fleeGoal = new FleeGoal(this, FLEE_DISTANCE);
        this.goalSelector.a(2, this.fleeGoal);

        // Wander, and wander last: all three movement goals share mutex bit 1 and the lower
        // priority number wins it, so the wander is what moves a thief that has nothing to steal
        // or is resting between steals. It never drags a thief off an egg it is walking to, or out
        // of the run it is making. See the class Javadoc.
        this.goalSelector.a(3, new PathfinderGoalRandomStroll(this, WANDER_SPEED));
    }

    /**
     * Asks the host for the nearest stealable.
     *
     * <p>A missing provider is the normal case for an event with nothing to steal and yields
     * empty rather than an error. A provider that throws, or that returns {@code null} instead of
     * an {@link Optional}, is also reduced to empty.
     *
     * @param radius search radius in blocks
     * @return the stealable to go after, or empty when there is none
     */
    public Optional<Stealable> locateStealable(double radius) {
        StealableProvider provider = getStealableProvider();
        if (provider == null) {
            return Optional.empty();
        }

        Optional<Stealable> found;
        try {
            found = provider.findStealable(this, radius);
        } catch (RuntimeException exception) {
            reportHostFailure("findStealable", exception);
            return Optional.empty();
        }
        return found == null ? Optional.empty() : found;
    }

    /**
     * Takes the stealable the thief has reached and starts the carry.
     *
     * <p>Called by {@link EggTheftGoal} on arrival. The host is notified first so that a throwing
     * host still leaves the thief in a consistent state: carrying, fleeing, and counting down.
     *
     * @param stealable the stealable that was reached
     */
    public void completeTheft(Stealable stealable) {
        if (stealable == null || this.state != State.HUNTING) {
            return;
        }

        StealableProvider provider = getStealableProvider();
        if (provider != null) {
            invokeHost("onStolen", () -> provider.onStolen(stealable));
        }

        this.carried = stealable;
        this.carryTicksLeft = CARRY_DURATION_TICKS;
        this.state = State.FLEEING;
        applyStealSpeedBoost();
    }

    /**
     * Ends the carry because the countdown ran out.
     *
     * <p>The state, the carried item and the movement speed are all settled <em>before</em> the
     * host is told, so a throwing host cannot leave the thief carrying an item it has already
     * been told is gone, and cannot leave it stuck at 3.4x speed forever. The thief rests after
     * this and then goes back to hunting — see {@link #tickRest()}.
     */
    private void expireCarried() {
        Stealable expired = this.carried;
        if (expired == null) {
            this.state = State.FINISHED;
            this.restTicksLeft = REST_TICKS;
            restoreMovementSpeed();
            return;
        }

        this.carried = null;
        this.carryTicksLeft = 0;
        this.state = State.FINISHED;
        this.restTicksLeft = REST_TICKS;
        restoreMovementSpeed();

        StealableProvider provider = getStealableProvider();
        if (provider != null) {
            invokeHost("onExpired", () -> provider.onExpired(expired));
        }
    }

    @Override
    protected void tickAbilities() {
        if (this.state == State.FINISHED) {
            tickRest();
            return;
        }
        if (this.state != State.FLEEING || this.carried == null) {
            return;
        }

        if (--this.carryTicksLeft > 0) {
            return;
        }
        expireCarried();
    }

    /**
     * Counts the rest between two steals down and puts the thief back on the hunt.
     *
     * <p>A thief that died while carrying stays {@link State#FINISHED} for good: the host was
     * already told about the item by {@link #onDeath(DamageSource)}, and the mob is on its way out
     * of the world, so letting it start hunting again would only have it ask the host for an egg it
     * will never reach.
     */
    private void tickRest() {
        if (!isAlive()) {
            return;
        }
        if (--this.restTicksLeft > 0) {
            return;
        }
        this.state = State.HUNTING;
    }

    @Override
    protected void onDeath(DamageSource source) {
        Stealable dropped = this.carried;
        if (dropped == null) {
            return;
        }

        // Cleared first: the same instance must never reach onDropped and onExpired.
        this.carried = null;
        this.carryTicksLeft = 0;
        this.state = State.FINISHED;
        restoreMovementSpeed();

        Location where = getBukkitLocation();
        StealableProvider provider = getStealableProvider();
        if (provider != null) {
            invokeHost("onDropped", () -> provider.onDropped(dropped, where));
        }
    }

    /**
     * Multiplies the current movement speed by {@link #STEAL_SPEED_MULTIPLIER}, remembering the
     * value from before so it can be put back.
     */
    private void applyStealSpeedBoost() {
        double current = getAttributeValue(GenericAttributes.MOVEMENT_SPEED);
        if (this.baseMovementSpeed <= 0.0D) {
            this.baseMovementSpeed = current;
        }
        setAttributeValue(GenericAttributes.MOVEMENT_SPEED, current * STEAL_SPEED_MULTIPLIER);
    }

    /**
     * Puts the pre-boost movement speed back, if one was captured. A no-op after the first
     * restore, and while the thief is not carrying anything.
     */
    private void restoreMovementSpeed() {
        if (this.baseMovementSpeed <= 0.0D) {
            return;
        }
        setAttributeValue(GenericAttributes.MOVEMENT_SPEED, this.baseMovementSpeed);
        this.baseMovementSpeed = 0.0D;
    }

    /**
     * Runs a host callback, containing any {@link RuntimeException} it throws so a broken host
     * cannot break the mob's tick.
     *
     * @param callback the name of the provider method, for the log message
     * @param action   the call to make
     */
    private void invokeHost(String callback, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            reportHostFailure(callback, exception);
        }
    }

    /**
     * @param callback  the provider method that failed
     * @param exception what it threw
     */
    private void reportHostFailure(String callback, RuntimeException exception) {
        logger().log(Level.WARNING, "StealableProvider." + callback
                + " threw for an EggThief; the thief will misbehave but the server keeps running",
                exception);
    }

    /**
     * @return the server logger, reached from the NMS world
     *         ({@code World.getServer()} returns the CraftBukkit server, which has a logger)
     */
    private Logger logger() {
        return this.world.getServer().getLogger();
    }

}
