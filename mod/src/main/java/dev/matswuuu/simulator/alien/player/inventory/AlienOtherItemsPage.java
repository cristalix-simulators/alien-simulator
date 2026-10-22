package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.OtherItemsPage;
import dev.matswuuu.simulator.player.SelectableItemElement;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;

public class AlienOtherItemsPage extends OtherItemsPage {

    public AlienOtherItemsPage(InventoryMenu menu) {
        super(menu);
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject gameObject) {
        SelectableItemElement<GameObject> element = super.createElement(gameObject);
        if (gameObject instanceof MineRefresher) {
            element.registerEvent(ButtonLeftActionEvent.class, event -> {
                ConfirmationElement confirmationElement = confirmationModal.getElement();
                confirmationElement.setMessage(SimulatorI18n.of(AlienI18n.INVENTORY_CONFIRM_USE, gameObject.getDisplayName()));
                confirmationElement.setOnClick(confirmed -> {
                    if (confirmed) {
                        menu.useItem(
                                gameObject.getName(),
                                new BigNumber(1),
                                this::refresh,
                                () -> {}
                        );
                    }
                });
                confirmationElement.reset();
                confirmationModal.open();
            });
        }
        return element;
    }

}
