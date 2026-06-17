package dev.matswuuu.simulator.alien.visual.tutorial;

import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class TutorialButtonConfig {

    private Set<TutorialButtonDefinition> buttons = Collections.emptySet();

}
