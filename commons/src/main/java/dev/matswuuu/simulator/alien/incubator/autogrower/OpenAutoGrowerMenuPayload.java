package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenAutoGrowerMenuPayload {

    public static final String INPUT_EGGS_CATEGORY = "input_eggs";
    public static final String OUTPUT_ALIENS_CATEGORY = "output_aliens";
    public static final String PLAYER_EGGS_CATEGORY = "player_eggs";

    private String worldId;
    private int incubatorSlots;
    private int growingEggsCount;
    private int aliensCount;
    private int maximumInputEggs;

    private String category;
    private int offset;

    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenAutoGrowerMenuPayload(String category, int offset) {
        this.category = category;
        this.offset = offset;
    }

}
