package net.minecraft.core;

import net.minecraft.util.StringRepresentable;

/** Kiln's stand-in for {@code Direction}, in vanilla's order. */
public enum Direction implements StringRepresentable {
    DOWN(0, -1, 0, "down"),
    UP(0, 1, 0, "up"),
    NORTH(0, 0, -1, "north"),
    SOUTH(0, 0, 1, "south"),
    WEST(-1, 0, 0, "west"),
    EAST(1, 0, 0, "east");

    private final int x;
    private final int y;
    private final int z;
    private final String name;

    Direction(int x, int y, int z, String name) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.name = name;
    }

    public int getStepX() {
        return x;
    }

    public int getStepY() {
        return y;
    }

    public int getStepZ() {
        return z;
    }

    public String getName() {
        return name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** One of the six, at random. */
    public static Direction getRandom(net.minecraft.util.RandomSource random) {
        return values()[random.nextInt(6)];
    }

    /** The direction nearest to the vector ({@code x}, {@code y}, {@code z}); north for none. */
    public static Direction getNearest(double x, double y, double z) {
        Direction best = NORTH;
        double most = Double.NEGATIVE_INFINITY;
        for (Direction d : values()) {
            double dot = x * d.getStepX() + y * d.getStepY() + z * d.getStepZ();
            if (dot > most) {
                most = dot;
                best = d;
            }
        }
        return best;
    }

    public static Direction getNearest(int x, int y, int z, Direction fallback) {
        for (Direction d : values()) {
            if (d.getStepX() == x && d.getStepY() == y && d.getStepZ() == z) {
                return d;
            }
        }
        return fallback;
    }

    public static Direction getApproximateNearest(double x, double y, double z) {
        return getApproximateNearest(new net.minecraft.world.phys.Vec3(x, y, z));
    }

    public static Direction getApproximateNearest(net.minecraft.world.phys.Vec3 v) {
        return getNearest(v.x, v.y, v.z);
    }

    public Direction getOpposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    /** Along which axis it points. */
    public Axis getAxis() {
        return x != 0 ? Axis.X : y != 0 ? Axis.Y : Axis.Z;
    }

    /** Whether it points the axis' positive way. */
    public AxisDirection getAxisDirection() {
        return x + y + z > 0 ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE;
    }

    /** Its number among the horizontal ones: south, west, north, east are 0 to 3; -1 for up and down. */
    public int get2DDataValue() {
        return switch (this) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> -1;
        };
    }

    public static Direction from2DDataValue(int value) {
        return new Direction[] {SOUTH, WEST, NORTH, EAST}[Math.floorMod(value, 4)];
    }

    /** The horizontal direction a yaw faces (degrees: south 0, west 90, north 180, east 270). */
    public static Direction fromYRot(double yaw) {
        return from2DDataValue((int) Math.floor(yaw / 90.0 + 0.5));
    }

    /** Its yaw in degrees: south 0, west 90, north 180, east 270. */
    public float toYRot() {
        return (get2DDataValue() & 3) * 90;
    }

    /** Turned a quarter clockwise seen from above (horizontal ones only). */
    public Direction getClockWise() {
        return switch (this) {
            case NORTH -> EAST;
            case EAST -> SOUTH;
            case SOUTH -> WEST;
            case WEST -> NORTH;
            default -> throw new IllegalStateException("Unable to get Y-rotated facing of " + this);
        };
    }

    public Direction getCounterClockWise() {
        return getClockWise().getOpposite();
    }

    /**
     * Turned a quarter clockwise about {@code axis}, looking from its positive end; a direction along the axis stays
     * itself (about Y, as {@link #getClockWise()}).
     */
    public Direction getClockWise(Axis axis) {
        Direction[] ring = ring(axis);
        int at = java.util.Arrays.asList(ring).indexOf(this);
        return at < 0 ? this : ring[(at + 1) % 4];
    }

    /** Turned a quarter counter-clockwise about {@code axis}; a direction along the axis stays itself. */
    public Direction getCounterClockWise(Axis axis) {
        Direction[] ring = ring(axis);
        int at = java.util.Arrays.asList(ring).indexOf(this);
        return at < 0 ? this : ring[(at + 3) % 4];
    }

    /** The four directions about {@code axis}, each a clockwise quarter turn from the one before. */
    private static Direction[] ring(Axis axis) {
        return switch (axis) {
            case X -> new Direction[] {UP, NORTH, DOWN, SOUTH};
            case Y -> new Direction[] {NORTH, EAST, SOUTH, WEST};
            case Z -> new Direction[] {UP, EAST, DOWN, WEST};
        };
    }

    /** By name ({@code north}), as the game's data writes a direction (D-254). */
    public static final StringRepresentable.EnumCodec<Direction> CODEC = StringRepresentable.fromEnum(Direction::values);
    /** By number (0 to 5), as old data wrote a direction. */
    public static final com.mojang.serialization.Codec<Direction> LEGACY_ID_CODEC =
            com.mojang.serialization.Codec.BYTE.xmap(Direction::from3DDataValue, d -> (byte) d.get3DDataValue());
    public static final com.google.common.collect.ImmutableList<Axis> YXZ_AXIS_ORDER =
            com.google.common.collect.ImmutableList.of(Axis.Y, Axis.X, Axis.Z);

    public static java.util.stream.Stream<Direction> stream() {
        return java.util.Arrays.stream(values());
    }

    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Direction> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(Direction::from3DDataValue,
                    Direction::get3DDataValue);

    /** Kiln's stand-in for {@code Direction.Axis}. */
    public enum Axis implements java.util.function.Predicate<Direction>, StringRepresentable {
        X("x"),
        Y("y"),
        Z("z");

        private final String name;

        Axis(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean isVertical() {
            return this == Y;
        }

        public boolean isHorizontal() {
            return this != Y;
        }

        @Override
        public boolean test(Direction direction) {
            return direction != null && direction.getAxis() == this;
        }

        public int choose(int x, int y, int z) {
            return this == X ? x : this == Y ? y : z;
        }

        public double choose(double x, double y, double z) {
            return this == X ? x : this == Y ? y : z;
        }

        public static final Axis[] VALUES = values();
        /** By name ({@code x}), as the game's data writes an axis (D-254). */
        public static final StringRepresentable.EnumCodec<Axis> CODEC = StringRepresentable.fromEnum(Axis::values);

        /** The axis called {@code name} ({@code y}), or null. */
        public static Axis byName(String name) {
            return CODEC.byName(name);
        }

        /** The direction along it toward lower coordinates: west, down or north. */
        public Direction getNegative() {
            return this == X ? WEST : this == Y ? DOWN : NORTH;
        }

        /** The positive direction along it: east, up or south. */
        public Direction getPositive() {
            return this == X ? EAST : this == Y ? UP : SOUTH;
        }

        public Plane getPlane() {
            return this == Y ? Plane.VERTICAL : Plane.HORIZONTAL;
        }
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        // End of what tools/kiln-stubs.py generated.
    }

    /** Kiln's stand-in for {@code Direction.AxisDirection}. */
    public enum AxisDirection {
        POSITIVE(1),
        NEGATIVE(-1);

        private final int step;

        AxisDirection(int step) {
            this.step = step;
        }

        public int getStep() {
            return step;
        }

        public AxisDirection opposite() {
            return this == POSITIVE ? NEGATIVE : POSITIVE;
        }
    }

    /** Kiln's stand-in for {@code Direction.Plane}. */
    public enum Plane implements java.util.function.Predicate<Direction>, Iterable<Direction> {
        HORIZONTAL(NORTH, EAST, SOUTH, WEST),
        VERTICAL(UP, DOWN);

        private final java.util.List<Direction> faces;

        Plane(Direction... faces) {
            this.faces = java.util.List.of(faces);
        }

        @Override
        public boolean test(Direction direction) {
            return direction != null && faces.contains(direction);
        }

        @Override
        public java.util.Iterator<Direction> iterator() {
            return faces.iterator();
        }

        public java.util.stream.Stream<Direction> stream() {
            return faces.stream();
        }

        public Direction getRandomDirection(net.minecraft.util.RandomSource random) {
            return faces.get(random.nextInt(faces.size()));
        }

        public java.util.List<Direction> shuffledCopy(net.minecraft.util.RandomSource random) {
            java.util.List<Direction> copy = new java.util.ArrayList<>(faces);
            for (int i = copy.size() - 1; i > 0; i--) {
                java.util.Collections.swap(copy, i, random.nextInt(i + 1));
            }
            return copy;
        }
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        // End of what tools/kiln-stubs.py generated.
    }

    /** The direction called {@code name} ({@code north}), or null. */
    /** Its number as the game's data writes it: down, up, north, south, west, east are 0 to 5. */
    public int get3DDataValue() {
        return ordinal();
    }

    public static Direction from3DDataValue(int value) {
        return values()[Math.abs(value % 6)];
    }

    public static Direction byName(String name) {
        for (Direction d : values()) {
            if (d.name.equals(name)) {
                return d;
            }
        }
        return null;
    }

    /** Kiln's own: the direction of a step ({@code 0 1 0} is up), or null. */
    public static Direction kiln$of(int x, int y, int z) {
        for (Direction d : values()) {
            if (d.x == x && d.y == y && d.z == z) {
                return d;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return name;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static net.minecraft.core.Direction[] orderedByNearest(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.core.Direction.orderedByNearest"); return null; }
    public static net.minecraft.core.Direction rotate(org.joml.Matrix4fc p0, net.minecraft.core.Direction p1) { kiln.Missing.called("net.minecraft.core.Direction.rotate"); return null; }
    public org.joml.Quaternionf getRotation() { kiln.Missing.called("net.minecraft.core.Direction.getRotation"); return null; }
    public org.joml.Vector3f step() { kiln.Missing.called("net.minecraft.core.Direction.step"); return null; }
    public static net.minecraft.core.Direction fromAxisAndDirection(net.minecraft.core.Direction.Axis p0, net.minecraft.core.Direction.AxisDirection p1) { kiln.Missing.called("net.minecraft.core.Direction.fromAxisAndDirection"); return null; }
    public static net.minecraft.core.Direction getApproximateNearest(float p0, float p1, float p2) { kiln.Missing.called("net.minecraft.core.Direction.getApproximateNearest"); return null; }
    public static net.minecraft.core.Direction get(net.minecraft.core.Direction.AxisDirection p0, net.minecraft.core.Direction.Axis p1) { kiln.Missing.called("net.minecraft.core.Direction.get"); return null; }
    public static com.google.common.collect.ImmutableList<net.minecraft.core.Direction.Axis> axisStepOrder(net.minecraft.world.phys.Vec3 p0) { kiln.Missing.called("net.minecraft.core.Direction.axisStepOrder"); return com.google.common.collect.ImmutableList.of(); }
    public net.minecraft.core.Vec3i getUnitVec3i() { return new net.minecraft.core.Vec3i(getStepX(), getStepY(), getStepZ()); }
    public org.joml.Vector3fc getUnitVec3f() { kiln.Missing.called("net.minecraft.core.Direction.getUnitVec3f"); return null; }
    // End of what tools/kiln-stubs.py generated.;
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.world.phys.Vec3 getUnitVec3() { kiln.Missing.called("net.minecraft.core.Direction.getUnitVec3"); return null; }
    // End of what tools/kiln-stubs.py generated.;
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    private net.minecraft.core.Vec3i normal;
    // End of what tools/kiln-stubs.py generated.
}
