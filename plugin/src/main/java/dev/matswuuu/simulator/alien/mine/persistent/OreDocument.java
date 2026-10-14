package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.world.CustomBlockData;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.bukkit.Material;

@EqualsAndHashCode(callSuper = true)
@Data
public class OreDocument extends GameObjectDocument<Ore> {

    private long nextRespawnTime;
    private String worldName;
    private long blockKey;
    private boolean broken;

    @Override
    protected Ore read() {
        return new Ore();
    }

    @Override
    protected void write(Ore object) {
        super.write(object);
        setNextRespawnTime(object.getLastBreakTime());
        setWorldName(object.getWorldName());

        CustomBlockData currentBlockData = object.getCurrentBlockData();
        setBlockKey(currentBlockData.getKey());
        setBroken(currentBlockData.getTypeId() == Material.AIR.getId());
    }

    @Override
    protected void bind(Ore object) {
        object.setName(getName());
        object.setLastBreakTime(getNextRespawnTime());
        object.setWorldName(getWorldName());

        CustomBlockData currentBlockData = new CustomBlockData(getBlockKey());
        currentBlockData.setTypeId(Material.AIR.getId());
        object.setCurrentBlockData(currentBlockData);
    }

}
