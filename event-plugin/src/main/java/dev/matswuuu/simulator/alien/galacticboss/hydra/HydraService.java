package dev.matswuuu.simulator.alien.galacticboss.hydra;

import com.google.common.collect.Lists;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.galacticboss.GalacticBossArena;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.AtomicStrikeAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.CrossBeamAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.HydraAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.HydraHead;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.MissileBarrageAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.RailgunAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.SummonParasitesAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.TargetStrategy;
import dev.matswuuu.simulator.alien.galacticboss.hydra.attack.VacuumAttack;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.alien.galacticboss.player.GalacticBossPlayer;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.alert.data.ToastMessage;
import gg.cristalix.wada.component.counting.data.Counting;
import gg.cristalix.wada.component.counting.data.CountingAnimation;
import gg.cristalix.wada.component.particle.IParticleManager;
import gg.cristalix.wada.component.particle.ParticleHandle;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class HydraService {

    private static final int END_DELAY_TICKS = 100;
    private static final String[] PHASE_COLORS = {"§c", "§6", "§5"};

    @Getter
    private final GalacticBossArena arena;
    private final EventWorldService worldService;
    private final EventLifecycleService lifecycleService;
    @Getter
    private final ConfigSupplier<HydraConfig> configSupplier;

    private final Map<UUID, Double> damageByPlayer = new LinkedHashMap<>();
    private final Set<UUID> parasites = new HashSet<>();
    private final Map<UUID, UUID> parasiteLastHit = new HashMap<>();
    private final List<HydraAttack> activeAttacks = new ArrayList<>();
    private final List<ParticleHandle> particleHandles = new ArrayList<>();

    @Getter
    private HydraEntity hydra;
    @Getter
    private HydraPhase phase = HydraPhase.SPAWN;

    private long currentTick;
    private long invulnerableEndTick;
    private long spawnEndTick;
    private long nextAttackGateTick;
    private long nextComboTick;
    private long nextSummonTick;
    private long nextCrossTick;
    private boolean fightOver;

    private WorldText healthLabel;

    public HydraService(GalacticBossArena arena,
                        EventWorldService worldService,
                        EventLifecycleService lifecycleService,
                        ConfigSupplier<HydraConfig> configSupplier) {
        this.arena = arena;
        this.worldService = worldService;
        this.lifecycleService = lifecycleService;
        this.configSupplier = configSupplier;
    }

    public HydraConfig config() {
        return configSupplier.get();
    }

    public HydraEntity hydra() {
        return hydra;
    }

    public long currentTick() {
        return currentTick;
    }

    public List<Player> alivePlayers() {
        return arena.getPlayers().stream()
                .filter(player -> player.isOnline() && !player.isDead())
                .toList();
    }

    public Collection<Player> viewers() {
        return arena.getPlayers();
    }

    public void registerHandle(ParticleHandle handle) {
        if (handle != null) particleHandles.add(handle);
    }

    public double damageOf(Player player) {
        return damageByPlayer.getOrDefault(player.getUniqueId(), 0.0);
    }

    public void trackParasite(LivingEntity parasite) {
        parasites.add(parasite.getUniqueId());
    }

    public boolean isParasite(UUID entityId) {
        return parasites.contains(entityId);
    }

    public boolean isHydra(UUID entityId) {
        return hydra != null && hydra.getEntity().getUniqueId().equals(entityId);
    }

    public void creditParasiteHit(UUID parasiteId, UUID shooterId) {
        parasiteLastHit.put(parasiteId, shooterId);
    }

    public void scheduleRespawn(Player player) {
        arena.getContext().after(2L, task -> {
            if (player.isOnline() && player.isDead()) {
                player.spigot().respawn();
            }
        });
    }

    public void tick() {
        if (fightOver || arena.getGameState() != GameState.STARTED) return;
        currentTick++;

        if (hydra == null) {
            beginSpawn();
            return;
        }
        if (!hydra.isAlive()) {
            defeat();
            return;
        }
        if (phase == HydraPhase.SPAWN) {
            updateSpawnSequence();
            return;
        }

        updateHealthLabel();
        tickAttacks();
        scheduleNextAttack();
    }

    private void beginSpawn() {
        HydraConfig config = config();
        Location location = worldService.requireLocation(config.getSpawnPoint());
        hydra = HydraEntity.spawn(config, location);

        long spawnTicks = config.getSpawnDuration().toMillis() / 50;
        invulnerableEndTick = currentTick + config.getInvulnerableDuration().toMillis() / 50;
        spawnEndTick = currentTick + spawnTicks;

        IParticleManager particles = Wada.get().getParticleManager();
        particleHandles.add(particles.repeat(
                WadaParticle.VOID.with().color(Palette.PURPLE),
                location.clone().add(0, 3, 0), 40, 15, (int) spawnTicks,
                toArray()));
        particleHandles.add(particles.repeat(
                WadaParticle.ELECTRIC.with().color(Palette.CYAN),
                location.clone().add(0, 1, 0), 20, 10, (int) spawnTicks,
                toArray()));

        showCountdown((int) (spawnTicks / 20));
        playSound(location, Sound.BLOCK_PORTAL_AMBIENT, 3f, 0.6f);
        broadcastToast("§dРазрыв пространства! §7Галактическая гидра скоро появится...");
    }

    private void showCountdown(int totalSeconds) {
        if (totalSeconds <= 0) return;
        String[] messages = new String[totalSeconds];
        for (int i = 0; i < totalSeconds; i++) {
            messages[i] = Integer.toString(totalSeconds - i);
        }
        Counting counting = Counting.builder()
                .messages(messages)
                .duration(totalSeconds)
                .animation(CountingAnimation.SCALE_IN_OUT)
                .build();
        Wada.get().getCountingManager().show(counting, arena.getPlayers());
    }

    private void updateSpawnSequence() {
        if (currentTick >= invulnerableEndTick && hydra.getEntity().isInvulnerable()) {
            hydra.allowDamage();
            broadcastToast("§aГидра потеряла неуязвимость — можно стрелять!");
        }
        if (currentTick >= spawnEndTick) {
            completeSpawn();
        }
    }

    private void completeSpawn() {
        HydraConfig config = config();
        hydra.finishSpawn();
        phase = HydraPhase.AWAKENING;

        nextAttackGateTick = currentTick + randomPauseTicks();
        nextComboTick = currentTick + config.getComboCooldownTicks();
        nextSummonTick = currentTick + config.getSummon().getCooldownTicks() / 2;
        nextCrossTick = currentTick + config.getSummon().getCooldownTicks();

        createHealthLabel(config);
        broadcastToast("§c«" + config.getDisplayName() + "» пробудилась!");
        playSound(hydra.getLocation(), Sound.ENTITY_WITHER_SPAWN, 2f, 0.8f);
    }

    private void createHealthLabel(HydraConfig config) {
        healthLabel = WorldText.builder()
                .text(labelText())
                .location(hydra.getLocation().add(0, 7, 0))
                .scale(1.5)
                .renderDistance(96)
                .lookAtPlayerX(true)
                .shadow(true)
                .showThroughBlocks(true)
                .key("galactic-boss-hydra")
                .whoCanViewPlayer(arena.getPlayers())
                .build();
        Wada.get().getWorldTextManager().add(healthLabel);
    }

    private String labelText() {
        int percent = (int) Math.round(hydra.getHealthFraction() * 100);
        String color = PHASE_COLORS[Math.min(phase.ordinal(), PHASE_COLORS.length - 1)];
        return color + config().getDisplayName() + " §7— §f" + percent + "% §8| §7Фаза: §f" + phase.getTitle();
    }

    private void updateHealthLabel() {
        if (healthLabel == null || currentTick % 20 != 0) return;
        Wada.get().getWorldTextManager().setText(healthLabel, labelText());
    }

    private void tickAttacks() {
        activeAttacks.removeIf(attack -> !attack.tick());
    }

    private void scheduleNextAttack() {
        if (!activeAttacks.isEmpty() || currentTick < nextAttackGateTick) return;

        if (phase == HydraPhase.AWAKENING) {
            dispatchPhase1Attack();
        } else {
            dispatchPhase2Attack();
        }
        nextAttackGateTick = currentTick + randomPauseTicks();
    }

    private void dispatchPhase1Attack() {
        HydraAttack[] pool = {
                new AtomicStrikeAttack(this, HydraHead.LEFT, TargetStrategy.RANDOM),
                new AtomicStrikeAttack(this, HydraHead.RIGHT, TargetStrategy.FARTHEST),
                new AtomicStrikeAttack(this, HydraHead.MID, TargetStrategy.TOP_DAMAGER),
                new RailgunAttack(this, HydraHead.LEFT)
        };
        dispatch(pool[ThreadLocalRandom.current().nextInt(pool.length)]);
    }

    private void dispatchPhase2Attack() {
        HydraConfig config = config();
        if (currentTick >= nextComboTick) {
            startCombo();
            nextComboTick = currentTick + config.getComboCooldownTicks();
            return;
        }
        if (currentTick >= nextCrossTick) {
            dispatch(new CrossBeamAttack(this));
            nextCrossTick = currentTick + config.getSummon().getCooldownTicks();
            return;
        }
        if (currentTick >= nextSummonTick) {
            dispatch(new SummonParasitesAttack(this));
            nextSummonTick = currentTick + config.getSummon().getCooldownTicks();
            return;
        }

        HydraAttack[] fillers = {
                new AtomicStrikeAttack(this, HydraHead.LEFT, TargetStrategy.RANDOM),
                new AtomicStrikeAttack(this, HydraHead.RIGHT, TargetStrategy.FARTHEST),
                new AtomicStrikeAttack(this, HydraHead.MID, TargetStrategy.TOP_DAMAGER)
        };
        dispatch(fillers[ThreadLocalRandom.current().nextInt(fillers.length)]);
    }

    private void startCombo() {
        broadcastToast("§5Звёздная охота: §dворонка стягивает, следом ракеты!");
        dispatch(new VacuumAttack(this));
        arena.getContext().after(config().getComboDelayTicks(), task -> {
            if (!fightOver && hydra != null && hydra.isAlive()) {
                dispatch(new MissileBarrageAttack(this));
            }
        });
    }

    private void dispatch(HydraAttack attack) {
        activeAttacks.add(attack);
        attack.start();
    }

    private int randomPauseTicks() {
        HydraConfig config = config();
        int min = config.getAttackPauseMinTicks();
        int max = Math.max(min, config.getAttackPauseMaxTicks());
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    public boolean handleGunHit(Player shooter, LivingEntity target, double amount) {
        if (fightOver || hydra == null) return false;

        if (target.getUniqueId().equals(hydra.getEntity().getUniqueId())) {
            if (phase == HydraPhase.SPAWN) return true;

            HydraConfig.SummonSettings summon = config().getSummon();
            double reduction = parasites.isEmpty() ? 0 : summon.getDamageReduction();
            double applied = amount * (1 - reduction);

            hydra.damage(applied);
            damageByPlayer.merge(shooter.getUniqueId(), applied, Double::sum);
            GalacticBossPlayer eventPlayer = shooter.getBungeePlayer();
            eventPlayer.addStatistic(AlienStatisticsKey.DAMAGE_DEALT, applied);

            checkPhaseTransition();
            return true;
        }

        if (parasites.contains(target.getUniqueId())) {
            target.damage(amount);
            parasiteLastHit.put(target.getUniqueId(), shooter.getUniqueId());
            return true;
        }
        return false;
    }

    private void checkPhaseTransition() {
        if (phase != HydraPhase.AWAKENING) return;
        if (hydra.getHealthFraction() > config().getPhase2Threshold()) return;

        phase = HydraPhase.STELLAR_HUNT;
        nextAttackGateTick = Math.min(nextAttackGateTick, currentTick + 30);
        broadcastToast("§5Фаза 2: Звёздная охота! §7Гидра комбинирует силы голов.");
        playSound(hydra.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 2f, 0.7f);
    }

    public void damagePlayer(Player victim, double amount) {
        if (!victim.isOnline() || victim.isDead()) return;
        victim.damage(amount);
        GalacticBossPlayer eventPlayer = victim.getBungeePlayer();
        eventPlayer.addStatistic(AlienStatisticsKey.DAMAGE_RECEIVED, amount);
    }

    public void onParasiteDeath(UUID parasiteId) {
        if (parasites.remove(parasiteId)) {
            UUID killerId = parasiteLastHit.remove(parasiteId);
            if (killerId != null) {
                for (GalacticBossPlayer player : arena.<GalacticBossPlayer>getEventPlayers()) {
                    if (player.getId().equals(killerId)) {
                        player.addStatistic(AlienStatisticsKey.KILLED_ALIENS, 1);
                        break;
                    }
                }
            }
            if (parasites.isEmpty() && phase == HydraPhase.STELLAR_HUNT) {
                broadcastToast("§aЩит гидры спал! §7Она получает полный урон.");
            }
        }
    }

    public void onHydraDeath() {
        if (fightOver) return;
        defeat();
    }

    private void defeat() {
        fightOver = true;

        Location location = hydra != null ? hydra.getLocation() : worldService.requireLocation(config().getSpawnPoint());
        HydraFx.explosion(location, 6, Lists.newArrayList(arena.getPlayers()));
        HydraFx.stopAll(particleHandles);
        removeParasites();
        removeHealthLabel();
        if (hydra != null) hydra.remove();
        playSound(location, Sound.ENTITY_WITHER_DEATH, 3f, 1f);

        awardPoints();
        arena.getContext().after(END_DELAY_TICKS, _ -> lifecycleService.end());
    }

    private void awardPoints() {
        HydraConfig.RewardSettings rewards = config().getReward();
        List<Integer> bonuses = rewards.getTopPlaceBonuses();

        List<Map.Entry<UUID, Double>> ranking = damageByPlayer.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue(Comparator.reverseOrder()))
                .toList();

        for (GalacticBossPlayer player : arena.<GalacticBossPlayer>getEventPlayers()) {
            int points = rewards.getParticipationPoints();
            for (int i = 0; i < ranking.size() && i < bonuses.size(); i++) {
                if (ranking.get(i).getKey().equals(player.getId())) {
                    points += bonuses.get(i);
                    break;
                }
            }
            player.setPoints(player.getPoints() + points);
        }
    }

    private void removeParasites() {
        Set<UUID> remaining = new HashSet<>(parasites);
        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity entity : world.getEntitiesByClass(LivingEntity.class)) {
                if (remaining.contains(entity.getUniqueId())) entity.remove();
            }
        }
        parasites.clear();
        parasiteLastHit.clear();
    }

    private void removeHealthLabel() {
        if (healthLabel == null) return;
        try {
            Wada.get().getWorldTextManager().remove(healthLabel);
        } catch (Exception ignored) {
        }
        healthLabel = null;
    }

    public void shutdown() {
        fightOver = true;
        HydraFx.stopAll(particleHandles);
        if (hydra != null) hydra.remove();
        removeParasites();
        removeHealthLabel();
    }

    public void broadcastToast(String message) {
        ToastMessage toast = ToastMessage.builder()
                .message(message)
                .build();
        for (Player player : arena.getPlayers()) {
            Wada.get().getAlertManager().sendToastMessage(toast, player);
        }
    }

    public void playSound(Location location, Sound sound, float volume, float pitch) {
        location.getWorld().playSound(location, sound, volume, pitch);
    }

    private org.bukkit.entity.Player[] toArray() {
        return arena.getPlayers().toArray(new org.bukkit.entity.Player[0]);
    }

}
