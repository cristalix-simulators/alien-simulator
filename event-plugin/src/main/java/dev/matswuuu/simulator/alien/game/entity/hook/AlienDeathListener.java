package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;

/**
 * Notified when an alien mob dies, so the hosting event can credit the killer.
 *
 * <p>The killer is the attacker of the fatal {@code DamageSource}, read through
 * {@link net.minecraft.server.v1_12_R1.EntityDamageSource#getEntity()} and narrowed to
 * {@link EntityHuman}. It is {@code null} when the mob was not killed by a player.
 */
public interface AlienDeathListener {

    void onAlienDeath(AbstractEntity alien, EntityHuman killer);

}
