package dev.matswuuu.simulator.alien.event.meteorshower;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.bukkit.entity.Player;
import ru.cristalix.core.util.ProfileUtil;

@EqualsAndHashCode(callSuper = true)
@Data
public class MeteorShowerPlayerMetadata extends EventPlayerMetadata {

    private String pickaxe;

    @Override
    public void setBaseFrom(Player player) {
        super.setBaseFrom(player);

        PlayerProfile playerProfile = player.getPlayerProfile();
        this.pickaxe = ProfileUtil.getProperties(playerProfile, "pickaxe");
    }

}
