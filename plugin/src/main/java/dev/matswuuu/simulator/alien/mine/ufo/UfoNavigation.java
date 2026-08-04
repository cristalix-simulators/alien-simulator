package dev.matswuuu.simulator.alien.mine.ufo;

import net.minecraft.server.v1_12_R1.*;

/**
 * Flying navigation for the UFO.
 * Uses {@link PathfinderUfo} for path computation and performs a real 3D block trace for
 * line-of-sight checks, so the UFO follows the computed path around obstacles instead of
 * flying straight through them (which the vanilla {@link NavigationFlying} does).
 */
public class UfoNavigation extends NavigationFlying {

    public UfoNavigation(EntityInsentient entity, World world) {
        super(entity, world);
    }

    @Override
    public Pathfinder a() {
        this.h = new PathfinderUfo();
        this.h.a(true);
        return new Pathfinder(this.h);
    }

    @Override
    public boolean a(Vec3D from, Vec3D to, int sizeX, int sizeY, int sizeZ) {
        int x = MathHelper.floor(from.x);
        int y = MathHelper.floor(from.y);
        int z = MathHelper.floor(from.z);
        int endX = MathHelper.floor(to.x);
        int endY = MathHelper.floor(to.y);
        int endZ = MathHelper.floor(to.z);

        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 1.0E-8) {
            return false;
        }

        double invDist = 1.0 / Math.sqrt(distSq);
        dx *= invDist;
        dy *= invDist;
        dz *= invDist;

        double stepX = 1.0 / Math.abs(dx);
        double stepY = 1.0 / Math.abs(dy);
        double stepZ = 1.0 / Math.abs(dz);

        double tMaxX = dx >= 0.0 ? (x + 1 - from.x) * stepX : (from.x - x) * stepX;
        double tMaxY = dy >= 0.0 ? (y + 1 - from.y) * stepY : (from.y - y) * stepY;
        double tMaxZ = dz >= 0.0 ? (z + 1 - from.z) * stepZ : (from.z - z) * stepZ;

        int stepDirX = dx > 0.0 ? 1 : -1;
        int stepDirY = dy > 0.0 ? 1 : -1;
        int stepDirZ = dz > 0.0 ? 1 : -1;

        for (int guard = 0; guard < 200; guard++) {
            if (!isClear(x, y, z, sizeX, sizeY, sizeZ)) {
                return false;
            }

            if (x == endX && y == endY && z == endZ) {
                return true;
            }

            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepDirX;
                tMaxX += stepX;
            } else if (tMaxY < tMaxZ) {
                y += stepDirY;
                tMaxY += stepY;
            } else {
                z += stepDirZ;
                tMaxZ += stepZ;
            }
        }

        return true;
    }

    private boolean isClear(int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
        if (y < 0 || y + sizeY + 1 > 256) {
            return false;
        }

        for (int ix = x; ix <= x + sizeX; ix++) {
            for (int iy = y; iy <= y + sizeY; iy++) {
                for (int iz = z; iz <= z + sizeZ; iz++) {
                    if (this.b.getType(new BlockPosition(ix, iy, iz)).getMaterial() != Material.AIR) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}
