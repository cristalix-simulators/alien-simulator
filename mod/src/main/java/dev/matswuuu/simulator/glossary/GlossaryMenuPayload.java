package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class GlossaryMenuPayload {

    private int total;
    private List<ObjectData> objects;

    @Data
    public static class ObjectData {

        private GameObjectDefinition<?> definition;
        private String location;
        private boolean available;

    }

}
