package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.world.CustomBlockData;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class OreDocument extends GameObjectDocument<Ore> {

    private long nextRespawnTime;
    private String worldName;
    private long blockKey;

    @Override
    protected Ore read() {
        return new Ore();
    }

    @Override
    protected void write(Ore object) {
        super.write(object);
        setNextRespawnTime(object.getNextRespawnTime());
        setWorldName(object.getWorldName());
        setBlockKey(object.getCurrentBlockData().getKey());
    }

    @Override
    protected void bind(Ore object) {
        object.setName(getName());
        object.setNextRespawnTime(getNextRespawnTime());
        object.setWorldName(getWorldName());
    }

}
