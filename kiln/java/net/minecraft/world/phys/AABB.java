package net.minecraft.world.phys;

import net.minecraft.core.BlockPos;

/** Kiln's stand-in for {@code AABB}: a box between two corners, as vanilla's (D-186: a scanner's outlines). */
public class AABB {
    public final double minX;
    public final double minY;
    public final double minZ;
    public final double maxX;
    public final double maxY;
    public final double maxZ;

    public AABB(double x1, double y1, double z1, double x2, double y2, double z2) {
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxY = Math.max(y1, y2);
        this.maxZ = Math.max(z1, z2);
    }

    public AABB(BlockPos pos) {
        this(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    public AABB(Vec3 from, Vec3 to) {
        this(from.x, from.y, from.z, to.x, to.y, to.z);
    }

    /** Its minimum along {@code axis}. */
    public double min(net.minecraft.core.Direction.Axis axis) {
        return axis == net.minecraft.core.Direction.Axis.X ? minX : axis == net.minecraft.core.Direction.Axis.Y ? minY : minZ;
    }

    /** Its maximum along {@code axis}. */
    public double max(net.minecraft.core.Direction.Axis axis) {
        return axis == net.minecraft.core.Direction.Axis.X ? maxX : axis == net.minecraft.core.Direction.Axis.Y ? maxY : maxZ;
    }

    public AABB move(BlockPos pos) {
        return move(pos.getX(), pos.getY(), pos.getZ());
    }

    public AABB move(double dx, double dy, double dz) {
        return new AABB(minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz);
    }

    public AABB inflate(double x, double y, double z) {
        return new AABB(minX - x, minY - y, minZ - z, maxX + x, maxY + y, maxZ + z);
    }

    public AABB inflate(double amount) {
        return inflate(amount, amount, amount);
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x < maxX && y >= minY && y < maxY && z >= minZ && z < maxZ;
    }

    public boolean intersects(AABB other) {
        return minX < other.maxX && maxX > other.minX && minY < other.maxY && maxY > other.minY && minZ < other.maxZ
                && maxZ > other.minZ;
    }

    public Vec3 getCenter() {
        return new Vec3((minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2);
    }

    public boolean intersects(double x1, double y1, double z1, double x2, double y2, double z2) {
        return minX < x2 && maxX > x1 && minY < y2 && maxY > y1 && minZ < z2 && maxZ > z1;
    }

    public boolean contains(Vec3 at) {
        return contains(at.x, at.y, at.z);
    }

    public double getXsize() {
        return maxX - minX;
    }

    public double getYsize() {
        return maxY - minY;
    }

    public double getZsize() {
        return maxZ - minZ;
    }

    public double getSize() {
        return (getXsize() + getYsize() + getZsize()) / 3.0;
    }

    public AABB deflate(double x, double y, double z) {
        return inflate(-x, -y, -z);
    }

    public AABB deflate(double amount) {
        return inflate(-amount);
    }

    public AABB move(Vec3 by) {
        return move(by.x, by.y, by.z);
    }

    /** The box grown towards {@code (x, y, z)}: on each axis the side the vector points to moves by it. */
    public AABB expandTowards(double x, double y, double z) {
        return new AABB(x < 0 ? minX + x : minX, y < 0 ? minY + y : minY, z < 0 ? minZ + z : minZ,
                x > 0 ? maxX + x : maxX, y > 0 ? maxY + y : maxY, z > 0 ? maxZ + z : maxZ);
    }

    public AABB expandTowards(Vec3 by) {
        return expandTowards(by.x, by.y, by.z);
    }

    public static AABB ofSize(Vec3 center, double x, double y, double z) {
        return new AABB(center.x - x / 2, center.y - y / 2, center.z - z / 2, center.x + x / 2, center.y + y / 2,
                center.z + z / 2);
    }

    public Vec3 getMinPosition() {
        return new Vec3(minX, minY, minZ);
    }

    public Vec3 getMaxPosition() {
        return new Vec3(maxX, maxY, maxZ);
    }

    public Vec3 getBottomCenter() {
        return new Vec3((minX + maxX) / 2, minY, (minZ + maxZ) / 2);
    }

    public boolean hasNaN() {
        return Double.isNaN(minX) || Double.isNaN(minY) || Double.isNaN(minZ) || Double.isNaN(maxX)
                || Double.isNaN(maxY) || Double.isNaN(maxZ);
    }

    /** The squared distance from {@code at} to the box (0 inside), as vanilla's. */
    public double distanceToSqr(Vec3 at) {
        double dx = Math.max(Math.max(minX - at.x, at.x - maxX), 0.0);
        double dy = Math.max(Math.max(minY - at.y, at.y - maxY), 0.0);
        double dz = Math.max(Math.max(minZ - at.z, at.z - maxZ), 0.0);
        return dx * dx + dy * dy + dz * dz;
    }

    /** Where the segment {@code from}-{@code to} first enters the box (empty when it misses or starts inside), as vanilla's. */
    public java.util.Optional<Vec3> clip(Vec3 from, Vec3 to) {
        double[] t = {1.0};
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        boolean hit = clipFace(t, dx, dy, dz, minX, minY, maxY, minZ, maxZ, from.x, from.y, from.z, -1)
                | clipFace(t, dx, dy, dz, maxX, minY, maxY, minZ, maxZ, from.x, from.y, from.z, 1)
                | clipFace(t, dy, dz, dx, minY, minZ, maxZ, minX, maxX, from.y, from.z, from.x, -1)
                | clipFace(t, dy, dz, dx, maxY, minZ, maxZ, minX, maxX, from.y, from.z, from.x, 1)
                | clipFace(t, dz, dx, dy, minZ, minX, maxX, minY, maxY, from.z, from.x, from.y, -1)
                | clipFace(t, dz, dx, dy, maxZ, minX, maxX, minY, maxY, from.z, from.x, from.y, 1);
        return hit ? java.util.Optional.of(from.add(dx * t[0], dy * t[0], dz * t[0])) : java.util.Optional.empty();
    }

    /** One face at {@code plane} on the first axis: the segment's crossing, if earlier than {@code t[0]} and inside the face. */
    private static boolean clipFace(double[] t, double d, double d2, double d3, double plane, double min2, double max2,
            double min3, double max3, double o, double o2, double o3, int side) {
        if (d * side >= -1.0E-7) {
            return false;
        }
        double at = (plane - o) / d;
        if (at <= 0.0 || at >= t[0]) {
            return false;
        }
        double c2 = o2 + at * d2, c3 = o3 + at * d3;
        if (c2 > min2 - 1.0E-7 && c2 < max2 + 1.0E-7 && c3 > min3 - 1.0E-7 && c3 < max3 + 1.0E-7) {
            t[0] = at;
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return "AABB[" + minX + ", " + minY + ", " + minZ + "] -> [" + maxX + ", " + maxY + ", " + maxZ + "]";
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static net.minecraft.world.phys.AABB of(net.minecraft.world.level.levelgen.structure.BoundingBox p0) { kiln.Missing.called("net.minecraft.world.phys.AABB.of"); return null; }
    public static net.minecraft.world.phys.AABB unitCubeFromLowerCorner(net.minecraft.world.phys.Vec3 p0) { kiln.Missing.called("net.minecraft.world.phys.AABB.unitCubeFromLowerCorner"); return null; }
    public static net.minecraft.world.phys.AABB encapsulatingFullBlocks(net.minecraft.core.BlockPos p0, net.minecraft.core.BlockPos p1) { kiln.Missing.called("net.minecraft.world.phys.AABB.encapsulatingFullBlocks"); return null; }
    public AABB setMinX(double v) { return new AABB(v, minY, minZ, maxX, maxY, maxZ); }
    public AABB setMinY(double v) { return new AABB(minX, v, minZ, maxX, maxY, maxZ); }
    public AABB setMinZ(double v) { return new AABB(minX, minY, v, maxX, maxY, maxZ); }
    public AABB setMaxX(double v) { return new AABB(minX, minY, minZ, v, maxY, maxZ); }
    public AABB setMaxY(double v) { return new AABB(minX, minY, minZ, maxX, v, maxZ); }
    public AABB setMaxZ(double v) { return new AABB(minX, minY, minZ, maxX, maxY, v); }
    /** The part both boxes hold. */
    public AABB intersect(AABB other) {
        return new AABB(Math.max(minX, other.minX), Math.max(minY, other.minY), Math.max(minZ, other.minZ),
                Math.min(maxX, other.maxX), Math.min(maxY, other.maxY), Math.min(maxZ, other.maxZ));
    }
    /** The least box holding both. */
    public AABB minmax(AABB other) {
        return new AABB(Math.min(minX, other.minX), Math.min(minY, other.minY), Math.min(minZ, other.minZ),
                Math.max(maxX, other.maxX), Math.max(maxY, other.maxY), Math.max(maxZ, other.maxZ));
    }
    public static net.minecraft.world.phys.BlockHitResult clip(java.lang.Iterable<net.minecraft.world.phys.AABB> p0, net.minecraft.world.phys.Vec3 p1, net.minecraft.world.phys.Vec3 p2, net.minecraft.core.BlockPos p3) { kiln.Missing.called("net.minecraft.world.phys.AABB.clip"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static class Builder {
        public Builder() {  }
        public void include(org.joml.Vector3fc p0) { kiln.Missing.called("net.minecraft.world.phys.AABB.Builder.include"); }
        public net.minecraft.world.phys.AABB build() { kiln.Missing.called("net.minecraft.world.phys.AABB.Builder.build"); return null; }
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
