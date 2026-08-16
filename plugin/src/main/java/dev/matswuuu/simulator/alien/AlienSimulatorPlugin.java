package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.event.EggRescueProperties;
import dev.matswuuu.simulator.alien.event.GalacticBossProperties;
import dev.matswuuu.simulator.alien.event.MeteorShowerProperties;
import dev.matswuuu.simulator.alien.event.StarExpeditionProperties;
import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.config.pickaxe.OrePickaxeDefinition;
import dev.matswuuu.simulator.alien.mine.persistent.*;
import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.visual.donate.DonateButton;
import dev.matswuuu.simulator.alien.world.*;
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
                            new NamedType(DonateButtonData.class, DonateButtonData.TYPE),
                            new NamedType(WorldTextData.class, WorldTextData.TYPE),
                            new NamedType(TutorialButtonData.class, TutorialButtonData.TYPE),
                            new NamedType(IncubatorSlotData.class, IncubatorSlotData.TYPE),
                            new NamedType(OreRecyclerBarData.class, OreRecyclerBarData.TYPE),

                            new NamedType(GameEgg.class, GameEgg.TYPE),
                            new NamedType(Alien.class, Alien.TYPE),
                            new NamedType(Ore.class, Ore.TYPE),
                            new NamedType(RawOreItem.class, RawOreItem.TYPE),
                            new NamedType(OrePickaxe.class, OrePickaxe.TYPE),
                            new NamedType(Ufo.class, Ufo.TYPE),
                            new NamedType(ServerUfo.class, Ufo.TYPE),
                            new NamedType(Evolite.class, Evolite.TYPE),

                            new NamedType(GameEggDocument.class, GameEgg.TYPE),
                            new NamedType(AlienDocument.class, Alien.TYPE),
                            new NamedType(OreDocument.class, Ore.TYPE),
                            new NamedType(RawOreItemDocument.class, RawOreItem.TYPE),
                            new NamedType(OrePickaxeDocument.class, OrePickaxe.TYPE),
                            new NamedType(UfoDocument.class, Ufo.TYPE),
                            new NamedType(EvoliteDocument.class, Evolite.TYPE),

                            new NamedType(EggRescueProperties.class, "egg-rescue"),
                            new NamedType(GalacticBossProperties.class, "galactic-boss"),
                            new NamedType(MeteorShowerProperties.class, "meteor-shower"),
                            new NamedType(StarExpeditionProperties.class, "star-expedition")
                    );
                });
        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        AlienConfigModule configModule = registerModule(new AlienConfigModule(objectMapper));
        registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));
        registerModule(new WadaModule(this, true));
        registerModule(new AlienSimulatorModule(this, objectMapper, configModule));
    }

}
