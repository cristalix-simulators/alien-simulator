package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionListener;
import dev.matswuuu.world.zone.WorldZone;

public class AlienMergeZoneIntersectionListener extends ZoneIntersectionListener<AlienSimulatorPlayer> {

    public static final String ZONE = "merge-zone";

    public AlienMergeZoneIntersectionListener(WorldZone zone) {
        super(zone);
    }

    @Override
    public String getZoneName() {
        return zone.getName()
                + zone.getWorld().getUID()
                + zone.getCenter().getBlock().getBlockKey();
    }

    @Override
    public void onEnter(AlienSimulatorPlayer simulatorPlayer) {
        // Fully managed by client. This class is only used for
        // registering zone, so client will get them
    }

    @Override
    public void onExit(AlienSimulatorPlayer simulatorPlayer) {

    }

}
