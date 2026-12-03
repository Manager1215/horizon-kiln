package net.minecraft.world.level.gameevent.vibrations;

public interface VibrationSystem {
    /** The game's is a map the game fills with each event's frequency (a {@code Reference2IntOpenHashMap}): mods put theirs in at start (Enderscape, D-272). */
    public static final java.util.function.ToIntFunction<net.minecraft.resources.ResourceKey<net.minecraft.world.level.gameevent.GameEvent>> VIBRATION_FREQUENCY_FOR_EVENT = new it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap<>();
    net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data getVibrationData();
    net.minecraft.world.level.gameevent.vibrations.VibrationSystem.User getVibrationUser();
    public static interface User {
        int getListenerRadius();
        net.minecraft.world.level.gameevent.PositionSource getPositionSource();
        boolean canReceiveVibration(net.minecraft.server.level.ServerLevel p0, net.minecraft.core.BlockPos p1, net.minecraft.core.Holder<net.minecraft.world.level.gameevent.GameEvent> p2, net.minecraft.world.level.gameevent.GameEvent.Context p3);
        void onReceiveVibration(net.minecraft.server.level.ServerLevel p0, net.minecraft.core.BlockPos p1, net.minecraft.core.Holder<net.minecraft.world.level.gameevent.GameEvent> p2, net.minecraft.world.entity.Entity p3, net.minecraft.world.entity.Entity p4, float p5);
    }
    public static interface Ticker {
    }
    public static class Listener implements net.minecraft.world.level.gameevent.GameEventListener {
        public Listener(net.minecraft.world.level.gameevent.vibrations.VibrationSystem p0) {  }
        public net.minecraft.world.level.gameevent.PositionSource getListenerSource() { kiln.Missing.called("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Listener.getListenerSource"); return null; }
        public int getListenerRadius() { kiln.Missing.called("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Listener.getListenerRadius"); return 0; }
        public boolean handleGameEvent(net.minecraft.server.level.ServerLevel p0, net.minecraft.core.Holder<net.minecraft.world.level.gameevent.GameEvent> p1, net.minecraft.world.level.gameevent.GameEvent.Context p2, net.minecraft.world.phys.Vec3 p3) { kiln.Missing.called("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Listener.handleGameEvent"); return false; }
        protected Listener() {  }
    }
    public static class Data {
        public static final com.mojang.serialization.Codec<net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data> CODEC = kiln.Constants.codec("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data.CODEC");
        public Data() {  }
        public net.minecraft.world.level.gameevent.vibrations.VibrationSelector getSelectionStrategy() { kiln.Missing.called("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data.getSelectionStrategy"); return null; }
        public net.minecraft.world.level.gameevent.vibrations.VibrationInfo getCurrentVibration() { kiln.Missing.called("net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data.getCurrentVibration"); return new net.minecraft.world.level.gameevent.vibrations.VibrationInfo((net.minecraft.core.Holder) null, (float) 0.0F, (net.minecraft.world.phys.Vec3) null, (java.util.UUID) null, (java.util.UUID) null, (net.minecraft.world.entity.Entity) null); }
    }
}
