package dev.matswuuu.simulator.alien.mine.ufo;

import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import ru.cristalix.core.tinyprotocol.ProtocolInjector;
import ru.cristalix.core.util.UtilEntity;

public class EntityUfo extends EntityGhast {

    public EntityUfo(World world) {
        super(world);
        setSize(1, 2);
        this.moveController = new ControllerMoveFlying(this);
        this.navigation = new NavigationFlying(this, world);

        setNoGravity(true);
        setSilent(true);
        setHealth(getMaxHealth());
        UtilEntity.setHitboxSize(this, 2, 1.7F);
    }

    @Override
    public void initAttributes() {
        super.initAttributes();
        this.getAttributeInstance(net.minecraft.server.v1_12_R1.GenericAttributes.maxHealth).setValue(999);
        this.getAttributeMap().b(net.minecraft.server.v1_12_R1.GenericAttributes.e);
    }

    @Override
    public void r() {
        goalSelector.a(2, new PathfinderGoalFloat(this));
    }

    @Override
    public void B_() {
        super.B_();
        System.out.println(moveController.b());
    }

    @Override
    public NavigationAbstract b(World world) {
        return navigation;
    }

    public void navigateTo(Location target, double speed) {
        navigation.a(target.getX(), target.getY(), target.getZ(), speed);
    }
//
    public void stopNavigation() {
        navigation.p();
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
