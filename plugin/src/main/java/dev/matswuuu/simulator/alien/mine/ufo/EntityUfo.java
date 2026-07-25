package dev.matswuuu.simulator.alien.mine.ufo;

import net.minecraft.server.v1_12_R1.ControllerMoveFlying;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityBat;
import net.minecraft.server.v1_12_R1.NavigationFlying;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;
import ru.cristalix.core.util.UtilEntity;

public class EntityUfo extends EntityBat {

    public EntityUfo(World world) {
        super(world);
        this.setAsleep(false);
        this.goalSelector.clear();
        this.targetSelector.clear();
        this.navigation = new NavigationFlying(this, world);
        this.moveController = new ControllerMoveFlying(this);
        this.persistent = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        this.setSilent(true);
        this.setHealth(this.getMaxHealth());
        UtilEntity.setHitboxSize(this, 1, 2);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void M() {
    }

    @Override
    public void initAttributes() {
        super.initAttributes();
        this.getAttributeInstance(net.minecraft.server.v1_12_R1.GenericAttributes.maxHealth).setValue(999);
        this.getAttributeMap().b(net.minecraft.server.v1_12_R1.GenericAttributes.e);
    }

    public void navigateTo(Location target, double speed) {
        this.setJumpMovementFactor((float) speed);
        this.navigation.a(target.getX(), target.getY(), target.getZ(), speed);
    }

    public void stopNavigation() {
        this.navigation.p();
    }

    public boolean isNavigating() {
        return !this.navigation.o();
    }

    public boolean isWithinDistance(Location location, double maxDistance) {
        double dx = this.locX - location.getX();
        double dy = this.locY - location.getY();
        double dz = this.locZ - location.getZ();
        return (dx * dx + dy * dy + dz * dz) <= maxDistance * maxDistance;
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public void C(Entity entity) {
    }

    @Override
    public boolean damageEntity(net.minecraft.server.v1_12_R1.DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean P() {
        return false;
    }

}
