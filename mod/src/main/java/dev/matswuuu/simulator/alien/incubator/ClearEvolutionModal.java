package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.slot.AlienInfoPayload;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.Collection;
import java.util.Collections;

public class ClearEvolutionModal extends AbstractModal {

    private static final double X = 622 - 28;
    private final AlienEvolutionLayout evolutionLayout;
    private final Button clearButton;

    private Collection<AlienEvolution> alienEvolutions = Collections.emptyList();
    private EvolutionCleanser evolutionCleanser;

    private AlienEvolution selectedEvolution;
    private AbstractButton<?> selectedEvolutionElement;

    @Setter
    private int slotId;

    public ClearEvolutionModal(DonateModal donateModal) {
        this.evolutionLayout = new AlienEvolutionLayout(X) {
            @Override
            protected AbstractButton<?> getEntry(AlienEvolution evolution) {
                AbstractButton<?> button = super.getEntry(evolution);
                button.registerEvent(MouseLeftClickEvent.class, event -> {
                    if (selectedEvolutionElement == button) {
                        button.setActiveInstant(true);
                        selectedEvolutionElement = null;
                        selectedEvolution = null;
                    } else {
                        if (selectedEvolutionElement != null) {
                            selectedEvolutionElement.setActiveInstant(true);
                        }
                        button.setActiveInstant(false);
                        selectedEvolutionElement = button;
                        selectedEvolution = evolution;
                    }

                    updateButtons();
                });
                return button;
            }
        };

        Text descriptionText = new Text(SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_DESCRIPTION))
                .setClientAutoSkip(X / 2);

        this.clearButton = new Button(SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_BUTTON))
                .setButtonColorInstant(ButtonColor.PURPLE)
                .setSize(new V3(X, 38));
        clearButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (selectedEvolution == null) return;

            if (evolutionCleanser == null) {
                donateModal.load("evolution-cleanser");
                donateModal.setOnSuccessPurchase(() -> {
                    MessageService.get().sendJson(AlienChannel.CLEAR_EVOLUTION,
                            new ClearEvolutionPayload(slotId, selectedEvolution.getName()));
                    close();
                });
                donateModal.open();
            } else {
                getMenu().confirm(SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_CONFIRM), confirmed -> {
                    if (confirmed) {
                        MessageService.get().sendJson(AlienChannel.CLEAR_EVOLUTION,
                                new ClearEvolutionPayload(slotId, selectedEvolution.getName()));
                        close();
                    }
                });
            }
        });

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(evolutionLayout);
        VerticalLayout layout2 = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(descriptionText, clearButton);
        root.addChild(layout, layout2);

        setHeader(SimulatorI18n.of(AlienI18n.CLEAR_EVOLUTION_HEADER));
    }

    public void setEvolutions(Collection<AlienEvolution> evolutions) {
        this.alienEvolutions = evolutions == null ? Collections.emptyList() : evolutions;
    }

    private void updateButtons() {
        clearButton.setActiveInstant(selectedEvolution != null)
                .setTooltip(selectedEvolution == null ? SimulatorI18n.of(AlienI18n.NO_SELECTED_EVOLUTION) : null);
    }

    @Override
    public void open() {
        super.open();
        selectedEvolution = null;
        selectedEvolutionElement = null;
        setLoading(true);
        MessageService.get().sendAndAwait(
                AlienInfoPayload.REQUEST,
                new AlienInfoPayload(),
                AlienInfoPayload.RESPONSE,
                AlienInfoPayload.class
        ).thenAccept(response -> {
            setLoading(false);
            this.evolutionCleanser = response.getEvolutionCleanser();
            evolutionLayout.setEvolutions(alienEvolutions);
            updateButtons();
        }).exceptionally(e -> {
            getMenu().raiseError(SimulatorI18n.of(AlienI18n.UNEXPECTED_ERROR));
            LoggerUtils.error("Unexpected error while loading info", e);
            return null;
        });
    }

}
