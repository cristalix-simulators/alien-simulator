package dev.matswuuu.simulator.alien.meteorshower.player;


import dev.matswuuu.simulator.event.player.EventPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class MeteorShowerPlayer extends EventPlayer {

    private int points;

    public MeteorShowerPlayer(UUID id) {
        super(id);
    }

}
