package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public class AlienPlayerInventory {

    private Map<String, Integer> limits = new HashMap<>();
    private int defaultItemLimit;
    private List<Alien> aliens = new ArrayList<>();
    private List<GameObject> items = new ArrayList<>();

    private String getType(GameObject object) {
        return GameObject.REGISTRY.getSubtype(object.getClass());
    }

    public int getLimit(GameObject object) {
        return limits.getOrDefault(getType(object), defaultItemLimit);
    }

    public long countItem(GameObject object) {
        String type = getType(object);
        return items.stream()
                .filter(item -> getType(item).equals(type))
                .count();
    }

    public AddResult addItem(GameObject item) {
        int limit = getLimit(item);
        long count = countItem(item);
        if (count < limit) {
             items.add(item);
             return AddResult.SUCCESS;
        } else {
            return AddResult.LIMIT_REACHED;
        }
    }

    public void removeItem(GameObject item) {
        items.remove(item);
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject> Optional<T> getItem(String name) {
        return items.stream()
                .filter(item -> item.getName().equals(name))
                .findFirst()
                .map(item -> (T) item);
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject> Optional<T> getItem(UUID itemId) {
        return items.stream()
                .filter(item -> item instanceof IdentifiableGameObject identifiable &&
                        identifiable.getId().equals(itemId))
                .findFirst()
                .map(item -> (T) item);
    }

    public <T extends GameObject> List<T> getItems(Class<T> itemClass) {
        return items.stream()
                .filter(itemClass::isInstance)
                .map(itemClass::cast)
                .toList();
    }

    public AddResult addAlien(Alien alien) {
        int limit = getLimit(alien);
        long count = aliens.size();
        if (count < limit) {
            aliens.add(alien);
            return AddResult.SUCCESS;
        } else {
            return AddResult.LIMIT_REACHED;
        }
    }

    public void removeAlien(Alien alien) {
        aliens.remove(alien);
    }

    public Optional<Alien> getAlien(UUID alienId) {
        return aliens.stream()
                .filter(alien -> alien.getId().equals(alienId))
                .findFirst();
    }

    public enum AddResult {
        SUCCESS,
        LIMIT_REACHED
    }

}
