package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.stat.Stat;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class IncubatorAlienInfoMenu extends AbstractMenu {

    private static final double X = 500;

    private CompoundDisplay display;
    private Text nameText;
    private Text descriptionText;
    private CarvedRectangle descriptionCarved;
    private Text statsTitleText;
    private VerticalLayout statsLayout;

    private int slotId;

    public IncubatorAlienInfoMenu() {
        HorizontalLayout topLayout = topLayout();
        CarvedRectangle descriptionBlock = descriptionBlock(X);
        VerticalLayout statsBlock = statsBlock(X);
        HorizontalLayout buttonsBlock = buttonsBlock(X);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, descriptionBlock, statsBlock, buttonsBlock);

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

    private VerticalLayout statsBlock(double x) {
        this.statsLayout = new VerticalLayout();
        Mask statsMask = new Mask()
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(statsLayout);
        statsLayout.registerEvent(LayoutRescaleEvent.class, event -> statsMask.setSize(statsLayout.getSize()));
        VerticalLayout statsBlock = block(x, "", statsMask);
        this.statsTitleText = statsBlock.getElementById("title_text", Text.class);
        return statsBlock;
    }

    private HorizontalLayout buttonsBlock(double x) {
        V3 buttonSize = new V3(x, 38);

        ConfirmationElement removeElement = new ConfirmationElement()
                .setMessage("§cВы уверены, что хотите забрать инопланетянина?");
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

        return new HorizontalLayout()
                .addChild(removeButton);
    }

    public void setAlien(String slotDisplayName, int slotId, Alien alien) {
        this.slotId = slotId;

        display.apply(alien);
        nameText.setValue(alien.getDisplayName());
        descriptionText.setValue(alien.getDescription());
        descriptionCarved.setSizeY(14 + (16 + 8) * descriptionText.getLines().length + 14);

        statsTitleText.setValue("Статы");
        int i = 0;
        statsLayout.clearChildren();
        for (Stat stat : alien.getStats()) {
            Text keyText = new Text(stat.getDisplayName())
                    .setPos(new V3(8, 0))
                    .setOriginAndAlign(Relative.LEFT);
            Text valueText = new Text(stat.getDisplayValue())
                    .setPos(new V3(-8, 0))
                    .setOriginAndAlign(Relative.RIGHT);
            Rectangle container = new Rectangle()
                    .setSize(new V3(X, 32))
                    .setColor(i++ % 2 == 0 ? Palette.GRAY_DARK_62 : Palette.GRAY_62)
                    .addChild(keyText, valueText);
            statsLayout.addChild(container);
        }

        setHeader(slotDisplayName);
    }

}
