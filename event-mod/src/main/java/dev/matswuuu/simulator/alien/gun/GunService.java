package dev.matswuuu.simulator.alien.gun;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

public class GunService implements Bean {

    @Override
    public void init() {
        MessageService.registerListener(
                GunShootPayload.class, GunShootPayload.CHANNEL,
                this::renderLaser
        );
    }

    private void renderLaser(GunShootPayload payload) {
        double speed = payload.getProjectileSpeed();
        int lifetimeTicks = speed > 0
                ? Math.max(1, (int) Math.round(payload.getRange() / speed * 20))
                : 6;
        LaserBeam beam = new LaserBeam(
                payload.getRange(),
                payload.getDirX(), payload.getDirY(), payload.getDirZ(),
                lifetimeTicks
        );
        beam.setPos(new V3(payload.getX(), payload.getY(), payload.getZ()))
                .setRenderSize(new V3(payload.getRange(), 1, 1))
                .setWorldRenderDistance(Math.max(payload.getRange(), 1));
        WorldContext.add(beam);
    }

}