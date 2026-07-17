package dev.matswuuu.simulator.alien.visual.recycler;

import dev.matswuuu.simulator.alien.visual.text.WorldText;
import dev.matswuuu.simulator.alien.world.OreRecyclerBarData;
import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class OreRecyclerBarManager implements VisualManager<OreRecyclerBarData, OreRecyclerBar> {

    private final Map<UUID, OreRecyclerBar> bars = new HashMap<>();

    @Override
    public String getType() {
        return OreRecyclerBarData.TYPE;
    }

    @Override
    public OreRecyclerBar getVisualObject(UUID id) {
        return bars.get(id);
    }

    @Override
    public void add(OreRecyclerBarData visualData) {
        OreRecyclerBar bar = new OreRecyclerBar(visualData);
        update(bar, visualData);

        bars.put(visualData.getId(), bar);
        WorldContext.add(bar);
    }

    @Override
    public void remove(OreRecyclerBar visualObject) {
        OreRecyclerBar bar = bars.remove(visualObject.getObjectId());
        WorldContext.remove(bar);
    }

    @Override
    public void update(OreRecyclerBar visualObject, OreRecyclerBarData visualData) {
        visualObject.applyData(visualData);
    }

}
