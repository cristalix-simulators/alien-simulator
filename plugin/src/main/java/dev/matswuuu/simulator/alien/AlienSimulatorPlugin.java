package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.NamedType;

public class AlienSimulatorPlugin extends SimulatorPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(new ObjectMapperModule())
                .configure(builder -> {
                    builder.registerSubtypes(
                            new NamedType(GameEgg.class, GameEgg.TYPE)
                    );
                });
        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        AlienConfigModule configModule = registerModule(new AlienConfigModule(objectMapper));
        registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));
        registerModule(new WadaModule(this));
        registerModule(new AlienSimulatorModule(this, objectMapper, configModule));
    }

}
