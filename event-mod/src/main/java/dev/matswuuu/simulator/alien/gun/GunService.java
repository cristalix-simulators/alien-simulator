package dev.matswuuu.simulator.alien.gun;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

public class GunService implements Bean {

    @Override
    public void init() {
        MessageService.registerListener(
                GunShootPayload.class, GunShootPayload.CHANNEL,
                this::renderBolt
        );
    }

    private void renderBolt(GunShootPayload payload) {
        V3 dir = MessageUtils.from(payload.getDir());
        V3 pos = MessageUtils.from(payload.getPos());
        BlasterBolt bolt = new BlasterBolt(
                pos,
                dir,
                payload.getRange(),
                payload.getProjectileSpeed(),
                payload.getHitDistance()
        );
        WorldContext.add(bolt);
    }

}
