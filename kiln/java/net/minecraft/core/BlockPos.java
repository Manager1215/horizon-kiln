package net.minecraft.core;

/** Kiln's stand-in for {@code BlockPos}: a block's position in a level. */
public class BlockPos extends Vec3i {
    public static final BlockPos ZERO = new BlockPos(0, 0, 0);

    /** As the game's data writes a position: [x, y, z]. */
    public static final com.mojang.serialization.Codec<BlockPos> CODEC = com.mojang.serialization.Codec.INT_STREAM
            .comapFlatMap(stream -> {
                int[] xyz = stream.limit(4).toArray();
                return xyz.length == 3 ? com.mojang.serialization.DataResult.success(new BlockPos(xyz[0], xyz[1], xyz[2]))
                        : com.mojang.serialization.DataResult.error(() -> "a position is 3 numbers");
            }, pos -> java.util.stream.IntStream.of(pos.getX(), pos.getY(), pos.getZ()));
    /** As the game sends a position: packed in a long. */
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, BlockPos> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.of((buffer, pos) -> buffer.writeLong(pos.asLong()),
                    buffer -> BlockPos.of(buffer.readLong()));

    /** Packed as the game packs it: x and z in 26 bits each, y in 12. */
    public long asLong() {
        return ((long) getX() & 0x3FFFFFFL) << 38 | ((long) getZ() & 0x3FFFFFFL) << 12 | (long) getY() & 0xFFFL;
    }

    public static BlockPos of(long packed) {
        return new BlockPos((int) (packed >> 38), (int) (packed << 52 >> 52), (int) (packed << 26 >> 38));
    }

    public BlockPos(int x, int y, int z) {
        super(x, y, z);
    }

    public static BlockPos containing(double x, double y, double z) {
        return new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    public BlockPos offset(int x, int y, int z) {
        return new BlockPos(getX() + x, getY() + y, getZ() + z);
    }

    public BlockPos above() {
        return offset(0, 1, 0);
    }

    public BlockPos below() {
        return offset(0, -1, 0);
    }

    public BlockPos below(int steps) {
        return offset(0, -steps, 0);
    }

    public BlockPos above(int steps) {
        return offset(0, steps, 0);
    }

    /** What a walk over positions does at one ({@link #breadthFirstTraversal}). */
    public enum TraversalNodeStatus {
        /** Count it and go on to its neighbours. */
        ACCEPT,
        /** Neither count it nor go past it. */
        SKIP,
        /** End the walk. */
        STOP
    }

    /**
     * Walks out from {@code start}, nearest first, at most {@code maxDepth} steps away: each position {@code
     * neighbours} gives is visited once, and only past positions {@code visit} accepts. Ends when {@code maxCount}
     * were accepted ({@code start} among them) or {@code visit} says stop; returns how many were.
     */
    public static int breadthFirstTraversal(BlockPos start, int maxDepth, int maxCount,
            java.util.function.BiConsumer<BlockPos, java.util.function.Consumer<BlockPos>> neighbours,
            java.util.function.Function<BlockPos, TraversalNodeStatus> visit) {
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.Map<BlockPos, Integer> depth = new java.util.HashMap<>();
        queue.add(start.immutable());
        depth.put(start.immutable(), 0);
        int accepted = 0;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            TraversalNodeStatus status = visit.apply(pos);
            if (status == TraversalNodeStatus.STOP) {
                break;
            }
            if (status != TraversalNodeStatus.ACCEPT) {
                continue;
            }
            if (++accepted >= maxCount) {
                break;
            }
            int steps = depth.get(pos);
            if (steps < maxDepth) {
                neighbours.accept(pos, next -> {
                    BlockPos at = next.immutable();
                    if (depth.putIfAbsent(at, steps + 1) == null) {
                        queue.add(at);
                    }
                });
            }
        }
        return accepted;
    }

    public BlockPos relative(Direction direction) {
        return relative(direction, 1);
    }

    public BlockPos relative(Direction direction, int steps) {
        return offset(direction.getStepX() * steps, direction.getStepY() * steps, direction.getStepZ() * steps);
    }

    public BlockPos north() {
        return relative(Direction.NORTH);
    }

    public BlockPos south() {
        return relative(Direction.SOUTH);
    }

    public BlockPos west() {
        return relative(Direction.WEST);
    }

    public BlockPos east() {
        return relative(Direction.EAST);
    }

    public BlockPos immutable() {
        return this;
    }
    /** The positions of the box between two corners, ends included, x then y then z (the game's order). */
    public static java.lang.Iterable<BlockPos> betweenClosed(BlockPos a, BlockPos b) {
        return betweenClosed(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    public static java.lang.Iterable<BlockPos> betweenClosed(net.minecraft.world.phys.AABB box) {
        return betweenClosed(net.minecraft.util.Mth.floor(box.minX), net.minecraft.util.Mth.floor(box.minY),
                net.minecraft.util.Mth.floor(box.minZ), net.minecraft.util.Mth.floor(box.maxX),
                net.minecraft.util.Mth.floor(box.maxY), net.minecraft.util.Mth.floor(box.maxZ));
    }

    public static java.lang.Iterable<BlockPos> betweenClosed(int x0, int y0, int z0, int x1, int y1, int z1) {
        return () -> betweenClosedStream(x0, y0, z0, x1, y1, z1).iterator();
    }

    public static java.util.stream.Stream<BlockPos> betweenClosedStream(BlockPos a, BlockPos b) {
        return java.util.stream.StreamSupport.stream(betweenClosed(a, b).spliterator(), false);
    }

    public static java.util.stream.Stream<BlockPos> betweenClosedStream(net.minecraft.world.phys.AABB box) {
        return java.util.stream.StreamSupport.stream(betweenClosed(box).spliterator(), false);
    }

    public static java.util.stream.Stream<BlockPos> betweenClosedStream(int x0, int y0, int z0, int x1, int y1, int z1) {
        long sx = Math.max(0, x1 - x0 + 1L), sy = Math.max(0, y1 - y0 + 1L), sz = Math.max(0, z1 - z0 + 1L);
        return java.util.stream.LongStream.range(0, sx * sy * sz).mapToObj(i ->
                new BlockPos(x0 + (int) (i % sx), y0 + (int) (i / sx % sy), z0 + (int) (i / (sx * sy))));
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    /** A position that moves (D-186): a scanner's cursor. */
    public static class MutableBlockPos extends net.minecraft.core.BlockPos {
        public MutableBlockPos() { super((int) 0, (int) 0, (int) 0); }
        public MutableBlockPos(int p0, int p1, int p2) { super(p0, p1, p2); }
        public MutableBlockPos(double p0, double p1, double p2) {
            super(net.minecraft.util.Mth.floor(p0), net.minecraft.util.Mth.floor(p1), net.minecraft.util.Mth.floor(p2));
        }

        public MutableBlockPos set(int x, int y, int z) {
            setX(x);
            setY(y);
            setZ(z);
            return this;
        }

        public MutableBlockPos set(double x, double y, double z) {
            return set(net.minecraft.util.Mth.floor(x), net.minecraft.util.Mth.floor(y), net.minecraft.util.Mth.floor(z));
        }

        public MutableBlockPos set(net.minecraft.core.Vec3i pos) {
            return set(pos.getX(), pos.getY(), pos.getZ());
        }

        @Override
        public MutableBlockPos setX(int x) {
            super.setX(x);
            return this;
        }

        @Override
        public MutableBlockPos setY(int y) {
            super.setY(y);
            return this;
        }

        @Override
        public MutableBlockPos setZ(int z) {
            super.setZ(z);
            return this;
        }

        public MutableBlockPos move(net.minecraft.core.Direction direction) {
            return set(getX() + direction.getStepX(), getY() + direction.getStepY(), getZ() + direction.getStepZ());
        }

        public MutableBlockPos move(int dx, int dy, int dz) {
            return set(getX() + dx, getY() + dy, getZ() + dz);
        }

        @Override
        public net.minecraft.core.BlockPos immutable() {
            return new net.minecraft.core.BlockPos(getX(), getY(), getZ());
        }

        public MutableBlockPos setWithOffset(Vec3i pos, Vec3i offset) {
            return set(pos.getX() + offset.getX(), pos.getY() + offset.getY(), pos.getZ() + offset.getZ());
        }

        public MutableBlockPos setWithOffset(Vec3i pos, Direction direction) {
            return set(pos.getX() + direction.getStepX(), pos.getY() + direction.getStepY(),
                    pos.getZ() + direction.getStepZ());
        }

        public MutableBlockPos setWithOffset(Vec3i pos, int dx, int dy, int dz) {
            return set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
        }

        public MutableBlockPos set(long packed) {
            return set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
        }

        public MutableBlockPos move(Direction direction, int steps) {
            return set(getX() + direction.getStepX() * steps, getY() + direction.getStepY() * steps,
                    getZ() + direction.getStepZ() * steps);
        }

        public MutableBlockPos move(Vec3i offset) {
            return set(getX() + offset.getX(), getY() + offset.getY(), getZ() + offset.getZ());
        }

        /** A fixed position {@code steps} along {@code axis} (vanilla's moves none of this one). */
        @Override
        public BlockPos relative(Direction.Axis axis, int steps) {
            return immutable().relative(axis, steps);
        }
    }
    // End of what tools/kiln-stubs.py generated.
    /** The x of a packed position ({@link #asLong()}). */
    public static int getX(long packed) {
        return (int) (packed >> 38);
    }

    public static int getY(long packed) {
        return (int) (packed << 52 >> 52);
    }

    public static int getZ(long packed) {
        return (int) (packed << 26 >> 38);
    }

    public static long asLong(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (long) y & 0xFFFL;
    }

    /** A packed position moved by (dx, dy, dz). */
    public static long offset(long packed, int dx, int dy, int dz) {
        return asLong(getX(packed) + dx, getY(packed) + dy, getZ(packed) + dz);
    }

    /** The block a point is in (an entity's eyes, D-311). */
    public static BlockPos containing(Position pos) {
        return containing(pos.x(), pos.y(), pos.z());
    }

    @Override
    public BlockPos offset(Vec3i other) {
        return offset(other.getX(), other.getY(), other.getZ());
    }

    public BlockPos subtract(Vec3i other) {
        return offset(-other.getX(), -other.getY(), -other.getZ());
    }

    @Override
    public BlockPos multiply(int scale) {
        return scale == 1 ? this : new BlockPos(getX() * scale, getY() * scale, getZ() * scale);
    }

    public BlockPos north(int steps) {
        return relative(Direction.NORTH, steps);
    }

    public BlockPos south(int steps) {
        return relative(Direction.SOUTH, steps);
    }

    public BlockPos west(int steps) {
        return relative(Direction.WEST, steps);
    }

    public BlockPos east(int steps) {
        return relative(Direction.EAST, steps);
    }

    public BlockPos relative(Direction.Axis axis, int steps) {
        if (steps == 0) {
            return this;
        }
        return offset(axis == Direction.Axis.X ? steps : 0, axis == Direction.Axis.Y ? steps : 0,
                axis == Direction.Axis.Z ? steps : 0);
    }

    /** Turned about the origin's vertical axis, as a structure's piece turns. */
    public BlockPos rotate(net.minecraft.world.level.block.Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new BlockPos(-getZ(), getY(), getX());
            case CLOCKWISE_180 -> new BlockPos(-getX(), getY(), -getZ());
            case COUNTERCLOCKWISE_90 -> new BlockPos(getZ(), getY(), -getX());
            default -> this;
        };
    }

    public BlockPos atY(int y) {
        return new BlockPos(getX(), y, getZ());
    }

    public MutableBlockPos mutable() {
        return new MutableBlockPos(getX(), getY(), getZ());
    }

    /** The positions no more than dx, dy and dz from {@code center} along each axis, fewest steps from it first. */
    public static java.lang.Iterable<BlockPos> withinManhattan(BlockPos center, int dx, int dy, int dz) {
        int most = dx + dy + dz;
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (int d = 0; d <= most; d++) {
            for (int x = -dx; x <= dx; x++) {
                for (int y = -dy; y <= dy; y++) {
                    for (int z = -dz; z <= dz; z++) {
                        if (Math.abs(x) + Math.abs(y) + Math.abs(z) == d) {
                            out.add(center.offset(x, y, z));
                        }
                    }
                }
            }
        }
        return out;
    }

    /** The positions within the box around {@code center} by their steps from it, nearest first. */
    public static java.lang.Iterable<BlockPos> withinClippedManhattan(BlockPos center, int dx, int dy, int dz) {
        return withinManhattan(center, dx, dy, dz);
    }

    public static java.lang.Iterable<BlockPos> withinBoxByManhattanDistance(BlockPos center, int dx, int dy, int dz) {
        return withinManhattan(center, dx, dy, dz);
    }

    /** {@code count} positions picked at random in the box from (x0, y0, z0) to (x1, y1, z1), ends included. */
    public static java.lang.Iterable<BlockPos> randomBetweenClosed(net.minecraft.util.RandomSource random, int count,
            int x0, int y0, int z0, int x1, int y1, int z1) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            out.add(new BlockPos(x0 + random.nextInt(x1 - x0 + 1), y0 + random.nextInt(y1 - y0 + 1),
                    z0 + random.nextInt(z1 - z0 + 1)));
        }
        return out;
    }

    /** {@code count} positions picked at random no more than {@code radius} from {@code center} along each axis. */
    public static java.lang.Iterable<BlockPos> randomInCube(net.minecraft.util.RandomSource random, int count,
            BlockPos center, int radius) {
        return randomBetweenClosed(random, count, center.getX() - radius, center.getY() - radius,
                center.getZ() - radius, center.getX() + radius, center.getY() + radius, center.getZ() + radius);
    }

    /** Rings of positions out from {@code center} in the plane of the two directions, as a spiral walks them. */
    public static java.lang.Iterable<MutableBlockPos> spiralAround(BlockPos center, int radius, Direction first,
            Direction second) {
        java.util.List<MutableBlockPos> out = new java.util.ArrayList<>();
        out.add(center.mutable());
        for (int r = 1; r <= radius; r++) {
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) == r) {
                        out.add(center.mutable().move(first, a).move(second, b));
                    }
                }
            }
        }
        return out;
    }
}
