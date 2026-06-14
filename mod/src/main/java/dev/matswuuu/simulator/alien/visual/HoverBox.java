package dev.matswuuu.simulator.alien.visual;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.util.EnumFacing;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.lwjgl.opengl.GL11;

@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class HoverBox extends AbstractElement<HoverBox> {

    public static final int[] BOX_DATA = {
            0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1,
            0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0,
            0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0,
            1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1,
            1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1,
            0, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0
    };
    public static final int[] BOX_OUTLINE_PART_1 = {
            0, 0, 0,
            1, 0, 0,
            1, 0, 1,
            0, 0, 1,
            0, 0, 0
    };
    public static final int[] BOX_OUTLINE_PART_2 = {
            0, 1, 0,
            1, 1, 0,
            1, 1, 1,
            0, 1, 1,
            0, 1, 0
    };
    public static final int[] BOX_OUTLINE_PART_3 = {
            0, 0, 0, 0, 1, 0,
            1, 0, 0, 1, 1, 0,
            1, 0, 1, 1, 1, 1,
            0, 0, 1, 0, 1, 1
    };


    private final HorizontalLayout textHolder;
    private final Text text;

    private String label = "";
    private V3 labelOffset = new V3();
    private double yaw;
    private Color fillColor;
    private Color outlineColor;
    private boolean alignYawToPlayer;
    private boolean centerLabelText;
    private boolean hoverEnabled;

    private boolean playerHover;

    public HoverBox() {
        setOrigin(new V3(0.5, 0.5, 0.5));
        setColor(fillColor);
        setAlpha(0);

        setFillColor(Palette.WHITE);
        setOutlineColor(Palette.WHITE);
        setAlignYawToPlayer(true);
        setHoverEnabled(true);

        textHolder = new HorizontalLayout()
                .setCarveSize(2.5)
                .setOutline(16.65)
                .setColor(Palette.WORLD_GREY)
                .setOrigin(Relative.CENTER)
                .setAlign(0.5, 0.5, 0)
                .setScale(new V3(0.15, 0.15, 0.15))
                .setInset(10)
                .setOffset(new V3(0, 0, -0.02));
        addChild(textHolder);

        text = new Text()
                .setPos(new V3(0, 0, -0.02));

        textHolder.addChild(text);

        registerEvent(PostRenderEvent.class, event -> {
            if (!alignYawToPlayer) return;
            if (!playerHover || this.getColor().getAlpha() == 0.0) return;
            EnumFacing face = BoundingBoxUtil.getHitSideOfBox(boundingBox, 4.5);

            if (face != null && face.getAxis().isHorizontal()) {
                int yaw = 0;
                if (face == EnumFacing.NORTH) yaw = 180;
                else if (face == EnumFacing.WEST) yaw = 90;
                else if (face == EnumFacing.EAST) yaw = -90;
                setYaw(yaw + 180);
            }
        });
    }

    public HoverBox setLabel(String label) {
        this.label = label;
        text.setValue(label);
        textHolder.setEnabled(!label.isEmpty());
        return this;
    }

    public HoverBox setSizeRender(V3 size) {
        V3 sizeFinal = size.multiply(1);
        setSize(sizeFinal);
        setRenderSize(sizeFinal);
        setYaw(yaw);
        return this;
    }

    public HoverBox setYaw(double yaw) {
        this.yaw = yaw;

        V3 originalSize = getSize();
        if (yaw == 90 || yaw == 270) {
            V3 swapped = new V3(originalSize.getZ(), originalSize.getY(), originalSize.getX());
            this.setSize(swapped.multiply(16));
        } else {
            V3 scaled = originalSize.multiply(16);
            this.setSize(scaled);
        }

        this.setRenderSize(originalSize.multiply(16));
        this.setRotationY(yaw);
        return this;
    }

    public HoverBox setLabelOffset(V3 labelOffset) {
        this.labelOffset = labelOffset;
        textHolder.setPos(labelOffset);
        return this;
    }

    public HoverBox setHoverEnabled(boolean hoverEnabled) {
        this.hoverEnabled = hoverEnabled;
        setAlpha(hoverEnabled ? 1 : 0);
        return this;
    }

    public HoverBox setCenterLabelText(boolean centerLabelText) {
        this.centerLabelText = centerLabelText;

        if (centerLabelText) {
            this.text.setOriginAndAlign(Relative.CENTER);
        } else {
            this.text.setOriginAndAlign(Relative.TOP_LEFT);
        }

        return this;
    }

    public HoverBox setPlayerHover(boolean playerHover) {
        if (this.playerHover == playerHover || hoverEnabled) return this;
        this.playerHover = playerHover;

        Animation.play(this, "play", 0.2, (element, progress) -> {
            setAlpha(playerHover ? progress : 1 - progress);
        });
        return this;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        if (getAlpha() == 0) return;

        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.glLineWidth(6);
        GlStateManager.doPolygonOffset(-3.0F, -3.0F);
        GlStateManager.enablePolygonOffset();

        Tessellator tessellator = Enginex.getClientApi().tessellator();
        BufferBuilder builder = tessellator.getBufferBuilder();

        drawBox(tessellator, builder);
        drawBoxOutline(tessellator, builder);

        GlStateManager.doPolygonOffset(0, 0);
        GlStateManager.disablePolygonOffset();
        GlStateManager.glLineWidth(1);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
    }

    private void drawBox(Tessellator tessellator, BufferBuilder builder) {
        applyColor();

        builder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        int[] vertexData = BOX_DATA;
        for (int i = 0; i < vertexData.length; i += 3) {
            builder.pos(
                    vertexData[i] * size.getX(),
                    vertexData[i + 1] * size.getY(),
                    vertexData[i + 2] * size.getZ()
            ).endVertex();
        }

        tessellator.draw();
    }

    private void drawBoxOutline(Tessellator tessellator, BufferBuilder builder) {
        getOutlineColor().apply(getAlpha());

        drawOutlinePart(tessellator, builder, BOX_OUTLINE_PART_1, GL11.GL_LINE_STRIP);
        drawOutlinePart(tessellator, builder, BOX_OUTLINE_PART_2, GL11.GL_LINE_STRIP);
        drawOutlinePart(tessellator, builder, BOX_OUTLINE_PART_3, GL11.GL_LINES);
    }

    private void drawOutlinePart(Tessellator tessellator, BufferBuilder builder, int[] vertexData, int mode) {
        builder.begin(mode, DefaultVertexFormats.POSITION);
        for (int i = 0; i < vertexData.length; i += 3) {
            builder.pos(
                    vertexData[i] * size.getX(),
                    vertexData[i + 1] * size.getY(),
                    vertexData[i + 2] * size.getZ()
            ).endVertex();
        }
        tessellator.draw();
    }
}
