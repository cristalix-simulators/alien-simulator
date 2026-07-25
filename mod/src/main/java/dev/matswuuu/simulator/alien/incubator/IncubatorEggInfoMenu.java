package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.util.VisualUtils;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collections;

public class IncubatorEggInfoMenu extends AbstractMenu {

    private static final double X = 500;

    private CompoundDisplay display;
    private Text nameText;
    private Text descriptionText;
    private CarvedRectangle descriptionCarved;
    private ProgressBar growBar;
    private Text growProgressText;
    private Text statsTitleText;
    private VerticalLayout statsLayout;
    private Flex evolutionLayout;
    private ConfirmationElement skipElement;
    private Button skipGrowButton;

    private GameEgg egg;
    private int slotId;
    private double discount;

    public IncubatorEggInfoMenu() {
        HorizontalLayout topLayout = topLayout();
        CarvedRectangle descriptionBlock = descriptionBlock(X);
        Container growProgressBlock = growProgressBlock(X);
        VerticalLayout statsBlock = statsBlock(X);
        VerticalLayout evolutionBlock = evolutionsBlock(X);
        HorizontalLayout buttonsBlock = buttonsBlock(X);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, descriptionBlock, growProgressBlock, statsBlock, evolutionBlock, buttonsBlock);

        getRootElement()
                .addChild(layout);
    }

    private VerticalLayout block(double x,
                                 String title,
                                 AbstractElement<?> element) {
        Text titleText = new Text(title)
                .setId("title_text");
        Rectangle line = new Rectangle()
                .setColor(Palette.GRAY_62)
                .setSize(new V3(x, 2));
        return new VerticalLayout()
                .setSpacing(8)
                .addChild(titleText, line, element);
    }

    private HorizontalLayout topLayout() {
        this.display = new CompoundDisplay()
                .setSize(new V3(128, 128));
        this.nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setAutoSkip(300)
                .setScale(2);
        return new HorizontalLayout()
                .setSpacing(28)
                .addChild(display, nameText);
    }

    private CarvedRectangle descriptionBlock(double x) {
        this.descriptionText = new Text()
                .setAutoSkip(x - 28)
                .setPos(new V3(14, 14));
        this.descriptionCarved = new CarvedRectangle()
                .setSize(new V3(x, 0))
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(descriptionText);
        return descriptionCarved;
    }

    private Container growProgressBlock(double x) {
        Text progressTitleText = new Text("Рост")
                .setOriginAndAlign(Relative.TOP_LEFT);
        this.growProgressText = new Text()
                .setOriginAndAlign(Relative.TOP_RIGHT);
        this.growBar = new ProgressBar()
                .setSize(new V3(x, 24))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        growBar.setProgressInstant(0.2);
        growBar.registerEvent(PreTickEvent.class, event -> {
            if (egg == null) return;

            double growProgress = egg.getGrowProgress();
            if (growProgress == 1) {
                close();
                return;
            }

            growBar.setProgressInstant(growProgress);
            growProgressText.setValue((int) (growProgress * 100) + "%");

            long secondsLeft = (egg.getGrowEndTime() - System.currentTimeMillis()) / 1000;
            growBar.setText(secondsLeft <= 0 ? "" : Enginex.formatSeconds((int) secondsLeft));

            String skipPrice = NumberUtils.formatPrice(egg.getCurrentSkipGrowPrice(), discount);
            skipGrowButton.setText(String.format("Ускорить за %s", skipPrice));
            skipElement.setMessage(String.format("Вы уверены, что хотите моментально улучшить яйцо за %s?", skipPrice));
        });
        return new Container()
                .setSize(new V3(x, 16 + 8 + 24))
                .addChild(progressTitleText, growProgressText, growBar);
    }

    private VerticalLayout statsBlock(double x) {
        this.statsLayout = new VerticalLayout();
        Mask statsMask = new Mask()
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(statsLayout);
        statsLayout.registerEvent(LayoutRescaleEvent.class, Event -> statsMask.setSize(statsLayout.getSize()));
        VerticalLayout statsBlock = block(x, "", statsMask);
        this.statsTitleText = statsBlock.getElementById("title_text", Text.class);
        return statsBlock;
    }

    private VerticalLayout evolutionsBlock(double x) {
        this.evolutionLayout = new Flex(LayoutPriority.HORIZONTAL, x)
                .setSpacing(10);
        return block(x, "Возможные эволюции", evolutionLayout);
    }

    private HorizontalLayout buttonsBlock(double x) {
        V3 buttonSize = new V3((x - 10) / 2, 38);

        ConfirmationElement removeElement = new ConfirmationElement()
                .setMessage("§cВы уверены, что хотите забрать яйцо? Время вылупления сбросится!");
        removeElement.registerEvent(ConfirmEvent.class, event -> {
            MessageService.get().sendJson(AlienChannel.REMOVE_SLOT_OCCUPANT, new RemoveSlotOccupantPayload(slotId));
            close();
        });
        ConfirmationModal removeModal = new ConfirmationModal(removeElement);
        addModal(removeModal);
        Button removeButton = new Button()
                .setText("Убрать")
                .setButtonColor(ButtonColor.RED)
                .setSize(buttonSize);
        removeButton.registerEvent(ButtonLeftActionEvent.class, event -> removeModal.open());


        this.skipElement = new ConfirmationElement();
        skipElement.registerEvent(ConfirmEvent.class, event -> {
            MessageService.get().sendJson(AlienChannel.SKIP_EGG_GROWING, new SkipEggGrowingPayload(slotId));
            close();
        });
        ConfirmationModal skipModal = new ConfirmationModal(skipElement);
        addModal(skipModal);
        this.skipGrowButton = new Button()
                .setButtonColor(ButtonColor.PURPLE)
                .setSize(buttonSize);
        skipGrowButton.registerEvent(ButtonLeftActionEvent.class, event -> skipModal.open());

        return new HorizontalLayout()
                .setSpacing(10)
                .addChild(removeButton, skipGrowButton);
    }

    public void setEgg(String slotDisplayName, int slotId, double discount, GameEgg egg) {
        this.egg = egg;
        this.slotId = slotId;
        this.discount = discount;

        display.apply(egg);
        nameText.setValue(egg.getDisplayName());
        descriptionText.setValue(egg.getDescription());
        descriptionCarved.setSizeY(14 + (16 + 8) * descriptionText.getLines().length + 14);

        StatRangeSet statRangeSet = egg.getAlien().getStats();
        IntRange statCount = statRangeSet.getCount();
        statsTitleText.setValue(String.format("Статы (от %s до %s)", statCount.getMin(), statCount.getMax()));
        int i = 0;
        statsLayout.clearChildren();
        for (StatRange<?> statRange : statRangeSet.getStats()) {
            Text keyText = new Text(statRange.getName())
                    .setPos(new V3(8, 0))
                    .setOriginAndAlign(Relative.LEFT);
            Text valueText = new Text(statRange.getDisplayValue())
                    .setPos(new V3(-8, 0))
                    .setOriginAndAlign(Relative.RIGHT);
            Rectangle container = new Rectangle()
                    .setSize(new V3(X, 32))
                    .setColor(i++ % 2 == 0 ? Palette.GRAY_DARK_62 : Palette.GRAY_62)
                    .addChild(keyText, valueText);
            statsLayout.addChild(container);
        }

        evolutionLayout.clearChildren();
        for (AlienEvolutionDefinition evolution : egg.getEvolutions()) {
            Text evolutionText = new Text(evolution.getDisplayName());
            VerticalLayout layout = new VerticalLayout()
                    .setInset(6)
                    .setCarveSize(2)
                    .setColor(Palette.RED)
                    .addChild(evolutionText);
            Tooltip.add(layout, () -> Tooltip.update(
                    evolution.getDisplayName(), Collections.emptyList(), evolution.getDescription()));
            evolutionLayout.addChild(layout);
        }

        setHeader(slotDisplayName);
    }

}
