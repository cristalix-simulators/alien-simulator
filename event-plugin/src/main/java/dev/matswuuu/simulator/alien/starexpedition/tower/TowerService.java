package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.config.ConfigSupplier;
// Known, deliberate coupling: an arena-agnostic FX helper would belong in a shared package, but
// extracting one is a refactor of the shipped galactic-boss event, which shares this helper.
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayer;
import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.ToastMessage;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import net.minecraft.server.v1_12_R1.EntityLiving;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Owns the tower's arrival, its health readout, and the round-ending consequences of its fall.
 *
 * <p>Modelled on {@code HydraService}, down to the {@code WorldText} label, the toast helper and the
 * delayed hand-off to {@code EventLifecycleService#end()}. There is no game-start hook on the
 * arena, so {@link #tick()} polls {@code arena.getGameState()} exactly as the hydra does.
 *
 * <p>There is exactly one tower per arena instance, so this holds at most one {@link TowerEntity}
 * and no collection of them.
 */
public class TowerService {

    /**
     * Ticks between the tower falling and the arena ending. Matches
     * {@code HydraService#END_DELAY_TICKS}: long enough for the players to watch the leaderboard
     * drop, short enough not to drag the round out.
     *
     * <p>Genuinely ticks, by the same reasoning as {@link #currentTick}:
     * {@code EventContext#after(long, Consumer)} forwards its delay straight to
     * {@code BukkitRunnable#runTaskLater(Plugin, long)}, i.e. to {@code runTaskLater} on the Bukkit
     * scheduler, whose unit is a 50 ms tick. So 100 ticks is 5 s.
     */
    private static final long END_DELAY_TICKS = 100L;

    /**
     * Distinct key so the tower's label is never confused with the hydra's if both arenas are ever
     * loaded in one server.
     */
    private static final String HEALTH_LABEL_KEY = "star-expedition-tower";

    private final StarExpeditionArena arena;
    private final EventWorldService worldService;
    private final EventLifecycleService lifecycleService;
    private final ConfigSupplier<TowerConfig> config;
    private final AlienSpawnServiceRef alienSpawnService;

    private TowerEntity tower;
    private WorldText healthLabel;
    /**
     * Ticks elapsed since the round started, counted one per {@link #tick()} call.
     *
     * <p>The arena schedules {@link #tick()} with {@code context.every(1L, ...)}, which is 20 Hz, not
     * 1 Hz: {@code EventContext#every(long, Consumer)} passes its delay straight through to
     * {@code BukkitRunnable#runTaskTimer(Plugin, long, long)}, i.e. to {@code runTaskTimer} on the
     * Bukkit scheduler, whose arguments are 50 ms ticks. One call is therefore one tick, and every
     * threshold compared against this counter must be tick-denominated too — which is why the spawn
     * windows convert with {@code toMillis() / 50}. Dividing by 1000 here would shrink a configured
     * 30 s arrival to 1.5 s and let the aliens chew the tower down before players can react.
     */
    private long currentTick;
    private long invulnerableEndTick;
    private long spawnEndTick;
    private boolean spawnComplete;
    private boolean fallen;

    /**
     * Narrow callback so this class does not need the whole spawn service.
     */
    @FunctionalInterface
    public interface AlienSpawnServiceRef {
        void despawnAll();
    }

    public TowerService(StarExpeditionArena arena,
                        EventWorldService worldService,
                        EventLifecycleService lifecycleService,
                        ConfigSupplier<TowerConfig> config,
                        AlienSpawnServiceRef alienSpawnService) {
        this.arena = arena;
        this.worldService = worldService;
        this.lifecycleService = lifecycleService;
        this.config = config;
        this.alienSpawnService = alienSpawnService;
    }

    /**
     * @return the tower as a plain living entity, or {@code null} before it has spawned. This is
     * what the death listener and the alien target supplier's callers inspect; the goal itself
     * wants {@link #getTowerNmsEntity()}.
     */
    public LivingEntity getTowerEntity() {
        return tower == null ? null : tower.getEntity();
    }

    /**
     * The tower as an NMS handle, which is what {@code AlienTargetGoal} targets, or {@code null}
     * before it has spawned and once it is gone.
     *
     * <p>{@code CraftEntity#getHandle()} hands back the NMS {@code Entity}, not the
     * {@code EntityLiving} the goal wants, so the narrowing is a real one. It is written as a
     * pattern match rather than a plain cast because a tower that has already been removed can hand
     * back a handle that is no longer living, and a {@code ClassCastException} thrown out of a mob's
     * goal tick would take the alien down with it — inside a scheduler callback, where nothing
     * would report it.
     */
    public EntityLiving getTowerNmsEntity() {
        LivingEntity entity = getTowerEntity();
        if (!(entity instanceof CraftEntity craft) || !entity.isValid()) {
            return null;
        }
        return craft.getHandle() instanceof EntityLiving living ? living : null;
    }

    /**
     * @param id an entity UUID
     * @return whether that entity is this arena's tower
     */
    public boolean isTower(UUID id) {
        return tower != null && tower.getEntity().getUniqueId().equals(id);
    }

    public void tick() {
        if (fallen || arena.getGameState() != GameState.STARTED) {
            return;
        }
        currentTick++;

        if (tower == null) {
            beginSpawn();
            return;
        }
        if (!tower.isAlive()) {
            onTowerDeath();
            return;
        }
        if (!spawnComplete) {
            updateSpawnSequence();
            return;
        }
        updateHealthLabel();
    }

    private void beginSpawn() {
        TowerConfig towerConfig = config.get();
        Location location = worldService.requireLocation(towerConfig.getSpawnPoint());
        tower = TowerEntity.spawn(towerConfig, location);

        long spawnTicks = towerConfig.getSpawnDuration().toMillis() / 50L;
        invulnerableEndTick = currentTick + towerConfig.getInvulnerableDuration().toMillis() / 50L;
        spawnEndTick = currentTick + spawnTicks;

        broadcastToast("§dВнимание! §7Оборонная башня высаживается...");
    }

    private void updateSpawnSequence() {
        if (currentTick >= invulnerableEndTick && tower.getEntity().isInvulnerable()) {
            tower.allowDamage();
            broadcastToast("§aБашня больше не неуязвима — пришельцы атакуют!");
        }
        if (currentTick >= spawnEndTick) {
            spawnComplete = true;
            createHealthLabel();
            broadcastToast("§cБашня выставлена. §7Не дайте ей пасть.");
        }
    }

    private void createHealthLabel() {
        healthLabel = WorldText.builder()
                .text(labelText())
                .location(tower.getEntity().getLocation().add(0, 7, 0))
                .scale(1.5)
                .renderDistance(96)
                .lookAtPlayerX(true)
                .shadow(true)
                .showThroughBlocks(true)
                .key(HEALTH_LABEL_KEY)
                .whoCanViewPlayer(arena.getPlayers())
                .build();
        Wada.get().getWorldTextManager().add(healthLabel);
    }

    private String labelText() {
        int percent = (int) Math.round(tower.getHealthFraction() * 100);
        return "§6" + config.get().getDisplayName() + " §7— §f" + percent + "%";
    }

    private void updateHealthLabel() {
        // currentTick counts 20 ticks a second, so this lands on 1 Hz — the spec's "refreshed at
        // 1 Hz", and the same rate HydraService uses for its own label.
        if (healthLabel == null || currentTick % 20L != 0L) {
            return;
        }
        Wada.get().getWorldTextManager().setText(healthLabel, labelText());
    }

    /**
     * Ends the round. Idempotent: both the death listener and the per-tick poll in
     * {@link #tick()} reach here, and only the first of them gets past the {@code fallen} check.
     *
     * <p>The penalty is applied synchronously, well before {@code end()} runs inside the delayed
     * callback, so {@code EventLifecycleService#end()} reads post-haircut scores when it builds the
     * {@code SaveEventRewardPayload}. That is why no change to {@code simulator-core} is needed, and
     * it is also what the players see: the Wada leaderboard refreshes at 1 Hz, so the scores visibly
     * drop during those five seconds rather than changing on the results screen.
     *
     * <p>Ordering is load-bearing and deliberately not alphabetical: the score and the end schedule
     * come first, then the message, then the cosmetics. {@code alienSpawnService.despawnAll()} walks
     * NMS entities and can throw, and a throw there used to mean no haircut, no end screen and no
     * reward payload — a round that silently never finishes. Reordering makes the round-ending
     * guarantee unconditional without wrapping a collaborator call in a try/catch, which only holds
     * because {@link #applyPointPenalty()} — the other statement that sits ahead of the
     * {@code end()} schedule — cannot throw on a player's account either.
     *
     * <p>{@code tower} is non-null throughout: {@link #tick()} only reaches here past its
     * {@code tower == null} branch, and {@code isTower(UUID)} is false while it is null, so the death
     * listener cannot reach here before the tower exists.
     */
    public void onTowerDeath() {
        if (fallen) {
            return;
        }
        fallen = true;

        int percent = applyPointPenalty();

        // Exactly one call, and it must be delayed: end() is not idempotent, so calling it here as
        // well would show two end screens and write the reward payload twice, paying everyone twice.
        arena.getContext().after(END_DELAY_TICKS, _ -> lifecycleService.end());

        broadcastToast("§cБашня пала! §7Каждый игрок сохраняет §f" + percent + "% §7своих очков.");

        HydraFx.explosion(tower.getEntity().getLocation(), 6, arena.getPlayers());
        playSound(tower.getEntity().getLocation());

        // From here on everything is cosmetic: the score is already banked and the round is already
        // scheduled to end, so a failure below costs a flash rather than a player's points.
        alienSpawnService.despawnAll();
        removeHealthLabel();
        tower.remove();
    }

    /**
     * Applies the hair cut and reports the percentage the players were actually left with.
     *
     * <p>Total by construction. The loop body tests each element rather than letting the
     * {@code <StarExpeditionPlayer>} type witness on {@code getEventPlayers()} throw on it, so one
     * element that is some other {@code EventPlayer} subclass costs that one player their haircut
     * instead of aborting the loop and leaving the round-ending guarantee above — the one thing this
     * method exists to uphold — unmet for everyone.
     *
     * <p>The reported percentage is the applied one, not the configured one: {@code TowerRewards}
     * clamps its result to {@code [0, points]}, so a config carrying a percentage outside 0-100
     * would otherwise have the toast announce a number nobody received.
     *
     * @return the percentage of points every player was left with
     */
    private int applyPointPenalty() {
        int percent = Math.max(0, Math.min(100, config.get().getLostPointsPercent()));
        for (EventPlayer player : arena.getEventPlayers()) {
            if (!(player instanceof StarExpeditionPlayer eventPlayer)) {
                continue;
            }
            eventPlayer.setPoints(TowerRewards.keptPoints(eventPlayer.getPoints(), percent));
        }
        return percent;
    }

    private void playSound(Location location) {
        for (Player player : arena.getPlayers()) {
            player.playSound(location, Sound.ENTITY_WITHER_DEATH, 3f, 1f);
        }
    }

    public void broadcastToast(String message) {
        ToastMessage toast = ToastMessage.builder()
                .message(message)
                .build();
        for (Player player : arena.getPlayers()) {
            Wada.get().getAlertManager().sendToastMessage(toast, player);
        }
    }

    public void shutdown() {
        fallen = true;
        removeHealthLabel();
        if (tower != null) {
            tower.remove();
            tower = null;
        }
    }

    private void removeHealthLabel() {
        if (healthLabel == null) {
            return;
        }
        // Wada may already be tearing down by the time an arena is closed, and a label that cannot
        // be un-shown is a far smaller problem than an exception thrown out of shutdown().
        try {
            Wada.get().getWorldTextManager().remove(healthLabel);
        } catch (Exception ignored) {
        }
        healthLabel = null;
    }
}
