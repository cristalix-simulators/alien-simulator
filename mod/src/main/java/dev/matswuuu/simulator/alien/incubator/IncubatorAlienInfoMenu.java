package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;

public class IncubatorAlienInfoMenu extends AbstractMenu {

    private static final double X = 500;

    private final ApplyEvoliteModal applyEvoliteModal;
    private final ClearEvolutionModal clearEvolutionModal;

    private CompoundDisplay display;
    private Text nameText;
    private StatsLayout statsLayout;
    private AlienEvolutionLayout evolutionLayout;
    private Button applyEvoliteButton;
    private Button clearEvolutionButton;
    private Button lockButton;
    private Collection<AlienEvolution> alienEvolutions;
    private boolean locked;

    private UIHintElement applyEvoliteHint;
    private UIHintElement clearEvolutionHint;
    private UIHintElement removeHint;

    private int slotId;

    public IncubatorAlienInfoMenu() {
        DonateModal donateModal = new DonateModal();
        this.applyEvoliteModal = new ApplyEvoliteModal(donateModal);
        this.clearEvolutionModal = new ClearEvolutionModal(donateModal);

        HorizontalLayout topLayout = topLayout();
        this.statsLayout = new StatsLayout();
        statsLayout.setMaxWidth(X);
        this.evolutionLayout = new AlienEvolutionLayout(X);

        HorizontalLayout evolutionButtons = evolutionButtonsBlock(X);
        HorizontalLayout buttonsBlock = buttonsBlock(X);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, statsLayout, evolutionLayout, evolutionButtons, buttonsBlock);

        getRootElement()
                .addChild(layout);
        addTopLevelModals(donateModal);
        addModals(applyEvoliteModal, clearEvolutionModal);

        TutorialSequence tutorialSequence = new TutorialSequence("alien.auto-incubator-slot-menu");
        tutorialSequence.addHint(
                applyEvoliteHint,
                clearEvolutionHint,
                removeHint
        );

        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);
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

    private HorizontalLayout evolutionButtonsBlock(double x) {
        V3 buttonSize = new V3((x - 10) / 2, 38);
        this.applyEvoliteButton = new Button()
                .setButtonColorInstant(ButtonColor.BLUE)
                .setText(SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_BUTTON))
                .setSize(buttonSize);
        applyEvoliteButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            applyEvoliteModal.setSlotId(slotId);
            applyEvoliteModal.open();
        });

        this.clearEvolutionButton = new Button(SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_BUTTON))
                .setButtonColorInstant(ButtonColor.PURPLE)
                .setSize(buttonSize);
        clearEvolutionButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            clearEvolutionModal.setSlotId(slotId);
            clearEvolutionModal.setEvolutions(alienEvolutions);
            clearEvolutionModal.open();
        });

        this.applyEvoliteHint = new UIHintElement("evolite", applyEvoliteButton)
                .setText(SimulatorI18n.of(AlienI18n.ALIEN_INFO_APPLY_HINT))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        this.clearEvolutionHint = new UIHintElement("clear-evolution", clearEvolutionButton)
                .setText(SimulatorI18n.of(AlienI18n.ALIEN_INFO_CLEAR_HINT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);

        return new HorizontalLayout()
                .setSpacing(10)
                .addChild(applyEvoliteHint, clearEvolutionHint);
    }

    private HorizontalLayout buttonsBlock(double x) {
        V3 buttonSize = new V3((x - 10) / 2, 38);

        this.lockButton = new Button()
                .setSize(buttonSize);
        lockButton.registerEvent(ButtonLeftActionEvent.class, event ->
                MessageService.get().sendJson(AlienChannel.SET_ALIEN_LOCKED, new SetAlienLockedPayload(slotId, !locked)));

        ConfirmationElement removeElement = new ConfirmationElement()
                .setMessage(SimulatorI18n.of(AlienI18n.ALIEN_INFO_TAKE_CONFIRM));
        removeElement.registerEvent(ConfirmEvent.class, event -> {
            if (event.isConfirmed()) {
                MessageService.get().sendJson(AlienChannel.REMOVE_SLOT_OCCUPANT, new RemoveSlotOccupantPayload(slotId));
                close();
            }
        });
        ConfirmationModal removeModal = new ConfirmationModal(removeElement);
        addModal(removeModal);
        Button removeButton = new Button()
                .setText(SimulatorI18n.of(AlienI18n.ALIEN_INFO_REMOVE))
                .setButtonColor(ButtonColor.RED)
                .setSize(buttonSize);
        removeButton.registerEvent(ButtonLeftActionEvent.class, event -> removeModal.open());

        this.removeHint = new UIHintElement("remove", removeButton)
                .setText(SimulatorI18n.of(AlienI18n.ALIEN_INFO_TAKE_HINT))
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM);

        return new HorizontalLayout()
                .setSpacing(10)
                .addChild(lockButton, removeHint);
    }

    public void setAlien(String slotDisplayName, int slotId, Alien alien, int maxEvolutions) {
        this.slotId = slotId;
        this.alienEvolutions = alien.getEvolutions();

        display.apply(alien);
        nameText.setValue(SimulatorI18n.of(AlienI18n.NAME_WITH_TIER,
                alien.getDisplayName(), NumberUtils.toRoman(alien.getTier())));
        statsLayout.setStats(alien.getStats());
        statsLayout.setEnabled(!alien.getStats().isEmpty());
        evolutionLayout.setEvolutions(alien.getEvolutions());
        evolutionLayout.setEnabled(!alien.getEvolutions().isEmpty());

        boolean canAddEvolution = alien.getEvolutions().size() < maxEvolutions;
        applyEvoliteButton
                .setButtonColorInstant(canAddEvolution ? ButtonColor.BLUE : ButtonColor.RED)
                .setText(canAddEvolution ? SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_BUTTON) : SimulatorI18n.of(AlienI18n.MAX_EVOLUTIONS_BUTTON))
                .setActiveInstant(canAddEvolution);

        boolean hasEvolutions = !alien.getEvolutions().isEmpty();
        clearEvolutionButton
                .setButtonColorInstant(hasEvolutions ? ButtonColor.BLUE : ButtonColor.RED)
                .setText(hasEvolutions ? SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_BUTTON) : SimulatorI18n.of(AlienI18n.EVOLUTION_NONE))
                .setActiveInstant(hasEvolutions);

        this.locked = alien.isLocked();
        lockButton
                .setButtonColorInstant(locked ? ButtonColor.PURPLE : ButtonColor.BLUE)
                .setText(locked ? "Разблокировать" : "Заблокировать");

        setHeader(slotDisplayName);
    }

}
