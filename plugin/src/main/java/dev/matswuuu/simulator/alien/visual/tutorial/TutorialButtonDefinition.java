package dev.matswuuu.simulator.alien.visual.tutorial;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TutorialButtonDefinition {

    @NotBlank
    private String location;

}
