package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.OtherItemsPage;
import dev.matswuuu.simulator.player.SelectableItemElement;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class AlienOtherItemsPage extends OtherItemsPage {

    public AlienOtherItemsPage(InventoryMenu menu) {
        super(menu);
        setDeletionEnabled(true);
        setDeletableFilter(item -> item instanceof AlienEgg);
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject gameObject) {
        SelectableItemElement<GameObject> element = super.createElement(gameObject);
        if (gameObject instanceof MineRefresher) {
            element.registerEvent(ButtonLeftActionEvent.class, event -> {
                ConfirmationElement confirmationElement = confirmationModal.getElement();
                confirmationElement.setMessage(String.format("Вы уверены, что хотите использовать §a«%s?»§r", gameObject.getDisplayName()));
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

    @Override
    protected List<String> getFooterText() {
        return Collections.singletonList("\uE3FF Удалить");
    }

}
