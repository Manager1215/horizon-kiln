package net.minecraft.server.level;

import java.util.UUID;
import kiln.Server;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Kiln's stand-in for {@code ServerPlayer}: a player as the server saw them when it called the mod. */
public class ServerPlayer extends Player {
    private boolean quiet;
    private AbstractContainerMenu opened;
    /** The server they play on: the game's one (Veinminer asks it their permissions as they join, D-253). */
    public net.minecraft.server.MinecraftServer server = net.minecraft.server.MinecraftServer.kiln$server();

    /** Their connection to the server (its packets are Horizon's). */
    public net.minecraft.server.network.ServerGamePacketListenerImpl connection =
            new net.minecraft.server.network.ServerGamePacketListenerImpl(this);

    /**
     * The part of them that breaks and uses blocks, as the game's: a mod breaks a block as the player through it
     * ({@code player.gameMode.destroyBlock(pos)}, VeinMiner), the bridge's calls go into it (D-204, D-229).
     */
    public final ServerPlayerGameMode gameMode = new ServerPlayerGameMode(this);

    /**
     * The game's: {@code profile}'s player in {@code level}, at its origin, in survival mode until Horizon says. Every
     * player Kiln makes is made by it, so a mod's mixin in it runs (Carpet's action pack, D-313).
     */
    public ServerPlayer(net.minecraft.server.MinecraftServer server, ServerLevel level, com.mojang.authlib.GameProfile profile,
            ClientInformation information) {
        if (server != null) {
            this.server = server;
        }
        this.uuid = profile != null ? profile.id() : new UUID(0, 0);
        this.name = profile != null ? profile.name() : "";
        this.level = level;
        net.minecraft.world.level.GameType.byId(kiln$gameMode).updatePlayerAbilities(getAbilities());
        described = true;
    }

    /** Kiln's own: the player the game described, made by the game's constructor and then placed. */
    public ServerPlayer(UUID uuid, String name, ServerLevel level, double x, double y, double z, int gameMode, float health) {
        this(net.minecraft.server.MinecraftServer.kiln$server(), level, new com.mojang.authlib.GameProfile(uuid, name),
                null);
        this.x = x;
        this.y = y;
        this.z = z;
        this.kiln$gameMode = gameMode;
        this.gameMode.setLevel(level);
        this.health = health;
        net.minecraft.world.level.GameType.byId(gameMode).updatePlayerAbilities(getAbilities());
        // What the mods' mixins added to the player stays theirs from call to call, as on the game's one object (D-308).
        kiln.MixinFields.carry(this);
    }

    /** Whether the constructor is done: who the player is is known. */
    private boolean described;

    /** Kiln's own: whether the player is made, and who they are known. */
    public boolean kiln$described() {
        return described;
    }

    @Override
    public ServerLevel level() {
        return (ServerLevel) level;
    }

    /** A line in their chat, or over their hotbar when {@code overlay}. */
    public void sendSystemMessage(net.minecraft.network.chat.Component message, boolean overlay) {
        if (overlay) {
            sendOverlayMessage(message);
        } else {
            sendSystemMessage(message);
        }
    }

    /**
     * Their permissions: the operator level the game gives them, asked during a server call (a recipe viewer's cheat
     * mode is for operators, D-167); none outside one.
     */
    public net.minecraft.server.permissions.PermissionSet permissions() {
        int level = 0;
        if (Server.inCall()) {
            try {
                level = Integer.parseInt(Server.ask("permission").trim());
            } catch (NumberFormatException e) {
                level = 0;
            }
        }
        return net.minecraft.server.permissions.LevelBasedPermissionSet.forLevel(
                net.minecraft.server.permissions.PermissionLevel.byId(level));
    }

    /** Fabric's permission checks fall back to their operator level ({@link #permissions}). */
    @Override
    public net.minecraft.server.permissions.PermissionSet kiln$permissions() {
        return permissions();
    }

    /** A command source for them, with their permissions, as the game makes one. */
    public net.minecraft.commands.CommandSourceStack createCommandSourceStack() {
        return net.minecraft.commands.CommandSourceStack.kiln$player(this, permissions());
    }

    /** Who they are, as the server lists players. */
    public net.minecraft.server.players.NameAndId nameAndId() {
        return new net.minecraft.server.players.NameAndId(getUUID(), getScoreboardName());
    }

    /** Their profile: id and name (REI's server side reads the name each tick, D-215). */
    @Override
    public com.mojang.authlib.GameProfile getGameProfile() {
        return new com.mojang.authlib.GameProfile(getUUID(), getScoreboardName());
    }

    private net.minecraft.stats.ServerStatsCounter stats;

    /** Their statistics: Horizon's, asked for during a server call ({@code ServerStatsCounter}). */
    public net.minecraft.stats.ServerStatsCounter getStats() {
        if (stats == null) {
            stats = new net.minecraft.stats.ServerStatsCounter(getUUID());
        }
        return stats;
    }

    /**
     * Their game mode set, as the game does; false when it is that already. The Java player has it at once, with the
     * abilities it gives ({@code GameType.updatePlayerAbilities}), and the game sets it with its own {@code /gamemode}
     * once the mod's code is done (D-273): Horizon gives them the mode's flight, as it derives flight from the mode.
     */
    public boolean setGameMode(net.minecraft.world.level.GameType mode) {
        if (mode == null || kiln$gameMode == mode.getId()) {
            return false;
        }
        kiln$gameMode = mode.getId();
        mode.updatePlayerAbilities(getAbilities());
        kiln$command("gamemode " + mode.getName() + " @s");
        return true;
    }

    /**
     * An effect they took, given by the game's own {@code /effect give} once the mod's code is done (D-273): its
     * duration in whole seconds, rounded up (or infinite), its amplifier, its particles hidden when it isn't visible.
     * Whether it is ambient and shows its icon the command doesn't say. One that ends at once is given nothing.
     */
    @Override
    protected void kiln$effectGiven(net.minecraft.world.effect.MobEffectInstance effect) {
        String id = effect.getEffect().getRegisteredName();
        if (!effect.isInfiniteDuration() && effect.getDuration() <= 0 || !id.contains(":")) {
            return;
        }
        String seconds = effect.isInfiniteDuration() ? "infinite"
                : Integer.toString((int) Math.min(1_000_000L, (effect.getDuration() + 19L) / 20L));
        kiln$command("effect give @s " + id + " " + seconds + " " + effect.getAmplifier() + " " + !effect.isVisible());
    }

    /**
     * The effect taken off, as the game does: the game's own {@code /effect clear} takes it off once the mod's code is
     * done (D-273). Whether they had it is what Java knows: the effects the mods gave them in this call.
     */
    @Override
    public boolean removeEffect(Holder<net.minecraft.world.effect.MobEffect> effect) {
        boolean had = activeEffects.remove(effect) != null;
        if (effect != null && effect.getRegisteredName().contains(":")) {
            kiln$command("effect clear @s " + effect.getRegisteredName());
        }
        return had;
    }

    /**
     * Kiln's own: a game command run as this player once the mod's code is done, at their place, quietly, as an
     * operator of level 2 would type it (a {@code command} effect, D-250; {@code @s} is them).
     */
    private void kiln$command(String line) {
        String dimension = level == null ? "minecraft:overworld" : level().dimension().identifier().toString();
        kiln$effect("command " + dimension + " 2 1 " + getX() + " " + getY() + " " + getZ() + " " + getYRot() + " "
                + getXRot() + " " + line);
    }

    /** Kiln's own: the game's values of an attribute, before the mod's code runs. */
    public void kiln$setAttribute(Holder<Attribute> attribute, double base, double value) {
        attributes.put(attribute, kiln$newAttribute(attribute, base, value));
    }

    /**
     * Kiln's own: what the player holds, before the mod's code runs. The main hand's stack is the inventory's in the
     * selected slot too (a mod finds its seeds there); the game's other slots aren't a server call's.
     */
    public void kiln$setHands(ItemStack main, ItemStack off) {
        mainHand = main;
        offHand = off;
        getInventory().kiln$hold(main);
    }

    /**
     * The player's server tick: Horizon ticks them; the mods' mixins in this (and in {@code Player}'s, {@code
     * LivingEntity}'s and {@code Entity}'s, which it calls first) run at Horizon's {@code player_tick} hook, with the
     * level's {@code isClientSide()} false (Kiln's Mixin bridge, D-102).
     */
    @Override
    public void tick() {
        super.tick();
    }

    /**
     * The player died, of {@code source}: Horizon kills them; the mods' mixins in this run at Horizon's {@code
     * player_died} hook (Kiln's Mixin bridge, D-106), and what they do to the player is done as they respawn.
     */
    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        kiln.Bridge.body(null, source);
    }

    /**
     * The new player made from {@code old} as the game respawns one ({@code PlayerList.respawn}), {@code alive} when
     * they came back from the End: Horizon keeps what it keeps; Fabric's {@code COPY_FROM} at its end.
     */
    public void restoreFrom(ServerPlayer old, boolean alive) {
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.invoker().copyFromPlayer(old, this, alive);
    }

    /** Kiln's own: a player whose changes go nowhere (the one who died, in a respawn). */
    public void kiln$quiet() {
        quiet = true;
    }

    /** Kiln's own: whether this is the server call's own player, whose state the game can tell and change. */
    public boolean kiln$acting() {
        return described && !quiet && Server.inCall();
    }

    /** What the player wears is the game's, as their inventory's slots are (D-209). */
    @Override
    public ItemStack getItemBySlot(net.minecraft.world.entity.EquipmentSlot slot) {
        if (slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR) {
            getInventory().kiln$read();
        }
        return super.getItemBySlot(slot);
    }

    /** The game's ender chest, for the call's own player (D-209); another's stays empty. */
    @Override
    protected void kiln$fillEnderChest(net.minecraft.world.inventory.PlayerEnderChestContainer chest) {
        if (!quiet) {
            kiln.EnderChests.fill(this, chest);
        }
    }

    /**
     * Closes the menu the player has open, back to their inventory's, as the game does: the menu's {@code removed}
     * runs. What Horizon shows stays: Kiln shows no menu a command opens yet (D-209).
     */
    public void closeContainer() {
        if (containerMenu != null && containerMenu != inventoryMenu) {
            doCloseContainer();
        }
        containerMenu = inventoryMenu;
        opened = null;
    }

    /**
     * The game's: the open menu's {@code removed}, then the player's inventory menu open again. Architectury's mixin
     * fires its menu-closed event after {@code removed} (D-218).
     */
    public void doCloseContainer() {
        containerMenu.removed(this);
        containerMenu = inventoryMenu;
    }

    /** Kiln's own: the menu the mod's code opened during this call, or null. */
    public AbstractContainerMenu kiln$openedMenu() {
        return opened;
    }

    /** Kiln's own: the title of the menu the mod's code opened during this call (its provider's name), or null. */
    public net.minecraft.network.chat.Component kiln$openedMenuTitle() {
        return opened == null ? null : kiln$openedTitle;
    }

    @Override
    protected void kiln$opened(AbstractContainerMenu menu) {
        if (!quiet) {
            opened = menu;
        }
    }

    /** Kiln's own: this player's motion sent to their game (a mod's motion packet, #220, D-187). */
    public void kiln$motion(net.minecraft.world.phys.Vec3 movement) {
        kiln$effect("motion " + movement.x + " " + movement.y + " " + movement.z);
    }

    /**
     * Moved there, as {@code ServerPlayer.teleportTo} does: the game moves them with its own {@code /tp} once the mod's
     * code is done ({@code teleport <dimension> <x> <y> <z> <yaw> <pitch>}, D-231), into another level too. The mod
     * reads the new place back at once. {@code relative} adds to where they are, as vanilla's {@code Relative} does.
     */
    public boolean teleportTo(ServerLevel level, double x, double y, double z,
            java.util.Set<net.minecraft.world.entity.Relative> relative, float yaw, float pitch, boolean resetCamera) {
        java.util.Set<net.minecraft.world.entity.Relative> r = relative == null ? java.util.Set.of() : relative;
        double nx = r.contains(net.minecraft.world.entity.Relative.X) ? getX() + x : x;
        double ny = r.contains(net.minecraft.world.entity.Relative.Y) ? getY() + y : y;
        double nz = r.contains(net.minecraft.world.entity.Relative.Z) ? getZ() + z : z;
        float nyaw = r.contains(net.minecraft.world.entity.Relative.Y_ROT) ? getYRot() + yaw : yaw;
        float npitch = r.contains(net.minecraft.world.entity.Relative.X_ROT) ? getXRot() + pitch : pitch;
        if (!Double.isFinite(nx) || !Double.isFinite(ny) || !Double.isFinite(nz)
                || !Float.isFinite(nyaw) || !Float.isFinite(npitch)) {
            return false;
        }
        ServerLevel to = level == null ? level() : level;
        npitch = Math.max(-90.0F, Math.min(90.0F, npitch));
        this.x = nx;
        this.y = ny;
        this.z = nz;
        this.yRot = nyaw;
        this.xRot = npitch;
        this.level = to;
        kiln$effect("teleport " + to.dimension().identifier() + " " + nx + " " + ny + " " + nz + " " + nyaw + " " + npitch);
        return true;
    }

    /**
     * Kiln's own: the player as they were the moment they left {@code from} (D-308): back in that level, at the portal
     * block {@code entry} they went in by (its centre, and their {@code lastPos}); null keeps them where they are. The
     * call's {@link #teleport(net.minecraft.world.level.portal.TeleportTransition)} brings them where Horizon did.
     */
    public ServerPlayer kiln$departed(ServerLevel from, net.minecraft.core.BlockPos entry) {
        this.level = from;
        if (entry != null) {
            this.x = entry.getX() + 0.5;
            this.y = entry.getY();
            this.z = entry.getZ() + 0.5;
            kiln$lastPos(entry);
            // The portal search in the level left knows it: the mods find the portal they went in by there.
            if (from != null) {
                net.minecraft.world.level.portal.PortalForcer.kiln$entered(from.dimension().identifier().toString(),
                        entry);
            }
        } else {
            kiln$lastPos(blockPosition());
        }
        return this;
    }

    /**
     * Into another level, as {@code ServerPlayer.teleport} (a portal, a respawn, a command into another dimension):
     * Horizon has moved them already when Kiln calls it (D-308: at {@code native_player_changed_dimension}), so the
     * body only puts the stand-in where the transition says, for the mods' mixins at its head and return (Balm's
     * dimension change). Nothing goes back to the game.
     */
    public ServerPlayer teleport(net.minecraft.world.level.portal.TeleportTransition transition) {
        if (transition != null && transition.newLevel() != null && transition.position() != null) {
            this.level = transition.newLevel();
            this.x = transition.position().x;
            this.y = transition.position().y;
            this.z = transition.position().z;
            this.yRot = transition.yRot();
            this.xRot = transition.xRot();
        }
        return kiln.Bridge.body(this, transition);
    }

    /** Moved there in their level, facing as they do ({@code Entity.teleportTo}). */
    @Override
    public void teleportTo(double x, double y, double z) {
        teleportTo(level(), x, y, z, java.util.Set.of(), getYRot(), getXRot(), true);
    }

    @Override
    protected void kiln$effect(String effect) {
        if (!quiet) {
            Server.effect(effect);
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public int awardRecipes(java.util.Collection<net.minecraft.world.item.crafting.RecipeHolder<?>> p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.awardRecipes"); return 0; }
    public void onUpdateAbilities() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.onUpdateAbilities"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public boolean wonGame;
    public net.minecraft.world.level.portal.TeleportTransition findRespawnPositionAndUseSpawnBlock(boolean p0, net.minecraft.world.level.portal.TeleportTransition.PostTeleportTransition p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.findRespawnPositionAndUseSpawnBlock"); return new net.minecraft.world.level.portal.TeleportTransition((net.minecraft.server.level.ServerLevel) null, (net.minecraft.world.phys.Vec3) null, (net.minecraft.world.phys.Vec3) null, (float) 0.0F, (float) 0.0F, (boolean) false, (boolean) false, (java.util.Set) null, (net.minecraft.world.level.portal.TeleportTransition.PostTeleportTransition) null); }
    public boolean bedInRange(net.minecraft.core.BlockPos p0, net.minecraft.core.Direction p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.bedInRange"); return false; }
    public void triggerRecipeCrafted(net.minecraft.world.item.crafting.RecipeHolder<?> p0, java.util.List<net.minecraft.world.item.ItemStack> p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.triggerRecipeCrafted"); }
    public void awardRecipesByKey(java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>> p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.awardRecipesByKey"); }
    public boolean hasDisconnected() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.hasDisconnected"); return false; }
    public void lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor p0, net.minecraft.world.phys.Vec3 p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.lookAt"); }
    public net.minecraft.commands.CommandSource commandSource() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.commandSource"); return null; }
    public void sendChatMessage(net.minecraft.network.chat.OutgoingChatMessage p0, boolean p1, net.minecraft.network.chat.ChatType.Bound p2) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.sendChatMessage"); }
    public void updateOptions(net.minecraft.server.level.ClientInformation p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.updateOptions"); }
    public net.minecraft.server.level.ClientInformation clientInformation() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.clientInformation"); return new net.minecraft.server.level.ClientInformation((java.lang.String) null, (int) 0, (net.minecraft.world.entity.player.ChatVisiblity) null, (boolean) false, (int) 0, (net.minecraft.world.entity.HumanoidArm) null, (boolean) false, (boolean) false, (net.minecraft.server.level.ParticleStatus) null); }
    public void resetLastActionTime() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.resetLastActionTime"); }
    public net.minecraft.stats.ServerRecipeBook getRecipeBook() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getRecipeBook"); return null; }
    public net.minecraft.world.entity.Entity getCamera() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getCamera"); return null; }
    public void setCamera(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setCamera"); }
    public boolean isChangingDimension() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.isChangingDimension"); return false; }
    public void hasChangedDimension() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.hasChangedDimension"); }
    public net.minecraft.server.PlayerAdvancements getAdvancements() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getAdvancements"); return null; }
    public net.minecraft.server.level.ServerPlayer.RespawnConfig getRespawnConfig() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getRespawnConfig"); return null; }
    public void setRespawnPosition(net.minecraft.server.level.ServerPlayer.RespawnConfig p0, boolean p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setRespawnPosition"); }
    public net.minecraft.core.SectionPos getLastSectionPos() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getLastSectionPos"); return null; }
    public net.minecraft.server.level.ChunkTrackingView getChunkTrackingView() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getChunkTrackingView"); return null; }
    public void setChunkTrackingView(net.minecraft.server.level.ChunkTrackingView p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setChunkTrackingView"); }
    public void drop(boolean p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.drop"); }
    public net.minecraft.network.chat.RemoteChatSession getChatSession() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getChatSession"); return new net.minecraft.network.chat.RemoteChatSession((java.util.UUID) null, (net.minecraft.world.entity.player.ProfilePublicKey) null); }
    public boolean startRiding(net.minecraft.world.entity.Entity p0, boolean p1, boolean p2) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.startRiding"); return false; }
    public static record RespawnConfig(net.minecraft.world.level.storage.LevelData.RespawnData respawnData, boolean forced) {
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        public boolean isSamePosition(net.minecraft.server.level.ServerPlayer.RespawnConfig p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.RespawnConfig.isSamePosition"); return false; }
        // End of what tools/kiln-stubs.py generated.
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
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void loadAndSpawnParentVehicle(net.minecraft.world.level.storage.ValueInput p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.loadAndSpawnParentVehicle"); }
    public void loadAndSpawnEnderPearls(net.minecraft.world.level.storage.ValueInput p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.loadAndSpawnEnderPearls"); }
    public void doTick() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.doTick"); }
    public void disconnect() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.disconnect"); }
    public void setChatSession(net.minecraft.network.chat.RemoteChatSession p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setChatSession"); }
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
    public void setExperiencePoints(int p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setExperiencePoints"); }
    public void setExperienceLevels(int p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setExperienceLevels"); }
    public boolean setEntityOnShoulder(net.minecraft.nbt.CompoundTag p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.setEntityOnShoulder"); return false; }
    public void sendMerchantOffers(int p0, net.minecraft.world.item.trading.MerchantOffers p1, int p2, int p3, boolean p4, boolean p5) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.sendMerchantOffers"); }
    public net.minecraft.nbt.CompoundTag getShoulderEntityLeft() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getShoulderEntityLeft"); return null; }
    public net.minecraft.nbt.CompoundTag getShoulderEntityRight() { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.getShoulderEntityRight"); return null; }
    public static record RespawnPosAngle(net.minecraft.world.phys.Vec3 position, float yaw, float pitch) {
        public static net.minecraft.server.level.ServerPlayer.RespawnPosAngle of(net.minecraft.world.phys.Vec3 p0, net.minecraft.core.BlockPos p1, float p2) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.RespawnPosAngle.of"); return new net.minecraft.server.level.ServerPlayer.RespawnPosAngle(p0, p2, (float) 0.0F); }
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void openDialog(net.minecraft.core.Holder<net.minecraft.server.dialog.Dialog> p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.openDialog"); }
    public void resetStat(net.minecraft.stats.Stat<?> p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.resetStat"); }
    public int resetRecipes(java.util.Collection<net.minecraft.world.item.crafting.RecipeHolder<?>> p0) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.resetRecipes"); return 0; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void stopSleepInBed(boolean p0, boolean p1) { kiln.Missing.called("net.minecraft.server.level.ServerPlayer.stopSleepInBed"); }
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
