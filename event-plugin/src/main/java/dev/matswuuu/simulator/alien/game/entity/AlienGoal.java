package dev.matswuuu.simulator.alien.game.entity;

import net.minecraft.server.v1_12_R1.PathfinderGoal;

/**
 * Readable base over the obfuscated 1.12.2 goal API.
 *
 * <p>All goal classes live in the root {@code net.minecraft.server.v1_12_R1} package on this
 * server — there is no {@code v1_12_R1.pathfinder} subpackage.
 *
 * <p>{@link PathfinderGoal#a()} is the only abstract method, and it is the one the vanilla goal
 * selector ({@link PathfinderGoalSelector}) invokes directly, so it cannot be left to the named
 * {@code shouldStart()} alias alone.
 *
 * <p>{@code startExecuting()}, {@code updateTask()} and {@code onTaskReset()} are already named
 * in this fork, so subclasses override them directly. The obfuscated delegates {@code c()},
 * {@code d()} and {@code e()} forward to them, which makes overriding the named methods enough.
 *
 * <h2>Choosing a mutex bit</h2>
 * {@link PathfinderGoalSelector} admits a candidate goal only if its bits do not collide. It does
 * so in two places: {@code PathfinderGoalSelector.a(item, item2)} is the pairwise test
 * {@code (h() & h()) == 0}, reached from {@code b(item)} for any candidate that is not strictly
 * better than a running goal — and a candidate with a strictly better priority is admitted outright,
 * because {@link PathfinderGoal#isInterrupting()} defaults to {@code true}. Bit 1 is therefore not
 * absolute protection against a better-priority rival; it is protection against the goals that tie
 * or lose on priority, which is what actually settles the shared set. This is easy to get wrong,
 * because the vanilla goals claim low, densely packed bits:
 *
 * <table border="1">
 *     <caption>Mutex bits claimed by the goals in {@code HostileGoals}</caption>
 *     <tr><th>Goal</th><th>Bit</th></tr>
 *     <tr><td>{@code PathfinderGoalRandomStroll}</td><td>1</td></tr>
 *     <tr><td>{@code PathfinderGoalMoveTowardsTarget}</td><td>1</td></tr>
 *     <tr><td>{@code PathfinderGoalHurtByTarget}</td><td>1</td></tr>
 *     <tr><td>{@code PathfinderGoalNearestAttackableTarget}</td><td>1</td></tr>
 *     <tr><td>{@code PathfinderGoalLookAtPlayer}</td><td>2</td></tr>
 *     <tr><td>{@code PathfinderGoalMeleeAttack}</td><td>3</td></tr>
 *     <tr><td>{@code PathfinderGoalRandomLookaround}</td><td>3</td></tr>
 *     <tr><td>{@code PathfinderGoalFloat}</td><td>4</td></tr>
 * </table>
 *
 * <p>Each of those bits was read off the constant pushed immediately before the {@code a(int)} call
 * in the goal's own constructor bytecode. Not off a method name: {@code javap} prints
 * <em>both</em> {@code public void setMutexBits(int)} and the {@code public void a(int)} alias for
 * the very same method — they are two names for one body, both writing field {@code a} — and
 * {@code h()}, the only reader of the mask, is the {@code a} alias rather than
 * {@code getMutexBits()}. So a name tells you nothing about which overload a goal meant, and the
 * constant in front of the call is the only thing that does.
 *
 * <p>Any custom ability goal that must be able to run <em>alongside</em> the shared set should
 * therefore use {@link #FREE_MUTEX_BIT}, which no vanilla goal claims.
 */
public abstract class AlienGoal extends PathfinderGoal {

    /**
     * A mutex bit that no vanilla goal in this fork claims, for ability goals that need to run
     * concurrently with the shared hostile goal set.
     */
    public static final int FREE_MUTEX_BIT = 8;

    @Override
    public boolean a() {
        return shouldStart();
    }

    /**
     * Decides whether this goal should run.
     *
     * <p>Note that this does double duty as the <em>continuation</em> predicate:
     * {@link PathfinderGoal#b()} also delegates to {@code a()}, and the goal selector
     * re-evaluates it every tick for an already-running goal. A goal that restarts on every
     * transient failure must not reset its cooldown here, or a one-tick interruption will
     * permanently delay the next action.
     *
     * @return whether this goal should start running
     */
    public abstract boolean shouldStart();

}
