package dev.matswuuu.simulator.alien;

import lombok.experimental.UtilityClass;

import java.util.HashSet;
import java.util.Set;

@UtilityClass
public class AlienChannel {

    private final Set<String> REGISTERED_CHANNELS = new HashSet<>();
    public final String NAMESPACE = "sim";
    public final String PREFIX = NAMESPACE + ":";


    public final String OPEN_SHOP_MENU = register("o-shop-menu");
    public final String BUY_SHOP_PRODUCT = register("buy-shop-p");


    private String register(String name) {
        String channel = PREFIX + name;
        if (REGISTERED_CHANNELS.contains(channel)) {
            throw new IllegalStateException(String.format("Duplicate channel: %s", channel));
        }

        REGISTERED_CHANNELS.add(channel);
        return channel;
    }

}
