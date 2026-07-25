package dev.matswuuu.simulator.alien.visual.donate;

import dev.matswuuu.simulator.alien.world.DonateButtonData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public class DonateButton extends WorldVisualObject {

    private final DonateButtonData data;
    private ToDoubleFunction<SimulatorPlayer> discountProvider = _ -> 0;
    private Predicate<SimulatorPlayer> purchaseStateProvider = _ -> false;
    private Consumer<SimulatorPlayer> onClick = _ -> {};

    public DonateButton(Location location) {
        this.data = new DonateButtonData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(SimulatorPlayer simulatorPlayer) {
        DonateButtonData data = this.data.copy();
        data.setDiscount(discountProvider.applyAsDouble(simulatorPlayer));
        data.setPurchased(purchaseStateProvider.test(simulatorPlayer));
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setPos(MessageUtils.toArray(location));
    }

    public void setLocationAndRotation(Location location) {
        setLocation(location);
        setRotation(location.getYaw(), location.getPitch());
    }

    public void setRotation(double[] rotation) {
        data.setRotation(rotation);
    }

    public void setRotation(float yaw, float pitch) {
        setRotation(new double[] {
                normalizeRotation(pitch),
                normalizeRotation(yaw),
                0
        });
    }

    private double normalizeRotation(float rotation) {
        double normalized = rotation % 360;
        return normalized < 0 ? normalized + 360 : normalized;
    }

    public void setPrice(int price) {
        data.setPrice(price);
    }

    public void setSize(double[] size) {
        data.setSize(size);
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void setDiscountProvider(ToDoubleFunction<T> discountProvider) {
        this.discountProvider = simulatorPlayer -> discountProvider.applyAsDouble((T) simulatorPlayer);
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void setPurchaseStateProvider(Predicate<T> purchaseStateProvider) {
        this.purchaseStateProvider = simulatorPlayer -> purchaseStateProvider.test((T) simulatorPlayer);
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void setOnClick(Consumer<T> onClick) {
        this.onClick = simulatorPlayer -> onClick.accept((T) simulatorPlayer);
    }

    public void click(SimulatorPlayer simulatorPlayer) {
        onClick.accept(simulatorPlayer);
    }

}
