package dev.matswuuu.simulator.alien.visual.recycler;

import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.world.OreRecyclerBarData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ProgressBarUpdateEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class OreRecyclerBar extends VerticalLayout implements VisualObject {

    private final OreRecyclerBarData data;
    private final Text text;
    private final ProgressBar progressBar;

    public OreRecyclerBar(OreRecyclerBarData data) {
        this.data = data;

        this.text = new Text()
                .setScale(0.48);
        Image inputImage = new Image()
                .setSize(new V3(16, 16));
        Image outputImage = new Image(AlienTexture.EVOLITE)
                .setSize(new V3(16, 16));
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(2)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(inputImage, text, outputImage);

        this.progressBar = new ProgressBar()
                .setAutoTextOnTimer(true)
                .setCarveSize(1)
                .setOutline(4);
        progressBar.getBar()
                .setCarveSize(1)
                .setOutline(4)
                .setPosZ(-0.02);
        progressBar.getTextElement()
                .setScale(0.32)
                .setPosZ(-0.04);

        setSpacing(4);
        setOrigin(new V3(0.5, 0.5, 0.5));
        addChild(layout, progressBar);
        progressBar.registerEvent(ProgressBarUpdateEvent.class, event -> {
            boolean working = event.getProgress() > 0;
            if (!working) {
                text.setValue("Не в работе");
            }
            inputImage.setEnabled(working);
            outputImage.setEnabled(working);
            progressBar.setEnabled(working);
        });
    }

    @Override
    public UUID getObjectId() {
        return data.getId();
    }

    @Override
    public OreRecyclerBar setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getX()));
        return (OreRecyclerBar) super.setSize(size);
    }

    public void applyData(OreRecyclerBarData visualData) {
        progressBar.setSize(MessageUtils.from(visualData.getSize()).multiply(16));
        setPos(MessageUtils.from(visualData.getPos()));
        setRotation(MessageUtils.from(visualData.getRotation()));
        text.setValue(String.format("%s \uE430 %s",
                visualData.getInputCount().getFormatted(), visualData.getOutputCount().getFormatted()));
        progressBar.setTimer(visualData.getTotalProcessDuration().toMillis());
    }

}
