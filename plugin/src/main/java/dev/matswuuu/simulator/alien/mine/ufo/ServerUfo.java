package dev.matswuuu.simulator.alien.mine.ufo;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashMap;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Data
public class ServerUfo extends Ufo {

    private UfoEntity entity;
    private Map<String, RawOreItem> bag = new HashMap<>();
    private UfoBehavior behavior = UfoBehavior.IDLE;
    private long nextMineTime = 0;
    private Ore targetOre;

    public long getBagCount() {
        long count = 0;
        for (RawOreItem item : bag.values()) {
            count += (long) item.getAmount().toDouble();
        }
        return count;
    }

    public boolean isBagFull() {
        return getBagCount() >= getBagCapacity();
    }

}
