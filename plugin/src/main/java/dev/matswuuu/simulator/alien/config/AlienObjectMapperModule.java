package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.alien.persistent.EvolutionCleanserDocument;
import dev.matswuuu.simulator.alien.alien.persistent.EvolutionSelectorDocument;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescuePlayerMetadata;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueProperties;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossPlayerMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossProperties;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerPlayerMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerProperties;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionPlayerMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionProperties;
import dev.matswuuu.simulator.alien.incubator.hint.IncubatorSlotHint;
import dev.matswuuu.simulator.alien.incubator.hint.MergeAlienHint;
import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.persistent.*;
import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.persistence.AlienPlayerSettingsDocument;
import dev.matswuuu.simulator.alien.requirement.config.*;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.alien.world.OreRecyclerBarData;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import tools.jackson.databind.jsontype.NamedType;

public class AlienObjectMapperModule extends ObjectMapperModule {

    public AlienObjectMapperModule() {
        configure(builder -> {
            builder.registerSubtypes(
                    new NamedType(IncubatorSlotData.class, IncubatorSlotData.TYPE),
                    new NamedType(OreRecyclerBarData.class, OreRecyclerBarData.TYPE),

                    new NamedType(AlienEgg.class, AlienEgg.TYPE),
                    new NamedType(Alien.class, Alien.TYPE),
                    new NamedType(Ore.class, Ore.TYPE),
                    new NamedType(RawOreItem.class, RawOreItem.TYPE),
                    new NamedType(OrePickaxe.class, OrePickaxe.TYPE),
                    new NamedType(Ufo.class, Ufo.TYPE),
                    new NamedType(ServerUfo.class, Ufo.TYPE),
                    new NamedType(Evolite.class, Evolite.TYPE),
                    new NamedType(EvolutionCleanser.class, EvolutionCleanser.TYPE),
                    new NamedType(EvolutionSelector.class, EvolutionSelector.TYPE),
                    new NamedType(MineRefresher.class, MineRefresher.TYPE),

                    new NamedType(AlienPlayerSettingsDocument.class, "alien"),
                    new NamedType(GameEggDocument.class, AlienEgg.TYPE),
                    new NamedType(AlienDocument.class, Alien.TYPE),
                    new NamedType(OreDocument.class, Ore.TYPE),
                    new NamedType(RawOreItemDocument.class, RawOreItem.TYPE),
                    new NamedType(OrePickaxeDocument.class, OrePickaxe.TYPE),
                    new NamedType(UfoDocument.class, Ufo.TYPE),
                    new NamedType(EvoliteDocument.class, Evolite.TYPE),
                    new NamedType(EvolutionCleanserDocument.class, EvolutionCleanser.TYPE),
                    new NamedType(EvolutionSelectorDocument.class, EvolutionSelector.TYPE),
                    new NamedType(MineRefresherDocument.class, MineRefresher.TYPE),

                    new NamedType(EggRescueProperties.class, EggRescueMetadata.TYPE),
                    new NamedType(GalacticBossProperties.class, GalacticBossMetadata.TYPE),
                    new NamedType(MeteorShowerProperties.class, MeteorShowerMetadata.TYPE),
                    new NamedType(StarExpeditionProperties.class, StarExpeditionMetadata.TYPE),

                    new NamedType(EggRescuePlayerMetadata.class, EggRescueMetadata.TYPE),
                    new NamedType(GalacticBossPlayerMetadata.class, GalacticBossMetadata.TYPE),
                    new NamedType(MeteorShowerPlayerMetadata.class, MeteorShowerMetadata.TYPE),
                    new NamedType(StarExpeditionPlayerMetadata.class, StarExpeditionMetadata.TYPE),

                    new NamedType(GrowAlienRequirement.class, "grow-alien"),
                    new NamedType(PlaceEggRequirement.class, "place-egg"),
                    new NamedType(MergeAlienRequirement.class, "merge-alien"),
                    new NamedType(MineOreRequirement.class, "mine-ore"),
                    new NamedType(RecycleOreRequirement.class, "recycle-ore"),
                    new NamedType(ApplyEvoliteRequirement.class, "apply-evolite"),

                    new NamedType(IncubatorSlotHint.class, IncubatorSlotHint.TYPE),
                    new NamedType(MergeAlienHint.class, MergeAlienHint.TYPE)
            );
        });
    }

}
