package dev.matswuuu.simulator.alien.alien.stats;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class PlayerStatsSnapshot {

    private UUID playerId;
    private long updatedAt;
    private List<SlotProductionStats> slots;
}
