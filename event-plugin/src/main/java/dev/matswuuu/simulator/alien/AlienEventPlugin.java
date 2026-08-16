package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.alien.config.AlienEventConfigModule;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;

public class AlienEventPlugin extends EventPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(new ObjectMapperModule())
                .configure(builder -> {

                });
        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        AlienEventConfigModule configModule = registerModule(new AlienEventConfigModule(objectMapper));
        registerModule(new WadaModule(this, false));
        registerModule(new AlienEventModule(this, objectMapper, configModule));
    }

}
