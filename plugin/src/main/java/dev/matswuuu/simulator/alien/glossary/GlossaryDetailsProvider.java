package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.simulator.game.GameObjectDefinition;

import java.util.Map;

public interface GlossaryDetailsProvider {

    Map<String, GlossaryObjectDetails> getDetails();

}
