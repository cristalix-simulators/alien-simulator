package dev.matswuuu.simulator.alien.gun;

import dev.xdark.clientapi.math.RayTraceResult;
import dev.xdark.clientapi.math.Vec3d;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * Star Wars style blaster bolt: a fast glowing energy packet that travels from
 * the muzzle to the server-reported hit point (or max range), rendered with an
 * additive blended core, a fading motion trail, a muzzle flash and an impact burst.
 */
public class BlasterBolt extends AbstractElement<BlasterBolt> {

    private static final double UNITS_PER_BLOCK = 16.0;
    private static final int TRAIL_POINTS = 8;
    private static final double BOLT_LENGTH_UNITS = 12.0;
    private static final int MUZZLE_FLASH_TICKS = 2;
    private static final int IMPACT_TICKS = 4;
    private static final double DEFAULT_SPEED_PER_SEC = 60.0;
    private static final int SPARK_COUNT = 10;
    private static final double SPARK_MAX_DISTANCE_BLOCKS = 0.7;

    private static final int GLOW_R = 255, GLOW_G = 40, GLOW_B = 30;
    private static final int MID_R = 255, MID_G = 100, MID_B = 45;

    private final V3 origin;
    private final double dirX;
    private final double dirY;
    private final double dirZ;
    private final double speedPerTick;
    private final double stopDistance;
    private final Deque<V3> trail = new ArrayDeque<>();
    private final double[] sparkX = new double[SPARK_COUNT];
    private final double[] sparkY = new double[SPARK_COUNT];
    private final double[] sparkZ = new double[SPARK_COUNT];

    private V3 prevPos;
    private V3 curPos;
    private double traveled;
    private int ticksAlive;
    private int impactTicks;
    private boolean reachedEnd;

    public BlasterBolt(V3 origin, V3 direction, double range, double projectileSpeed, double hitDistance) {
        this.origin = new V3(origin.getX(), origin.getY(), origin.getZ());

        double rawLength = Math.sqrt(
                direction.getX() * direction.getX()
                        + direction.getY() * direction.getY()
                        + direction.getZ() * direction.getZ());
        V3 normalized = rawLength < 1.0E-4
                ? new V3(1, 0, 0)
                : new V3(
                direction.getX() / rawLength,
                direction.getY() / rawLength,
                direction.getZ() / rawLength);
        this.dirX = normalized.getX();
        this.dirY = normalized.getY();
        this.dirZ = normalized.getZ();

        double speed = projectileSpeed > 0 ? projectileSpeed : DEFAULT_SPEED_PER_SEC;
        this.speedPerTick = speed / 20.0;
        this.stopDistance = resolveBlockStop(hitDistance >= 0 ? Math.min(hitDistance, range) : range);

        this.prevPos = new V3(origin);
        this.curPos = new V3(origin);

        Random random = new Random(Double.doubleToLongBits(
                origin.getX() * 31.37 + origin.getY() * 17.91 + origin.getZ() * 7.77));
        for (int i = 0; i < SPARK_COUNT; i++) {
            double sx = random.nextDouble() * 2 - 1;
            double sy = random.nextDouble() * 2 - 1;
            double sz = random.nextDouble() * 2 - 1;
            double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (length < 1.0E-4) {
                sx = 1;
                sy = sz = 0;
                length = 1;
            }
            sparkX[i] = sx / length;
            sparkY[i] = sy / length;
            sparkZ[i] = sz / length;
        }

        setFrustumCulling(false);
        setPos(this.origin);
        registerEvent(PreTickEvent.class, event -> tick());
    }

    /**
     * Clamps the flight distance at the first collidable block between the muzzle
     * and the requested stop point, so the bolt is absorbed by walls instead of
     * passing through them. Water and non-collidable plants are ignored.
     */
    private double resolveBlockStop(double maxStop) {
        Vec3d start = Vec3d.of(origin.getX(), origin.getY(), origin.getZ());
        Vec3d end = Vec3d.of(
                origin.getX() + dirX * maxStop,
                origin.getY() + dirY * maxStop,
                origin.getZ() + dirZ * maxStop);
        RayTraceResult hit = Enginex.getWorld().rayTraceBlocks(start, end, false, true, false);
        if (hit == null || hit.getType() != RayTraceResult.Type.BLOCK || hit.getHitVec() == null) {
            return maxStop;
        }
        Vec3d hitVec = hit.getHitVec();
        double dist = (hitVec.getX() - origin.getX()) * dirX
                + (hitVec.getY() - origin.getY()) * dirY
                + (hitVec.getZ() - origin.getZ()) * dirZ;
        if (dist <= 0) {
            return 0;
        }
        return Math.min(dist, maxStop);
    }

    private void tick() {
        ticksAlive++;
        if (!reachedEnd) {
            prevPos = curPos;
            double step = Math.min(speedPerTick, stopDistance - traveled);
            curPos = curPos.add(dirX * step, dirY * step, dirZ * step);
            traveled += step;
            trail.addLast(new V3(curPos));
            while (trail.size() > TRAIL_POINTS) {
                trail.removeFirst();
            }
            if (traveled >= stopDistance) {
                reachedEnd = true;
            }
        } else {
            impactTicks++;
            if (impactTicks >= IMPACT_TICKS) {
                WorldContext.remove(this);
            }
        }
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE,
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        Tessellator tessellator = Enginex.getClientApi().tessellator();
        BufferBuilder builder = tessellator.getBufferBuilder();

        V3 head = prevPos.interpolate(curPos, partialTicks);

        if (!reachedEnd) {
            drawTrail(builder, tessellator, head, 1.0f);
            drawBolt(builder, tessellator, head);
            if (ticksAlive < MUZZLE_FLASH_TICKS) {
                drawMuzzleFlash(builder, tessellator, partialTicks);
            }
        } else {
            float progress = Math.min(1.0f, (impactTicks + (float) partialTicks) / IMPACT_TICKS);
            drawTrail(builder, tessellator, head, 1.0f - progress);
            drawImpact(builder, tessellator, progress);
        }

        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.glLineWidth(1);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
    }

    private void drawTrail(BufferBuilder builder, Tessellator tessellator, V3 head, float fade) {
        if (trail.isEmpty()) return;

        drawTrailPass(builder, tessellator, head, 9, GLOW_R, GLOW_G, GLOW_B, 0.20 * fade);
        drawTrailPass(builder, tessellator, head, 3, MID_R, MID_G, MID_B, 0.55 * fade);
    }

    private void drawTrailPass(BufferBuilder builder, Tessellator tessellator, V3 head,
                               float width, int r, int g, int b, double alphaScale) {
        if (alphaScale <= 0) return;

        int points = trail.size();
        GlStateManager.glLineWidth(width);
        builder.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        int i = 0;
        for (V3 point : trail) {
            double t = points <= 1 ? 1.0 : i / (double) (points - 1);
            int alpha = alphaByte((0.08 + 0.92 * t * t) * alphaScale);
            builder.pos(localX(point), localY(point), localZ(point))
                    .color(r, g, b, alpha)
                    .endVertex();
            i++;
        }
        builder.pos(localX(head), localY(head), localZ(head))
                .color(r, g, b, alphaByte(alphaScale))
                .endVertex();
        tessellator.draw();
    }

    private void drawBolt(BufferBuilder builder, Tessellator tessellator, V3 head) {
        float hx = localX(head);
        float hy = localY(head);
        float hz = localZ(head);

        double length = Math.min(BOLT_LENGTH_UNITS, traveled * UNITS_PER_BLOCK);
        float tx = hx - (float) (-dirX * length);
        float ty = hy - (float) (-dirY * length);
        float tz = hz - (float) (dirZ * length);

        drawSegment(builder, tessellator, hx, hy, hz, tx, ty, tz,
                13, GLOW_R, GLOW_G, GLOW_B, alphaByte(0.16));
        drawSegment(builder, tessellator, hx, hy, hz, tx, ty, tz,
                6, MID_R, MID_G, MID_B, alphaByte(0.45));
        drawSegment(builder, tessellator, hx, hy, hz, tx, ty, tz,
                2, 255, 255, 255, alphaByte(1.0));
    }

    private void drawMuzzleFlash(BufferBuilder builder, Tessellator tessellator, double partialTicks) {
        float k = 1.0f - (ticksAlive + (float) partialTicks) / MUZZLE_FLASH_TICKS;
        if (k <= 0) return;

        double ux;
        double uy;
        double uz;
        if (Math.abs(dirY) < 0.99) {
            ux = dirZ;
            uy = 0;
            uz = -dirX;
        } else {
            ux = -dirZ;
            uy = dirX;
            uz = 0;
        }
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul;
        uy /= ul;
        uz /= ul;
        double vx = dirY * uz - dirZ * uy;
        double vy = dirZ * ux - dirX * uz;
        double vz = dirX * uy - dirY * ux;

        double radius = 4.0 + 8.0 * (1.0 - k);
        float ox = localX(origin);
        float oy = localY(origin);
        float oz = localZ(origin);

        drawSpike(builder, tessellator, ox, oy, oz, ux, uy, uz, radius, k);
        drawSpike(builder, tessellator, ox, oy, oz, -ux, -uy, -uz, radius, k);
        drawSpike(builder, tessellator, ox, oy, oz, vx, vy, vz, radius, k);
        drawSpike(builder, tessellator, ox, oy, oz, -vx, -vy, -vz, radius, k);
        drawSpike(builder, tessellator, ox, oy, oz, -dirX, -dirY, dirZ, radius * 1.4, k);

        float cx = ox + (float) (-dirX * 2);
        float cy = oy + (float) (-dirY * 2);
        float cz = oz + (float) (dirZ * 2);
        drawSegment(builder, tessellator, ox, oy, oz, cx, cy, cz,
                3, 255, 240, 200, alphaByte(k));
    }

    private void drawSpike(BufferBuilder builder, Tessellator tessellator,
                           float ox, float oy, float oz,
                           double dx, double dy, double dz, double length, float alpha) {
        float ex = ox + (float) (-dx * length);
        float ey = oy + (float) (-dy * length);
        float ez = oz + (float) (dz * length);
        drawSegment(builder, tessellator, ox, oy, oz, ex, ey, ez,
                3, MID_R, MID_G, MID_B, alphaByte(alpha * 0.8));
    }

    private void drawImpact(BufferBuilder builder, Tessellator tessellator, float progress) {
        float fade = 1.0f - progress;
        if (fade <= 0) return;

        float ix = localX(curPos);
        float iy = localY(curPos);
        float iz = localZ(curPos);

        double radius = SPARK_MAX_DISTANCE_BLOCKS * UNITS_PER_BLOCK
                * (0.25 + 0.75 * progress);

        for (int i = 0; i < SPARK_COUNT; i++) {
            double inner = radius * 0.3;
            float sx = ix + (float) (-sparkX[i] * inner);
            float sy = iy + (float) (-sparkY[i] * inner);
            float sz = iz + (float) (sparkZ[i] * inner);
            float ex = ix + (float) (-sparkX[i] * radius);
            float ey = iy + (float) (-sparkY[i] * radius);
            float ez = iz + (float) (sparkZ[i] * radius);
            boolean hot = i % 3 == 0;
            drawSegment(builder, tessellator, sx, sy, sz, ex, ey, ez,
                    2,
                    hot ? 255 : MID_R,
                    hot ? 220 : MID_G,
                    hot ? 160 : MID_B,
                    alphaByte(fade * 0.85));
        }

        drawSegment(builder, tessellator,
                (float) (ix + radius * 0.5), iy, iz,
                (float) (ix - radius * 0.5), iy, iz,
                3, MID_R, MID_G, MID_B, alphaByte(fade * 0.6));
        drawSegment(builder, tessellator,
                ix, iy, (float) (iz + radius * 0.5),
                ix, iy, (float) (iz - radius * 0.5),
                3, MID_R, MID_G, MID_B, alphaByte(fade * 0.6));
        drawSegment(builder, tessellator,
                (float) (ix - dirX * 2), (float) (iy - dirY * 2), (float) (iz + dirZ * 2),
                (float) (ix + dirX * 2), (float) (iy + dirY * 2), (float) (iz - dirZ * 2),
                2, 255, 220, 160, alphaByte(fade));
    }

    private void drawSegment(BufferBuilder builder, Tessellator tessellator,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float width, int r, int g, int b, int alpha) {
        if (alpha <= 0) return;

        GlStateManager.glLineWidth(width * 4);
        builder.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        builder.pos(x1, y1, z1).color(r, g, b, alpha).endVertex();
        builder.pos(x2, y2, z2).color(r, g, b, alpha).endVertex();
        tessellator.draw();
    }

    /**
     * Converts a world-space X coordinate to element-local render units.
     * The world context flips X/Y axes and scales everything by 16.
     */
    private float localX(V3 world) {
        return (float) (-(world.getX() - origin.getX()) * UNITS_PER_BLOCK);
    }

    private float localY(V3 world) {
        return (float) (-(world.getY() - origin.getY()) * UNITS_PER_BLOCK);
    }

    private float localZ(V3 world) {
        return (float) ((world.getZ() - origin.getZ()) * UNITS_PER_BLOCK);
    }

    private static int alphaByte(double alpha) {
        return (int) (Math.max(0.0, Math.min(1.0, alpha)) * 255);
    }

}
