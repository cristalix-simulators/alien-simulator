package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.alien.config.AlienEventConfigModule;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescuePlayerMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossPlayerMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerPlayerMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionPlayerMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.NamedType;

public class AlienEventPlugin extends EventPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(new ObjectMapperModule())
                .configure(builder -> {
                    builder.registerSubtypes(
                            new NamedType(EggRescuePlayerMetadata.class, EggRescueMetadata.TYPE),
                            new NamedType(GalacticBossPlayerMetadata.class, GalacticBossMetadata.TYPE),
                            new NamedType(MeteorShowerPlayerMetadata.class, MeteorShowerMetadata.TYPE),
                            new NamedType(StarExpeditionPlayerMetadata.class, StarExpeditionMetadata.TYPE)
                    );
                });
        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        AlienEventConfigModule configModule = registerModule(new AlienEventConfigModule(objectMapper));
        registerModule(new WadaModule(this, false));
        registerModule(new AlienEventModule(this, objectMapper, configModule));
    }

}
