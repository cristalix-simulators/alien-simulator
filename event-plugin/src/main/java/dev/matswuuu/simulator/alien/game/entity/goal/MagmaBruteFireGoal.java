package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import dev.matswuuu.simulator.alien.game.entity.mobs.MagmaBrute;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.Blocks;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.IBlockData;
import net.minecraft.server.v1_12_R1.Material;
import net.minecraft.server.v1_12_R1.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Owns the {@link MagmaBrute}'s fire: where it is placed, and when it is cleaned up again.
 *
 * <p>Fire is placed in two ways. {@link MagmaBrute#B(net.minecraft.server.v1_12_R1.Entity)}
 * calls {@link #ignite(double, double, double)} on every successful melee hit, and this goal's
 * {@link #updateTask()} does the same on a cooldown while the brute has a target, so a sustained
 * fight keeps laying burning ground rather than igniting only on the first swing.
 *
 * <p>Every placed block is recorded in a {@code Map<Long, Integer>} keyed by the packed block
 * position ({@link BlockPosition#asLong()}) and valued with the {@link MagmaBrute#ticksLived}
 * tick at which it expires. {@link #expireFire()} is driven from the mob's
 * {@code tickAbilities()} — deliberately not from the goal — so cleanup keeps running even when
 * the goal is not currently scheduled, for instance while the brute walks back to its victim.
 *
 * <p>All block access is plain NMS. Note that {@code org.bukkit.Material} is never imported:
 * the only {@code Material} on this class is the NMS one, and Bukkit's is never needed.
 */
public class MagmaBruteFireGoal extends AlienGoal {

    /**
     * Ticks between the periodic ignitions performed by {@link #updateTask()}. One second, so a
     * brute that is chasing a target trails a continuous burning patch instead of one sparse ring.
     */
    private static final int IGNITE_COOLDOWN_TICKS = 20;

    /**
     * Flag mask for {@link World#setTypeAndData(BlockPosition, IBlockData, int)}: bit 0 updates
     * neighbours, bit 1 notifies clients. Fire is a purely visual, world-visible effect, so both
     * are wanted.
     */
    private static final int BLOCK_UPDATE_FLAGS = 3;

    /**
     * How far above the target's own block the ground search starts, in blocks. One block up is
     * the air layer a standing entity occupies.
     */
    private static final int SEARCH_ABOVE = 1;

    /**
     * How far below the target's own block the ground search reaches, in blocks. Two is enough to
     * find the floor of a one-block dip without tunnelling into a cave below the arena floor.
     */
    private static final int SEARCH_BELOW = 2;

    private final MagmaBrute brute;
    private final int fireRadius;
    private final int fireDurationTicks;

    /**
     * Packed block position to the tick at which that fire block must be removed.
     */
    private final Map<Long, Integer> placedFire = new HashMap<>();

    /**
     * Ticks remaining before {@link #updateTask()} ignites again.
     */
    private int cooldown;

    /**
     * @param brute           the mob this goal drives
     * @param fireRadius      horizontal radius, in blocks, around the point that is ignited
     * @param fireDurationTicks how long each placed fire block survives, in ticks
     */
    public MagmaBruteFireGoal(MagmaBrute brute, int fireRadius, int fireDurationTicks) {
        this.brute = brute;
        this.fireRadius = Math.max(0, fireRadius);
        this.fireDurationTicks = Math.max(1, fireDurationTicks);

        // See AlienGoal.FREE_MUTEX_BIT for why a custom ability goal must avoid the low bits the
        // shared goal set already claims. PathfinderGoalSelector.b(item) reaches its pairwise mutex
        // test for any candidate that does not strictly win on priority, so a shared bit with a goal
        // at the same or a better priority blocks this goal outright rather than merely losing the
        // contest. Bit 3 is PathfinderGoalMeleeAttack's and melee is installed at priority 2, better
        // than this goal's 3 — so sharing bit 3 would mean the fire goal can never start while melee
        // is running, which is most of a tower-defense round. (The one check b(item) runs before
        // priorities is b(mask), (g & mask) > 0, but g is a suppression mask written only by the
        // leash and mount paths, not a summary of the running set, so it says nothing about whether
        // another goal claims a bit.) Running alongside melee is safe: bit 8 collides with nothing,
        // both only write blocks, and neither touches the brute's own state.
        setMutexBits(AlienGoal.FREE_MUTEX_BIT);
    }

    @Override
    public boolean shouldStart() {
        return this.brute.isAlive() && this.brute.getGoalTarget() != null;
    }

    @Override
    public void startExecuting() {
        this.cooldown = 0;
    }

    @Override
    public void updateTask() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        EntityLiving target = this.brute.getGoalTarget();
        if (target == null) {
            return;
        }

        ignite(target.locX, target.locY, target.locZ);
        this.cooldown = IGNITE_COOLDOWN_TICKS;
    }

    /**
     * Places fire on the ground within {@link #fireRadius} blocks of the given point, and records
     * each placement so {@link #expireFire()} can take it away again.
     *
     * <p>Fire is only placed on a block that is currently air and whose supporting block is
     * neither air nor liquid, so solid terrain is never replaced and the effect stays a burning
     * ground layer rather than a cloud of floating fire.
     *
     * @param x the centre of the area to ignite
     * @param y the vertical reference, normally the igniter's feet level
     * @param z the centre of the area to ignite
     */
    public void ignite(double x, double y, double z) {
        World world = this.brute.getWorld();
        if (world == null) {
            return;
        }

        IBlockData fire = Blocks.FIRE.getBlockData();
        int expiry = this.brute.ticksLived + this.fireDurationTicks;
        int centreX = floor(x);
        int centreY = floor(y);
        int centreZ = floor(z);

        for (int offsetX = -this.fireRadius; offsetX <= this.fireRadius; offsetX++) {
            for (int offsetZ = -this.fireRadius; offsetZ <= this.fireRadius; offsetZ++) {
                BlockPosition ground = findGroundBelow(world, centreX + offsetX, centreZ + offsetZ,
                        centreY + SEARCH_ABOVE, centreY - SEARCH_BELOW);
                if (ground == null) {
                    continue;
                }
                if (world.setTypeAndData(ground, fire, BLOCK_UPDATE_FLAGS)) {
                    this.placedFire.put(ground.asLong(), expiry);
                }
            }
        }
    }

    /**
     * Removes every recorded fire block whose lifetime has run out. Called once per tick by the
     * owning mob.
     *
     * <p>A block is only restored to air while it is still fire. If a player or another mob has
     * changed it in the meantime, the change is left alone and the entry is simply forgotten.
     */
    public void expireFire() {
        if (this.placedFire.isEmpty()) {
            return;
        }

        World world = this.brute.getWorld();
        if (world == null) {
            this.placedFire.clear();
            return;
        }

        int now = this.brute.ticksLived;
        Iterator<Map.Entry<Long, Integer>> entries = this.placedFire.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Long, Integer> entry = entries.next();
            if (entry.getValue() > now) {
                continue;
            }

            BlockPosition position = BlockPosition.fromLong(entry.getKey());
            if (world.getType(position).getBlock() == Blocks.FIRE) {
                world.setTypeAndData(position, Blocks.AIR.getBlockData(), BLOCK_UPDATE_FLAGS);
            }
            entries.remove();
        }
    }

    /**
     * Scans one column for the air block that directly rests on ground.
     *
     * <p>The scan walks down from {@code topY} and stops at the first non-air block, which is by
     * definition the ground — so the block immediately above it is the only place fire can sit.
     *
     * @param world the world to read
     * @param x     the column's block x
     * @param z     the column's block z
     * @param topY  the highest block y to consider
     * @param bottomY the lowest block y to consider
     * @return the position to place fire at, or {@code null} when the column has no suitable
     *         air-over-ground block in range
     */
    private BlockPosition findGroundBelow(World world, int x, int z, int topY, int bottomY) {
        for (int y = topY; y >= bottomY; y--) {
            BlockPosition position = new BlockPosition(x, y, z);
            if (!isAir(world.getType(position))) {
                return null;
            }
            if (isGround(world.getType(position.down()))) {
                return position;
            }
        }
        return null;
    }

    /**
     * @param data the block data to test
     * @return whether the block is air, and therefore safe to replace with fire
     */
    private static boolean isAir(IBlockData data) {
        return data.getMaterial() == Material.AIR;
    }

    /**
     * @param data the block data to test
     * @return whether the block can hold fire on top of it, meaning it is neither air nor liquid
     */
    private static boolean isGround(IBlockData data) {
        Material material = data.getMaterial();
        return material != Material.AIR && !material.isLiquid();
    }

    /**
     * @param value a double coordinate
     * @return the block coordinate containing it
     */
    private static int floor(double value) {
        int block = (int) value;
        return value < block ? block - 1 : block;
    }

}
