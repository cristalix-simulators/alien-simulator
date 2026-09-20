package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.game.BigNumberDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SlotStatsDocument {

    private int slotId;
    private String worldId;
    private UUID alienId;
    private String alienName;
    private int tier;
    private BigNumberDocument perSecond;

    public static SlotStatsDocument from(SlotProductionStats stats) {
        return new SlotStatsDocument(
                stats.getSlotId(),
                stats.getWorldId(),
                stats.getAlienId(),
                stats.getAlienName(),
                stats.getTier(),
                BigNumberDocument.from(stats.getPerSecond()));
    }

    public SlotProductionStats toStats() {
        if (worldId == null || perSecond == null) {
            throw new IllegalArgumentException(
                    "Malformed production stats slot, worldId and perSecond are required: slotId=" + slotId);
        }
        return new SlotProductionStats(
                slotId,
                worldId,
                alienId,
                alienName != null ? alienName : "",
                tier,
                BigNumberDocument.to(perSecond));
    }
}
