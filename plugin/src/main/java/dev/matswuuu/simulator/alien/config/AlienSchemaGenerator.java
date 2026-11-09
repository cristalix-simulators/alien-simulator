package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.simulator.config.ConfigSchemaGenerator;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import tools.jackson.databind.ObjectMapper;

public class AlienSchemaGenerator {

    static void main() {
        System.setProperty("PROFILE", "null");

        ObjectMapperModule objectMapperModule = new AlienObjectMapperModule();
        ObjectMapper objectMapper = objectMapperModule.buildMapper();
        AlienConfigModule configModule = new AlienConfigModule(
                objectMapper,
                "null",
                "null",
                "null",
                "null"
        );
        ConfigSchemaGenerator.generate("alien-simulator", configModule);
    }

}
