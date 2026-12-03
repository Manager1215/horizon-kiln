package kiln.test.playerstate;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;

/**
 * Server commands that set the player's state as mods do: {@code /pstest mode <name>} sets their game mode ({@code
 * ServerPlayer.setGameMode}, as Better Gamemode's {@code /gm} does) and says what it answered and the abilities they
 * have then; {@code /pstest blind} gives them blindness for 590 ticks at level II, its particles hidden, then
 * level I for a minute and for a second ({@code addEffect}, as a warp mod's countdown does), and says what each
 * answered; {@code /pstest see} takes it off ({@code removeEffect}).
 */
public class TestPlayerState implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> dispatcher.register(
                Commands.literal("pstest")
                        .then(Commands.literal("mode").then(Commands.argument("name", StringArgumentType.word())
                                .executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            boolean changed = player.setGameMode(GameType.byName(StringArgumentType.getString(c, "name")));
            Abilities a = player.getAbilities();
            return say(c.getSource(), changed + " creative " + player.isCreative() + " spectator " + player.isSpectator()
                    + " mayfly " + a.mayfly + " flying " + a.flying + " instabuild " + a.instabuild + " mayBuild "
                    + a.mayBuild + " invulnerable " + a.invulnerable);
        })))
                        .then(Commands.literal("blind").executes(c -> {
                            ServerPlayer player = c.getSource().getPlayerOrException();
                            boolean first = player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 590, 1, false, false));
                            boolean longer = player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 1200, 0));
                            boolean shorter = player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
                            return say(c.getSource(), first + " " + longer + " " + shorter + " "
                                    + player.hasEffect(MobEffects.BLINDNESS));
                        }))
                        .then(Commands.literal("see").executes(c -> {
                            ServerPlayer player = c.getSource().getPlayerOrException();
                            return say(c.getSource(), Boolean.toString(player.removeEffect(MobEffects.BLINDNESS)));
                        }))));
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
