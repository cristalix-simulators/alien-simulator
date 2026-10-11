package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.simulator.config.ConfigSchemaGenerator;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import tools.jackson.databind.ObjectMapper;

public class AlienSchemaGenerator {

    static void main() {
        ObjectMapperModule objectMapperModule = new AlienObjectMapperModule();
        ObjectMapper objectMapper = objectMapperModule.buildMapper();
        AlienConfigModule configModule = new AlienConfigModule(objectMapper);
        ConfigSchemaGenerator.generate("alien-simulator", configModule);
    }

}
