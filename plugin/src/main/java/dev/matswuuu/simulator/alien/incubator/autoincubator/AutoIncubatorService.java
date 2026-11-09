package dev.matswuuu.simulator.alien.incubator.autoincubator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.AutoMergeDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.config.AutoIncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.requirement.config.GrowAlienRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Drives {@link AutoIncubatorSlot}s: grows the current egg, moves the hatched alien into the slot's own
 * storage, places the next stored egg and, when the player owns auto merge, merges the stored aliens.
 */
@Slf4j
public class AutoIncubatorService {

    private final IncubatorService incubatorService;
    private final EggHatchingService eggHatchingService;
    private final AlienService alienService;
    private final AlienSimulatorPlayerService playerService;
    private final RequirementService requirementService;
    private final ConfigSupplier<IncubatorConfig> incubatorConfig;
    private long lastProcessTimeMillis = System.currentTimeMillis();
    @Setter
    private BiConsumer<AlienSimulatorPlayer, AutoIncubatorSlot> slotChangeListener = (_, _) -> {
    };

    public AutoIncubatorService(IncubatorService incubatorService,
                                EggHatchingService eggHatchingService,
                                AlienService alienService,
                                AlienSimulatorPlayerService playerService,
                                RequirementService requirementService,
                                ConfigSupplier<IncubatorConfig> incubatorConfig) {
        this.incubatorService = incubatorService;
        this.eggHatchingService = eggHatchingService;
        this.alienService = alienService;
        this.playerService = playerService;
        this.requirementService = requirementService;
        this.incubatorConfig = incubatorConfig;
    }

    public void process() {
        long now = System.currentTimeMillis();
        long elapsedMillis = Math.max(0, now - lastProcessTimeMillis);
        lastProcessTimeMillis = now;
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            process(simulatorPlayer, elapsedMillis, true);
        }
    }

    public void giveOfflineEggGrow(AlienSimulatorPlayer simulatorPlayer) {
        long offlineGrowMillis = eggHatchingService.getOfflineGrowMillis(simulatorPlayer);
        if (offlineGrowMillis <= 0) return;

        // The client is not ready yet while the player data loads, so slot change listeners are not notified.
        process(simulatorPlayer, offlineGrowMillis, false);
    }

    private void process(AlienSimulatorPlayer simulatorPlayer, long elapsedMillis, boolean notifyListener) {
        for (AutoIncubatorSlot slot : simulatorPlayer.getAutoIncubatorSlots().values()) {
            slot.setAvailable(isAvailable(simulatorPlayer, slot));
            if (!slot.isAvailable()) continue;

            if (grow(simulatorPlayer, slot, elapsedMillis)) {
                incubatorService.updateSlots(simulatorPlayer, Set.of(slot));
                if (notifyListener) {
                    slotChangeListener.accept(simulatorPlayer, slot);
                }
            }
        }
    }

    /**
     * Spends {@code elapsedMillis} on the slot's eggs one after another, so a long offline period can hatch
     * several eggs in a row.
     *
     * @return whether the slot occupant changed and the model must be refreshed
     */
    private boolean grow(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot, long elapsedMillis) {
        AutoIncubatorSlotDefinition definition = requireDefinition(slot);
        boolean changed = false;
        long remainingMillis = elapsedMillis;
        while (true) {
            if (slot.getEgg() == null) {
                if (slot.getOutputAliens().size() >= definition.getAliensLimit()) break;

                AlienEgg nextEgg = pollPlaceableEgg(slot);
                if (nextEgg == null) break;

                slot.placeGrowingEgg(nextEgg);
                changed = true;
            }

            AlienEgg egg = slot.getEgg();
            long growDurationMillis = egg.getGrowDuration() == null ? 0 : egg.getGrowDuration().toMillis();
            long spentMillis = Math.clamp(growDurationMillis - egg.getGrowMillis(), 0, remainingMillis);
            egg.setGrowMillis(egg.getGrowMillis() + spentMillis);
            remainingMillis -= spentMillis;
            if (egg.getGrowMillis() < growDurationMillis) break;

            hatchEgg(simulatorPlayer, slot);
            changed = true;
        }
        return changed;
    }

    private AlienEgg pollPlaceableEgg(AutoIncubatorSlot slot) {
        List<AlienEgg> inputEggs = slot.getInputEggs();
        for (int i = 0; i < inputEggs.size(); i++) {
            AlienEgg egg = inputEggs.get(i);
            if (!eggHatchingService.isPlacementAllowed(egg, slot.getWorldId())) continue;

            inputEggs.remove(i);
            return egg;
        }
        return null;
    }

    private void hatchEgg(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        AlienEgg egg = slot.getEgg();
        Alien alien = eggHatchingService.createAlien(egg);
        slot.removeGrowingEgg();
        slot.getOutputAliens().add(alien);

        requirementService.callListeners(
                simulatorPlayer,
                GrowAlienRequirement.class,
                new RequirementListener.Context(Map.of(
                        GrowAlienRequirement.QUANTITY, new BigNumber(1)
                ))
        );
        log.info("Auto incubator hatched egg. playerId={}, autoIncubatorSlot={}, eggId={}, alienId={}",
                simulatorPlayer.getId(), slot.getSlotId(), egg.getId(), alien.getId());

        if (isAutoMergeEnabled(simulatorPlayer)) {
            mergeOutputAliens(slot);
        }
    }

    private void mergeOutputAliens(AutoIncubatorSlot slot) {
        List<Alien> outputAliens = slot.getOutputAliens();
        boolean merged;
        do {
            merged = false;
            for (int i = 0; i < outputAliens.size(); i++) {
                Alien first = outputAliens.get(i);
                for (int j = i + 1; j < outputAliens.size(); j++) {
                    Alien second = outputAliens.get(j);
                    Alien mergedAlien = alienService.mergeAliens(first, second);
                    if (mergedAlien == null) continue;

                    outputAliens.remove(j);
                    outputAliens.remove(i);
                    outputAliens.add(mergedAlien);
                    merged = true;
                    break;
                }
                if (merged) break;
            }
        } while (merged);
    }

    /**
     * Moves eggs from the player's inventory into the slot storage, up to the configured limit.
     *
     * @return number of eggs moved
     */
    public int addEggs(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot, Collection<UUID> eggIds) {
        requireAvailable(simulatorPlayer, slot);

        int eggsLimit = requireDefinition(slot).getEggsLimit();
        int added = 0;
        for (UUID eggId : eggIds) {
            if (slot.getStoredEggsCount() >= eggsLimit) break;

            AlienEgg egg = simulatorPlayer.getInventory().<AlienEgg>getItem(eggId).orElse(null);
            if (!eggHatchingService.isPlacementAllowed(egg, slot.getWorldId())) continue;

            playerService.takeItem(simulatorPlayer, egg);
            slot.getInputEggs().add(egg);
            added++;
        }
        // Start growing right away instead of waiting for the next tick.
        if (grow(simulatorPlayer, slot, 0)) {
            incubatorService.updateSlots(simulatorPlayer, Set.of(slot));
        }
        log.info("Added eggs to auto incubator. playerId={}, autoIncubatorSlot={}, added={}",
                simulatorPlayer.getId(), slot.getSlotId(), added);
        return added;
    }

    /**
     * Fills the slot storage with any placeable eggs from the player's inventory.
     *
     * @return number of eggs moved
     */
    public int fillEggs(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        List<UUID> eggIds = eggHatchingService.filterPlaceableEggs(
                        simulatorPlayer.getInventory().getItems(AlienEgg.class), slot.getWorldId()).stream()
                .map(AlienEgg::getId)
                .toList();
        return addEggs(simulatorPlayer, slot, eggIds);
    }

    /**
     * Returns a stored egg, or the growing one (its progress is lost), to the player's inventory.
     */
    public boolean removeEgg(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot, UUID eggId) {
        AlienEgg growingEgg = slot.getEgg();
        if (growingEgg != null && growingEgg.getId().equals(eggId)) {
            if (!playerService.addItem(simulatorPlayer, growingEgg)) return false;

            slot.removeGrowingEgg();
            incubatorService.updateSlots(simulatorPlayer, Set.of(slot));
            return true;
        }

        AlienEgg egg = slot.getInputEgg(eggId).orElse(null);
        if (egg == null || !playerService.addItem(simulatorPlayer, egg)) return false;

        slot.getInputEggs().remove(egg);
        return true;
    }

    public boolean claimAlien(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot, UUID alienId) {
        Alien alien = slot.getOutputAlien(alienId).orElse(null);
        if (alien == null || !playerService.addItem(simulatorPlayer, alien)) return false;

        slot.getOutputAliens().remove(alien);
        log.info("Claimed alien from auto incubator. playerId={}, autoIncubatorSlot={}, alienId={}",
                simulatorPlayer.getId(), slot.getSlotId(), alienId);
        return true;
    }

    /**
     * @return number of aliens moved to the player's inventory
     */
    public int claimAllAliens(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        int before = slot.getOutputAliens().size();
        slot.getOutputAliens().removeIf(alien -> playerService.addItem(simulatorPlayer, alien));
        int claimed = before - slot.getOutputAliens().size();
        log.info("Claimed aliens from auto incubator. playerId={}, autoIncubatorSlot={}, claimed={}",
                simulatorPlayer.getId(), slot.getSlotId(), claimed);
        return claimed;
    }

    /**
     * A slot whose definition was removed from the config stays locked instead of failing the tick.
     */
    public boolean isAvailable(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        return getDefinition(slot)
                .map(definition -> incubatorService.areRequirementsCompleted(simulatorPlayer, definition))
                .orElse(false);
    }

    public List<RequirementData> getRequirementsData(AlienSimulatorPlayer simulatorPlayer,
                                                     AutoIncubatorSlotDefinition definition) {
        return requirementService.getRequirementsData(
                new PlayerRequirementContext(simulatorPlayer), definition.getRequirements());
    }

    public boolean isAutoMergeEnabled(AlienSimulatorPlayer simulatorPlayer) {
        return simulatorPlayer.getPurchasedDonate().containsKey(AutoMergeDonateProcessor.DONATE_ID)
                && simulatorPlayer.<AlienPlayerSettings>getSettings().isEnableAutoMerge();
    }

    public Optional<AutoIncubatorSlotDefinition> getDefinition(AutoIncubatorSlot slot) {
        return incubatorConfig.get().getAutoIncubatorSlot(slot.getWorldId(), slot.getId(), slot.getIndex());
    }

    public AutoIncubatorSlotDefinition requireDefinition(AutoIncubatorSlot slot) {
        return getDefinition(slot)
                .orElseThrow(() -> new IllegalStateException("No auto incubator slot definition for %s:%s:%s"
                        .formatted(slot.getWorldId(), slot.getId(), slot.getIndex())));
    }

    private void requireAvailable(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        if (!isAvailable(simulatorPlayer, slot)) {
            throw new IllegalStateException("Auto incubator slot not available");
        }
    }

}
