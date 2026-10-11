package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public enum TargetStrategy {

    RANDOM {
        @Override
        public Player pickTarget(HydraService service, Location origin) {
            List<Player> players = service.alivePlayers();
            if (players.isEmpty()) return null;
            return players.get(ThreadLocalRandom.current().nextInt(players.size()));
        }
    },
    FARTHEST {
        @Override
        public Player pickTarget(HydraService service, Location origin) {
            return service.alivePlayers().stream()
                    .max(Comparator.comparingDouble(player -> player.getLocation().distanceSquared(origin)))
                    .orElse(null);
        }
    },
    TOP_DAMAGER {
        @Override
        public Player pickTarget(HydraService service, Location origin) {
            return service.alivePlayers().stream()
                    .max(Comparator.comparingDouble(service::damageOf))
                    .orElse(null);
        }
    };

    public abstract Player pickTarget(HydraService service, Location origin);

}
