package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.util.WorldUtils;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.EntityZombie;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;

/**
 * The physical tower: a stationary, damageable objective wearing a Bedrock model.
 *
 * <p>Modelled on {@code HydraEntity}. The duplication is deliberate — extracting a shared base
 * would put the shipped galactic-boss event in the blast radius of this feature for no functional
 * gain. Merging the two is a worthwhile follow-up.
 *
 * <p>A {@code Slime} is used rather than a zombie because {@code Entity#setSize} is {@code final}
 * on {@code EntityZombie}, so a zombie's hitbox cannot be resized at all.
 */
@Getter
public class EntityTower extends EntityZombie {

    public EntityTower(World world) {
        super(world);

        this.persistent = true;
        this.fallDistance = 0;
        setSilent(true);
        setNoAI(true);

    }

    public Location getLocation() {
        return new Location(world.world, getX(), getY(), getZ());
    }

//    public boolean isAlive() {
//        return !entity.isDead() && entity.isValid() && entity.getHealth() > 0;
//    }
//
//    public double getMaxHealth() {
//        return entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
//    }
//
//    public void damage(double amount) {
//        if (!isAlive() || amount <= 0) {
//            return;
//        }
//        entity.damage(amount);
//    }
//
//    public void remove() {
//        entity.remove();
//    }

}
