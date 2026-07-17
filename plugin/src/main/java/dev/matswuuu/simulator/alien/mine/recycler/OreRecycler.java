package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.simulator.alien.ore.RawOreItem;
import lombok.Data;

import java.util.*;

@Data
public class OreRecycler {

    private Map<String, RawOreItem> inputItems = new HashMap<>();

    public void addInputOre(RawOreItem rawOre) {
        inputItems.merge(rawOre.getName(), rawOre, (existing, incoming) -> {
            existing.getAmount().add(incoming.getAmount());
            return existing;
        });
    }

}
