package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class UfoDocument extends GameObjectDocument<ServerUfo> {

    private Set<RawOreItemDocument> bag = new HashSet<>();

    @Override
    protected ServerUfo read() {
        return new ServerUfo();
    }

    @Override
    protected void write(ServerUfo object) {
        super.write(object);
        setBag(object.getBag().values().stream()
                .map(GameObjectDocument::<RawOreItem, RawOreItemDocument>from)
                .collect(Collectors.toSet()));
    }

    @Override
    protected void bind(ServerUfo object) {
        object.setName(getName());
        object.setBag(getBag().stream()
                .map(GameObjectDocument::<RawOreItem, RawOreItemDocument>to)
                .collect(Collectors.toMap(GameObject::getName, Function.identity())));
    }

}
