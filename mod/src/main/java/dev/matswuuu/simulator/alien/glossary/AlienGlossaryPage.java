package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.glossary.GlossaryPage;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public class AlienGlossaryPage extends GlossaryPage {

    private final Text productionText = new Text();
    private final Text maxTierText = new Text();
    private final Text maxEvolutionsText = new Text();

    public AlienGlossaryPage(String pageId) {
        super(pageId);
        rightScroll.addChild(getCharacteristicsElement());
    }

    private Rectangle createCharacteristicsElement(int index,
                                                   String title,
                                                   Text valueText) {
        Text titleText = new Text(title)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT);
        valueText.setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        return new Rectangle()
                .setSize(new V3(766 - 28, 48))
                .setColor(index % 2 == 0 ? AbstractMenu.ROW_BACKGROUND : AbstractMenu.ROW_BACKGROUND_ALTERNATE)
                .addChild(titleText, valueText);
    }

    private AbstractElement<?> getCharacteristicsElement() {
        VerticalLayout layout = new VerticalLayout()
                .addChild(
                        createCharacteristicsElement(0, SimulatorI18n.of(AlienI18n.GLOSSARY_PRODUCTION), productionText),
                        createCharacteristicsElement(1, SimulatorI18n.of(AlienI18n.GLOSSARY_MAX_TIER), maxTierText),
                        createCharacteristicsElement(2, SimulatorI18n.of(AlienI18n.GLOSSARY_MAX_EVOLUTIONS), maxEvolutionsText)
                );

        Mask mask = new Mask()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(layout.getSize())
                .addChild(layout);
        layout.registerEvent(LayoutRescaleEvent.class, event -> mask.setSize(layout.getSize()));

        return AbstractMenu.getBlock(SimulatorI18n.of(AlienI18n.GLOSSARY_CHARACTERISTICS), 766, mask)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);
    }

    @Override
    protected GlossaryMenuPayload createRequest() {
        return new AlienGlossaryMenuPayload();
    }

    @Override
    protected Class<? extends GlossaryMenuPayload> responseType() {
        return AlienGlossaryMenuPayload.class;
    }

    @Override
    protected String requestChannel() {
        return AlienGlossaryMenuPayload.REQUEST_ALIEN_GLOSSARY;
    }

    @Override
    protected String responseChannel() {
        return AlienGlossaryMenuPayload.RESPONSE_ALIEN_GLOSSARY;
    }

    @Override
    protected List<ObjectData> extractObjects(GlossaryMenuPayload response) {
        AlienGlossaryMenuPayload alienPayload = (AlienGlossaryMenuPayload) response;
        List<AlienGlossaryMenuPayload.AlienObjectData> alienObjects = alienPayload.getAlienObjects();
        if (alienObjects == null) {
            return null;
        }
        return new ArrayList<>(alienObjects);
    }

    @Override
    protected void onSelect(ObjectData objectData) {
        if (!(objectData instanceof AlienGlossaryMenuPayload.AlienObjectData)) {
            return;
        }
        AlienGlossaryMenuPayload.AlienObjectData alien = (AlienGlossaryMenuPayload.AlienObjectData) objectData;

        productionText.setValue(alien.getProductionAmount().getFormatted());
        maxTierText.setValue(NumberUtils.toRoman(alien.getMaxTier()));
        maxEvolutionsText.setValue(String.valueOf(alien.getMaxEvolutions()));
    }

}
