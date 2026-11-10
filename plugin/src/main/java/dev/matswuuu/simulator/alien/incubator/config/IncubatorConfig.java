package dev.matswuuu.simulator.alien.incubator.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Data
public class IncubatorConfig {

    @NotEmpty
    private Map<String, Map<String, Integer>> initialSlots;
    @NotEmpty
    private Map<String, Map<String, Integer>> factorySlots;
    /** World id -> slot id -> definitions, where the list position is the slot index. */
    @NotNull
    private Map<String, Map<String, List<@Valid AutoIncubatorSlotDefinition>>> autoIncubatorSlots = new HashMap<>();
    @NotEmpty
    private Set<SlotDefinition> slots;
    private SoundProperties placeOccupantSound;
    private SoundProperties removeOccupantSound;
    private SoundProperties alienMergeSound;

    public boolean isFactorySlot(String slotId) {
        return factorySlots.values().stream()
                .flatMap(m -> m.keySet().stream())
                .anyMatch(id -> id.equals(slotId));
    }

    public boolean isAutoIncubatorSlot(String slotId) {
        return autoIncubatorSlots.values().stream()
                .flatMap(m -> m.keySet().stream())
                .anyMatch(id -> id.equals(slotId));
    }

    public IncubatorSlotData.SlotType getSlotType(String slotId) {
        if (isFactorySlot(slotId)) {
            return IncubatorSlotData.SlotType.FACTORY;
        }
        if (isAutoIncubatorSlot(slotId)) {
            return IncubatorSlotData.SlotType.INCUBATOR_AUTO;
        }
        return IncubatorSlotData.SlotType.INCUBATOR;
    }

    public Optional<AutoIncubatorSlotDefinition> getAutoIncubatorSlot(String worldId,
                                                                      String slotId,
                                                                      int index) {
        return Optional.ofNullable(autoIncubatorSlots.get(worldId))
                .map(slots -> slots.get(slotId))
                .filter(definitions -> index >= 0 && index < definitions.size())
                .map(definitions -> definitions.get(index));
    }

}
