package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.slot.AlienInfoPayload;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rare.Rarity;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ApplyEvoliteModal extends AbstractModal {

    private static final double X = 622 - 28;
    private final GridLayout evoliteLayout;
    private final AlienEvolutionLayout evolutionLayout;
    private final Button applyButton;
    private final Button applySelectedButton;

    private Map<String, Evolite> playerEvolites;
    private Map<Rarity, Collection<AlienEvolutionDefinition>> evolutions;
    private EvolutionSelector evolutionSelector;

    private Evolite selectedEvolite;
    private AlienEvolutionDefinition selectedEvolution;
    private HasRarityElement selectedEvoliteElement;
    private AbstractButton<?> selectedEvolutionElement;

    @Setter
    private int slotId;

    public ApplyEvoliteModal(DonateModal donateModal) {
        this.evoliteLayout = new GridLayout(LayoutPriority.HORIZONTAL)
                .setColumns(7)
                .setSpacing(8);
        this.evolutionLayout = new AlienEvolutionLayout(X){
            @Override
            protected AbstractButton<?> getEntry(AlienEvolutionDefinition evolution) {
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

        Text descriptionText = new Text(SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_DESCRIPTION))
                .setClientAutoSkip(X / 2);

        V3 buttonSize = new V3((X - 10) / 2, 38);
        this.applyButton = new Button(SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_BUTTON))
                .setButtonColorInstant(ButtonColor.GREEN)
                .setSize(buttonSize);
        applyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (selectedEvolite == null) return;
            getMenu().confirm(SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_CONFIRM,
                    selectedEvolite.getRarity().getTextColor(), selectedEvolite.getDisplayName()), confirmed -> {
                if (confirmed) {
                    MessageService.get().sendJson(AlienChannel.APPLY_EVOLITE,
                            new ApplyEvolitePayload(slotId, selectedEvolite.getName(), null));
                    close();
                }
            });
        });

        this.applySelectedButton = new Button(SimulatorI18n.of(AlienI18n.USE_SELECTOR_BUTTON))
                .setButtonColorInstant(ButtonColor.PURPLE)
                .setSize(buttonSize);
        applySelectedButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (selectedEvolite == null) return;

            if (evolutionSelector == null) {
                donateModal.load("evolution-selector");
                donateModal.setOnSuccessPurchase(() -> {
                    MessageService.get().sendJson(AlienChannel.APPLY_EVOLITE,
                            new ApplyEvolitePayload(slotId, selectedEvolite.getName(), selectedEvolution.getName()));
                    close();
                });
                donateModal.open();
            } else {
                getMenu().confirm(SimulatorI18n.of(AlienI18n.USE_SELECTOR_CONFIRM), confirmed -> {
                    if (confirmed) {
                        MessageService.get().sendJson(AlienChannel.APPLY_EVOLITE,
                                new ApplyEvolitePayload(slotId, selectedEvolite.getName(), selectedEvolution.getName()));
                        close();
                    }
                });
            }
        });

        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(applyButton, applySelectedButton);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        AbstractMenu.getBlock(SimulatorI18n.of(AlienI18n.EVOLITE_BLOCK), X, evoliteLayout),
                        evolutionLayout
                );
        VerticalLayout layout2 = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        descriptionText,
                        buttonLayout
                );
        root.addChild(layout, layout2);

        setHeader(SimulatorI18n.of(AlienI18n.APPLY_EVOLITE_BUTTON));
    }

    private void setSelectedEvolite(Evolite displayEvolite, HasRarityElement element) {
        this.selectedEvolite = displayEvolite;
        this.selectedEvolution = null;
        this.selectedEvolutionElement = null;

        if (selectedEvoliteElement != null) {
            selectedEvoliteElement.setActiveInstant(true);
        }
        element.setActiveInstant(false);
        this.selectedEvoliteElement = element;

        evolutionLayout.setEvolutionDefinitions(evolutions.get(displayEvolite.getRarity()), null);
        updateButtons();
    }

    private void updateButtons() {
        Evolite playerEvolite = playerEvolites.get(selectedEvolite.getName());
        boolean hasEvolite = playerEvolite != null;
        String tooltip = hasEvolite ? null : SimulatorI18n.of(AlienI18n.NO_SELECTED_EVOLITE);

        applyButton.setActiveInstant(hasEvolite)
                .setTooltip(tooltip);
        applySelectedButton.setActiveInstant(hasEvolite && selectedEvolution != null)
                .setTooltip(hasEvolite && selectedEvolution == null ? SimulatorI18n.of(AlienI18n.NO_SELECTED_EVOLUTION) : tooltip);
    }

    @Override
    public void open() {
        super.open();
        setLoading(true);
        MessageService.get().sendAndAwait(
                AlienInfoPayload.REQUEST,
                new AlienInfoPayload(),
                AlienInfoPayload.RESPONSE,
                AlienInfoPayload.class
        ).thenAccept(response -> {
            setLoading(false);

            List<Evolite> displayEvolites = response.getDisplayEvolites().stream()
                    .sorted(HasRarityElement.RARITY_ASC_COMPARATOR)
                    .collect(Collectors.toList());
            this.playerEvolites = response.getPlayerEvolites().stream()
                    .collect(Collectors.toMap(Evolite::getName, Function.identity()));
            this.evolutions = response.getEvolutions();
            this.evolutionSelector = response.getEvolutionSelector();

            evoliteLayout.clearChildren();
            boolean selected = false;
            for (int i = 0; i < displayEvolites.size(); i++) {
                Evolite displayEvolite = displayEvolites.get(i);
                Evolite playerEvolite = playerEvolites.get(displayEvolite.getName());
                boolean owned = playerEvolite != null;

                HasRarityElement element = new HasRarityElement();
                element.setItem(owned ? playerEvolite : displayEvolite)
                        .setButtonColorInstant(owned ? ButtonColor.GRAY_62 : ButtonColor.RED_62)
                        .setSize(new V3(76, 76));
                element.registerEvent(ButtonLeftActionEvent.class, event ->
                        setSelectedEvolite(displayEvolite, element));

                if (!selected && (owned || i == displayEvolites.size() - 1)) {
                    selected = true;
                    setSelectedEvolite(displayEvolite, element);
                }

                evoliteLayout.addChild(element);
            }
        }).exceptionally(e -> {
            getMenu().raiseError(SimulatorI18n.of(AlienI18n.UNEXPECTED_ERROR));
            LoggerUtils.error("Unexpected error while loading info", e);
            return null;
        });
    }

}
