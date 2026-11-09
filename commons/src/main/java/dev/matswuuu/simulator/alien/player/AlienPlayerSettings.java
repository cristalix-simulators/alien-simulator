package dev.matswuuu.simulator.alien.player;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AlienPlayerSettings extends SimulatorPlayerSettings {

    @SerializedName("enableAutoSell")
    private boolean enableAutoSell = true;
    @SerializedName("enableAutoMerge")
    private boolean enableAutoMerge = true;

}
