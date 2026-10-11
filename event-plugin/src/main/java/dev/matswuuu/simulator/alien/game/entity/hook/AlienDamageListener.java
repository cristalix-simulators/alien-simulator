package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;

/**
 * Notified when an alien mob takes damage, so the hosting event can react.
 *
 * <p>The attacker is read from {@link net.minecraft.server.v1_12_R1.EntityDamageSource#getEntity()}
 * and narrowed to {@link EntityHuman}. It is never invoked at all for environmental damage, since
 * the narrowing is part of the call site, not a separate notification.
 *
 * <p>This exists rather than a direct read of the mob's built-in "last hurt by" state because
 * that field is an obfuscated NMS internal this repository does not otherwise depend on, and the
 * one consumer needs a timeout it controls.
 */
public interface AlienDamageListener {

    void onAlienDamaged(AbstractEntity alien, EntityHuman attacker);

}
