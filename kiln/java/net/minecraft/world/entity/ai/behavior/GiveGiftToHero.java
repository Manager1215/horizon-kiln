package net.minecraft.world.entity.ai.behavior;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Kiln's stand-in for {@code GiveGiftToHero}: a villager's gift to the Hero of the Village, by profession. Horizon's
 * villagers give it; this holds the table of gifts, which a mod reaches through an accessor or a mixin at start to add
 * its own professions' (Friends and Foes, D-314, D-331).
 */
public class GiveGiftToHero extends Behavior<Villager> {
    private static final Map<ResourceKey<VillagerProfession>, ResourceKey<LootTable>> GIFTS = gifts();

    public GiveGiftToHero(int delay) {
        super();
    }

    // The behaviour's own members, by hand: Horizon's villagers run the gift, so this one never starts. The generator
    // can't place them in the generated Behavior for this class: javac names them with Villager, the game's erased
    // descriptors with LivingEntity.
    public boolean tryStart(ServerLevel level, Villager villager, long time) {
        return false;
    }

    public void tickOrStop(ServerLevel level, Villager villager, long time) {
    }

    public void doStop(ServerLevel level, Villager villager, long time) {
    }

    private static Map<ResourceKey<VillagerProfession>, ResourceKey<LootTable>> gifts() {
        Map<ResourceKey<VillagerProfession>, ResourceKey<LootTable>> gifts = new HashMap<>();
        for (String job : new String[] {"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman",
                "fletcher", "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith"}) {
            gifts.put(ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.withDefaultNamespace(job)),
                    ResourceKey.create(Registries.LOOT_TABLE,
                            Identifier.withDefaultNamespace("gameplay/hero_of_the_village/" + job + "_gift")));
        }
        return gifts;
    }
}
