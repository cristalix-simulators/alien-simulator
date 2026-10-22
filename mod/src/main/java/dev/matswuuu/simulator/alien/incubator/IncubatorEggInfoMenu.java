package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class IncubatorEggInfoMenu extends AbstractMenu {

    private static final double X = 500;

    private final DonateModal donateModal;

    private CompoundDisplay display;
    private Text nameText;
    private ProgressBar growBar;
    private Text growProgressText;
    private StatsLayout statsLayout;
    private AlienEvolutionLayout evolutionLayout;
    private Button skipGrowButton;

    private AlienEgg egg;
    private long startTime;
    private int slotId;
    private double discount;

    public IncubatorEggInfoMenu() {
        this.donateModal = new DonateModal();
        donateModal.setRequestChannel(AlienChannel.SKIP_EGG_GROWING);
        donateModal.setRequestPaylodSupplier(() -> new SkipEggGrowingPayload(slotId));

        HorizontalLayout topLayout = topLayout();
        Container growProgressBlock = growProgressBlock(X);
        this.statsLayout = new StatsLayout();
        statsLayout.setMaxWidth(X);
        this.evolutionLayout = new AlienEvolutionLayout(X);
        HorizontalLayout buttonsBlock = buttonsBlock(X);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, growProgressBlock, statsLayout, evolutionLayout, buttonsBlock);

        getRootElement()
                .addChild(layout);
        addModals(donateModal);
    }

    private HorizontalLayout topLayout() {
        this.display = new CompoundDisplay()
                .setSize(new V3(128, 128));
        this.nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setClientAutoSkip(80)
                .setScale(2);
        return new HorizontalLayout()
                .setSpacing(28)
                .addChild(display, nameText);
    }

    private Container growProgressBlock(double x) {
        Text progressTitleText = new Text(SimulatorI18n.of(AlienI18n.EGG_GROWTH_TITLE))
                .setOriginAndAlign(Relative.TOP_LEFT);
        this.growProgressText = new Text()
                .setOriginAndAlign(Relative.TOP_RIGHT);
        this.growBar = new ProgressBar()
                .setSize(new V3(x, 24))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        growBar.registerEvent(PreTickEvent.class, event -> {
            if (egg == null) return;

            double growProgress = egg.getGrowProgress(startTime);
            if (growProgress == 1) {
                close();
                return;
            }

            growBar.setProgressInstant(growProgress);
            growProgressText.setValue((int) (growProgress * 100) + "%");

            long secondsLeft = (egg.getGrowEndTime(startTime) - System.currentTimeMillis()) / 1000;
            growBar.setText(secondsLeft <= 0 ? "" : Enginex.formatSeconds((int) secondsLeft));

            int skipPrice = egg.getCurrentSkipGrowPrice(startTime);
            skipGrowButton.setText(SimulatorI18n.of(AlienI18n.EGG_SPEED_UP_FOR, NumberUtils.formatPrice(skipPrice, discount)));
            donateModal.setData(donateModal.getDisplayName(), skipPrice, donateModal.getDiscount(), donateModal.getPlayerBalance(), null);
        });
        return new Container()
                .setSize(new V3(x, 16 + 8 + 24))
                .addChild(progressTitleText, growProgressText, growBar);
    }

    private HorizontalLayout buttonsBlock(double x) {
        V3 buttonSize = new V3((x - 10) / 2, 38);

        ConfirmationElement removeElement = new ConfirmationElement()
                .setMessage(SimulatorI18n.of(AlienI18n.EGG_TAKE_CONFIRM));
        removeElement.registerEvent(ConfirmEvent.class, event -> {
            if (event.isConfirmed()) {
                MessageService.get().sendJson(AlienChannel.REMOVE_SLOT_OCCUPANT, new RemoveSlotOccupantPayload(slotId));
                close();
            }
        });
        ConfirmationModal removeModal = new ConfirmationModal(removeElement);
        addModal(removeModal);
        Button removeButton = new Button()
                .setText(SimulatorI18n.of(AlienI18n.EGG_REMOVE))
                .setButtonColor(ButtonColor.RED)
                .setSize(buttonSize);
        removeButton.registerEvent(ButtonLeftActionEvent.class, event -> removeModal.open());

        this.skipGrowButton = new Button()
                .setButtonColor(ButtonColor.PURPLE)
                .setSize(buttonSize);
        skipGrowButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            donateModal.setOnSuccessPurchase(this::close);
            donateModal.load("skip-egg-grow");
            donateModal.open();
        });

        return new HorizontalLayout()
                .setSpacing(10)
                .addChild(removeButton, skipGrowButton);
    }

    public void setEgg(String slotDisplayName, int slotId, double discount, AlienEgg egg) {
        this.egg = egg;
        this.startTime = egg.getGrowStartTime();
        this.slotId = slotId;
        this.discount = discount;

        display.apply(egg);
        nameText.setValue(egg.getDisplayName());
        statsLayout.setStats(egg.getAlien().getStats());
        evolutionLayout.setEvolutionDefinitions(egg.getEvolutions(), egg.getEvolutionRange());

        setHeader(slotDisplayName);
    }

}
