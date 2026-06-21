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

    public final String OPEN_INCUBATOR_SLOT_PLACE_MENU = register("op-inc-p-slot");
    public final String REQUEST_INCUBATOR_SLOT_ITEMS_MENU = register("req-op-inc-p-sl");
    public final String RESPONSE_INCUBATOR_SLOT_ITEMS_MENU = register("res-op-inc-p-sl");
    public final String OPEN_INCUBATOR_SLOT_INFO_MENU = register("op-inc-slot");
    public final String INTERACT_INCUBATOR_SLOT = register("intr-inc-slot");
    public final String PLACE_SLOT_OCCUPANT = register("place-inc-occ");
    public final String REMOVE_SLOT_OCCUPANT = register("rem-inc-occ");
    public final String SKIP_EGG_GROWING = register("skip-egg-grow");

    public final String OPEN_AUTO_GROWER_MENU = register("o-auto-grow");
    public final String REQUEST_AUTO_GROWER_MENU = register("req-auto-grow");
    public final String RESPONSE_AUTO_GROWER_MENU = register("res-auto-grow");
    public final String FILL_AUTO_GROWER_EGGS = register("fill-auto-eggs");
    public final String CLAIM_ALL_GROWER_ALIENS = register("claim-aw-al");
    public final String UPDATE_AUTO_GROWER = register("upd-auto-grow");

    public final String CLICK_DONATE_BUTTON = register("click-donate");
    public final String CLICK_TUTORIAL_BUTTON = register("click-tutorial");

    private String register(String name) {
        String channel = PREFIX + name;
        if (REGISTERED_CHANNELS.contains(channel)) {
            throw new IllegalStateException(String.format("Duplicate channel: %s", channel));
        }

        REGISTERED_CHANNELS.add(channel);
        return channel;
    }

}
