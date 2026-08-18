package dev.matswuuu.simulator.alien.gun;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.opengl.GL11;

public class LaserBeam extends AbstractElement<LaserBeam> {

    private static final int DEFAULT_LIFETIME_TICKS = 6;

    private final double length;
    private final double dirX;
    private final double dirY;
    private final double dirZ;
    private final Color color;
    private final int lifetimeTicks;

    private int ticksAlive;

    public LaserBeam(double length, double dirX, double dirY, double dirZ) {
        this(length, dirX, dirY, dirZ, DEFAULT_LIFETIME_TICKS);
    }

    public LaserBeam(double length, double dirX, double dirY, double dirZ, int lifetimeTicks) {
        this.length = length;
        this.dirX = dirX;
        this.dirY = dirY;
        this.dirZ = dirZ;
        this.color = new Color(1.0, 0.2, 0.1, 1.0);
        this.lifetimeTicks = Math.max(1, lifetimeTicks);

        registerEvent(PreTickEvent.class, event -> {
            ticksAlive++;
            setAlpha(Math.max(0.0, 1.0 - ticksAlive / (double) lifetimeTicks));
            if (ticksAlive >= lifetimeTicks) {
                WorldContext.remove(this);
            }
        });
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        if (getAlpha() == 0) return;

        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();

        double endX = dirX * length * 16;
        double endY = -dirY * length * 16;
        double endZ = dirZ * length * 16;

        int r = (int) (color.getR() * 255);
        int g = (int) (color.getG() * 255);
        int b = (int) (color.getB() * 255);

        Tessellator tessellator = Enginex.getClientApi().tessellator();
        BufferBuilder builder = tessellator.getBufferBuilder();

        GlStateManager.glLineWidth(14);
        drawLine(builder, tessellator, endX, endY, endZ, r, g, b, 0.2 * getAlpha());

        GlStateManager.glLineWidth(6);
        drawLine(builder, tessellator, endX, endY, endZ, r, g, b, 0.5 * getAlpha());

        GlStateManager.glLineWidth(2);
        drawLine(builder, tessellator, endX, endY, endZ, 255, 255, 255, getAlpha());

        GlStateManager.glLineWidth(1);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
    }

    private void drawLine(BufferBuilder builder, Tessellator tessellator,
                          double endX, double endY, double endZ,
                          int r, int g, int b, double alpha) {
        builder.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        builder.pos(0, 0, 0).color(r, g, b, (int) (alpha * 255)).endVertex();
        builder.pos(endX, endY, endZ).color(r, g, b, (int) (alpha * 255)).endVertex();
        tessellator.draw();
    }

}