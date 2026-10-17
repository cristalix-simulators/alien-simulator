package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.*;

@Data
public class OreRecycler {

    private Map<String, RawOreItem> inputItems = new HashMap<>();
    private long nextRecycleTime;
    private long recyclingStartTime;
    private long lastProcessTime;

    public void addInputOre(RawOreItem rawOre) {
        if (recyclingStartTime == 0) {
            recyclingStartTime = System.currentTimeMillis();
        }
        inputItems.merge(rawOre.getName(), rawOre, (existing, incoming) -> {
            existing.setQuantity(existing.getQuantity().add(incoming.getQuantity()));
            return existing;
        });
    }

    public boolean hasInputOres() {
        return !inputItems.isEmpty();
    }

    public void decrementInputOre(String inputItemName) {
        decrementInputOre(inputItemName, 1);
    }

    public void decrementInputOre(String inputItemName, double amount) {
        RawOreItem item = inputItems.get(inputItemName);
        if (item == null) return;

        double remaining = item.getQuantity().toDouble() - amount;
        if (remaining <= 0) {
            inputItems.remove(inputItemName);
            if (inputItems.isEmpty()) {
                recyclingStartTime = 0;
                lastProcessTime = 0;
                nextRecycleTime = 0;
            }
        } else {
            item.setQuantity(new BigNumber(remaining));
        }
    }

}
