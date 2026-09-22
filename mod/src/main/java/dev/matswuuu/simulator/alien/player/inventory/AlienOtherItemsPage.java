package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.OtherItemsPage;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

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
                confirmationElement.setMessage(String.format("Вы уверены, что хотите использовать §a«%s?»§r", gameObject.getDisplayName()));
                confirmationElement.setOnClick(confirmed -> {
                    if (confirmed) {
                        UseItemPayload payload = new UseItemPayload(gameObject.getName(), new BigNumber(1));
                        MessageService.get().sendJson(UseItemPayload.CHANNEL, payload);
                        menu.useItem(
                                gameObject.getName(),
                                new BigNumber(1),
                                confirmationElement::reset,
                                confirmationElement::reset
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
