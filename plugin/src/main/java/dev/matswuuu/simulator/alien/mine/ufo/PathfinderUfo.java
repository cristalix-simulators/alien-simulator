package dev.matswuuu.simulator.alien.mine.ufo;

import net.minecraft.server.v1_12_R1.*;

import javax.annotation.Nullable;

/**
 * Custom 3D pathfinder for the flying UFO.
 * A node is only traversable when the whole block volume matching the UFO size is filled with air.
 */
public class PathfinderUfo extends PathfinderAbstract {

    @Override
    public PathPoint b() {
        AxisAlignedBB boundingBox = this.b.getBoundingBox();
        return this.a(
                MathHelper.floor(this.b.locX),
                MathHelper.floor(boundingBox.b + 0.5D),
                MathHelper.floor(this.b.locZ));
    }

    @Override
    public PathPoint a(double d0, double d1, double d2) {
        return this.a(MathHelper.floor(d0), MathHelper.floor(d1), MathHelper.floor(d2));
    }

    @Override
    public int a(PathPoint[] pathPoints, PathPoint node, PathPoint target, float maxDist) {
        int count = 0;
        int x = node.a;
        int y = node.b;
        int z = node.c;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;

                    PathPoint neighbor = b(x + dx, y + dy, z + dz);
                    if (neighbor != null && !neighbor.i && neighbor.a(target) < maxDist) {
                        pathPoints[count++] = neighbor;
                    }
                }
            }
        }

        return count;
    }

    @Override
    public PathType a(IBlockAccess iblockaccess, int i, int j, int k, EntityInsentient entityinsentient, int l, int i1, int j1, boolean flag, boolean flag1) {
        return c(iblockaccess, i, j, k);
    }

    @Override
    public PathType a(IBlockAccess iblockaccess, int i, int j, int k) {
        return c(iblockaccess, i, j, k);
    }

    @Nullable
    public PathPoint b(int i, int j, int k) {
        return c(this.a, i, j, k) == PathType.OPEN ? this.a(i, j, k) : null;
    }

    private PathType c(IBlockAccess iblockaccess, int i, int j, int k) {
        if (j < 0 || j + this.e > 256) {
            return PathType.BLOCKED;
        }

        BlockPosition.MutableBlockPosition mutable = new BlockPosition.MutableBlockPosition();
        for (int x = i; x < i + this.d; x++) {
            for (int y = j; y < j + this.e; y++) {
                for (int z = k; z < k + this.f; z++) {
                    if (iblockaccess.getType(mutable.c(x, y, z)).getMaterial() != Material.AIR) {
                        return PathType.BLOCKED;
                    }
                }
            }
        }

        return PathType.OPEN;
    }
}
