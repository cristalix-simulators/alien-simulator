package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.stat.Stat;
import javafx.beans.property.ObjectProperty;
import lombok.Data;

import java.util.Set;
import java.util.UUID;

@Data
public class AlienEvolution implements IdentifiableGameObject {

    private UUID id;
    private String name;
    private String displayName;
    private Set<Stat> stats;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return "";
    }

}
