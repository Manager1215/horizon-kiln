package net.minecraft.world.entity;

/**
 * Kiln's stand-in for {@code EntityTypes}, where 26.x keeps the game's entity types: each the type of the game's
 * registry under its name ({@code VILLAGER} is {@code minecraft:villager}), the same object {@code EntityType}'s own
 * fields and {@code BuiltInRegistries.ENTITY_TYPE} give, so a mod's {@code new Villager(EntityTypes.VILLAGER, level)}
 * is of a type Kiln can name (D-247). A type the registry hasn't (no prepared resources) is registered plainly.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class EntityTypes {
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> ACACIA_CHEST_BOAT = (EntityType) EntityType.kiln$named("acacia_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.allay.Allay> ALLAY = (EntityType) EntityType.kiln$named("allay");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.AreaEffectCloud> AREA_EFFECT_CLOUD = (EntityType) EntityType.kiln$named("area_effect_cloud");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.armadillo.Armadillo> ARMADILLO = (EntityType) EntityType.kiln$named("armadillo");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.ArmorStand> ARMOR_STAND = (EntityType) EntityType.kiln$named("armor_stand");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.arrow.Arrow> ARROW = (EntityType) EntityType.kiln$named("arrow");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.axolotl.Axolotl> AXOLOTL = (EntityType) EntityType.kiln$named("axolotl");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestRaft> BAMBOO_CHEST_RAFT = (EntityType) EntityType.kiln$named("bamboo_chest_raft");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Raft> BAMBOO_RAFT = (EntityType) EntityType.kiln$named("bamboo_raft");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.bee.Bee> BEE = (EntityType) EntityType.kiln$named("bee");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> BIRCH_CHEST_BOAT = (EntityType) EntityType.kiln$named("birch_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Blaze> BLAZE = (EntityType) EntityType.kiln$named("blaze");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Display.BlockDisplay> BLOCK_DISPLAY = (EntityType) EntityType.kiln$named("block_display");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.skeleton.Bogged> BOGGED = (EntityType) EntityType.kiln$named("bogged");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge> BREEZE_WIND_CHARGE = (EntityType) EntityType.kiln$named("breeze_wind_charge");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.camel.Camel> CAMEL = (EntityType) EntityType.kiln$named("camel");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.camel.CamelHusk> CAMEL_HUSK = (EntityType) EntityType.kiln$named("camel_husk");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.feline.Cat> CAT = (EntityType) EntityType.kiln$named("cat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.spider.CaveSpider> CAVE_SPIDER = (EntityType) EntityType.kiln$named("cave_spider");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> CHERRY_CHEST_BOAT = (EntityType) EntityType.kiln$named("cherry_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.chicken.Chicken> CHICKEN = (EntityType) EntityType.kiln$named("chicken");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.fish.Cod> COD = (EntityType) EntityType.kiln$named("cod");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.golem.CopperGolem> COPPER_GOLEM = (EntityType) EntityType.kiln$named("copper_golem");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartCommandBlock> COMMAND_BLOCK_MINECART = (EntityType) EntityType.kiln$named("command_block_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.cow.Cow> COW = (EntityType) EntityType.kiln$named("cow");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Creeper> CREEPER = (EntityType) EntityType.kiln$named("creeper");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.Cushion> CUSHION = (EntityType) EntityType.kiln$named("cushion");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> DARK_OAK_CHEST_BOAT = (EntityType) EntityType.kiln$named("dark_oak_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.dolphin.Dolphin> DOLPHIN = (EntityType) EntityType.kiln$named("dolphin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.Donkey> DONKEY = (EntityType) EntityType.kiln$named("donkey");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball> DRAGON_FIREBALL = (EntityType) EntityType.kiln$named("dragon_fireball");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.zombie.Drowned> DROWNED = (EntityType) EntityType.kiln$named("drowned");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg> EGG = (EntityType) EntityType.kiln$named("egg");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.ElderGuardian> ELDER_GUARDIAN = (EntityType) EntityType.kiln$named("elder_guardian");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Enderman> ENDERMAN = (EntityType) EntityType.kiln$named("enderman");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Endermite> ENDERMITE = (EntityType) EntityType.kiln$named("endermite");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.boss.enderdragon.EnderDragon> ENDER_DRAGON = (EntityType) EntityType.kiln$named("ender_dragon");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl> ENDER_PEARL = (EntityType) EntityType.kiln$named("ender_pearl");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.boss.enderdragon.EndCrystal> END_CRYSTAL = (EntityType) EntityType.kiln$named("end_crystal");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.illager.Evoker> EVOKER = (EntityType) EntityType.kiln$named("evoker");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.EvokerFangs> EVOKER_FANGS = (EntityType) EntityType.kiln$named("evoker_fangs");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle> EXPERIENCE_BOTTLE = (EntityType) EntityType.kiln$named("experience_bottle");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.ExperienceOrb> EXPERIENCE_ORB = (EntityType) EntityType.kiln$named("experience_orb");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.EyeOfEnder> EYE_OF_ENDER = (EntityType) EntityType.kiln$named("eye_of_ender");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.item.FallingBlockEntity> FALLING_BLOCK = (EntityType) EntityType.kiln$named("falling_block");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball> FIREBALL = (EntityType) EntityType.kiln$named("fireball");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.FireworkRocketEntity> FIREWORK_ROCKET = (EntityType) EntityType.kiln$named("firework_rocket");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.fox.Fox> FOX = (EntityType) EntityType.kiln$named("fox");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.frog.Frog> FROG = (EntityType) EntityType.kiln$named("frog");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartFurnace> FURNACE_MINECART = (EntityType) EntityType.kiln$named("furnace_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Ghast> GHAST = (EntityType) EntityType.kiln$named("ghast");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.happyghast.HappyGhast> HAPPY_GHAST = (EntityType) EntityType.kiln$named("happy_ghast");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.GlowItemFrame> GLOW_ITEM_FRAME = (EntityType) EntityType.kiln$named("glow_item_frame");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.goat.Goat> GOAT = (EntityType) EntityType.kiln$named("goat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Guardian> GUARDIAN = (EntityType) EntityType.kiln$named("guardian");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.hoglin.Hoglin> HOGLIN = (EntityType) EntityType.kiln$named("hoglin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.Horse> HORSE = (EntityType) EntityType.kiln$named("horse");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.zombie.Husk> HUSK = (EntityType) EntityType.kiln$named("husk");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.illager.Illusioner> ILLUSIONER = (EntityType) EntityType.kiln$named("illusioner");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Interaction> INTERACTION = (EntityType) EntityType.kiln$named("interaction");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.golem.IronGolem> IRON_GOLEM = (EntityType) EntityType.kiln$named("iron_golem");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.item.ItemEntity> ITEM = (EntityType) EntityType.kiln$named("item");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Display.ItemDisplay> ITEM_DISPLAY = (EntityType) EntityType.kiln$named("item_display");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.ItemFrame> ITEM_FRAME = (EntityType) EntityType.kiln$named("item_frame");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> JUNGLE_CHEST_BOAT = (EntityType) EntityType.kiln$named("jungle_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.LeashFenceKnotEntity> LEASH_KNOT = (EntityType) EntityType.kiln$named("leash_knot");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.LightningBolt> LIGHTNING_BOLT = (EntityType) EntityType.kiln$named("lightning_bolt");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.Llama> LLAMA = (EntityType) EntityType.kiln$named("llama");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.LlamaSpit> LLAMA_SPIT = (EntityType) EntityType.kiln$named("llama_spit");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.cubemob.MagmaCube> MAGMA_CUBE = (EntityType) EntityType.kiln$named("magma_cube");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> MANGROVE_CHEST_BOAT = (EntityType) EntityType.kiln$named("mangrove_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.Mannequin> MANNEQUIN = (EntityType) EntityType.kiln$named("mannequin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Marker> MARKER = (EntityType) EntityType.kiln$named("marker");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.Minecart> MINECART = (EntityType) EntityType.kiln$named("minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.cow.MushroomCow> MOOSHROOM = (EntityType) EntityType.kiln$named("mooshroom");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.Mule> MULE = (EntityType) EntityType.kiln$named("mule");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.nautilus.Nautilus> NAUTILUS = (EntityType) EntityType.kiln$named("nautilus");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> OAK_CHEST_BOAT = (EntityType) EntityType.kiln$named("oak_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.feline.Ocelot> OCELOT = (EntityType) EntityType.kiln$named("ocelot");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.decoration.painting.Painting> PAINTING = (EntityType) EntityType.kiln$named("painting");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> PALE_OAK_CHEST_BOAT = (EntityType) EntityType.kiln$named("pale_oak_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.panda.Panda> PANDA = (EntityType) EntityType.kiln$named("panda");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.skeleton.Parched> PARCHED = (EntityType) EntityType.kiln$named("parched");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.parrot.Parrot> PARROT = (EntityType) EntityType.kiln$named("parrot");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Phantom> PHANTOM = (EntityType) EntityType.kiln$named("phantom");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.pig.Pig> PIG = (EntityType) EntityType.kiln$named("pig");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.piglin.Piglin> PIGLIN = (EntityType) EntityType.kiln$named("piglin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.piglin.PiglinBrute> PIGLIN_BRUTE = (EntityType) EntityType.kiln$named("piglin_brute");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.illager.Pillager> PILLAGER = (EntityType) EntityType.kiln$named("pillager");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.polarbear.PolarBear> POLAR_BEAR = (EntityType) EntityType.kiln$named("polar_bear");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion> SPLASH_POTION = (EntityType) EntityType.kiln$named("splash_potion");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion> LINGERING_POTION = (EntityType) EntityType.kiln$named("lingering_potion");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.fish.Pufferfish> PUFFERFISH = (EntityType) EntityType.kiln$named("pufferfish");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.rabbit.Rabbit> RABBIT = (EntityType) EntityType.kiln$named("rabbit");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Ravager> RAVAGER = (EntityType) EntityType.kiln$named("ravager");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.fish.Salmon> SALMON = (EntityType) EntityType.kiln$named("salmon");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.sheep.Sheep> SHEEP = (EntityType) EntityType.kiln$named("sheep");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Shulker> SHULKER = (EntityType) EntityType.kiln$named("shulker");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.ShulkerBullet> SHULKER_BULLET = (EntityType) EntityType.kiln$named("shulker_bullet");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Silverfish> SILVERFISH = (EntityType) EntityType.kiln$named("silverfish");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.skeleton.Skeleton> SKELETON = (EntityType) EntityType.kiln$named("skeleton");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.SkeletonHorse> SKELETON_HORSE = (EntityType) EntityType.kiln$named("skeleton_horse");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.cubemob.Slime> SLIME = (EntityType) EntityType.kiln$named("slime");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball> SMALL_FIREBALL = (EntityType) EntityType.kiln$named("small_fireball");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.sniffer.Sniffer> SNIFFER = (EntityType) EntityType.kiln$named("sniffer");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball> SNOWBALL = (EntityType) EntityType.kiln$named("snowball");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.golem.SnowGolem> SNOW_GOLEM = (EntityType) EntityType.kiln$named("snow_golem");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartSpawner> SPAWNER_MINECART = (EntityType) EntityType.kiln$named("spawner_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.arrow.SpectralArrow> SPECTRAL_ARROW = (EntityType) EntityType.kiln$named("spectral_arrow");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.spider.Spider> SPIDER = (EntityType) EntityType.kiln$named("spider");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> SPRUCE_CHEST_BOAT = (EntityType) EntityType.kiln$named("spruce_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.squid.Squid> SQUID = (EntityType) EntityType.kiln$named("squid");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.skeleton.Stray> STRAY = (EntityType) EntityType.kiln$named("stray");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Strider> STRIDER = (EntityType) EntityType.kiln$named("strider");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.cubemob.SulfurCube> SULFUR_CUBE = (EntityType) EntityType.kiln$named("sulfur_cube");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.frog.Tadpole> TADPOLE = (EntityType) EntityType.kiln$named("tadpole");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Display.TextDisplay> TEXT_DISPLAY = (EntityType) EntityType.kiln$named("text_display");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.item.PrimedTnt> TNT = (EntityType) EntityType.kiln$named("tnt");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartTNT> TNT_MINECART = (EntityType) EntityType.kiln$named("tnt_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.TraderLlama> TRADER_LLAMA = (EntityType) EntityType.kiln$named("trader_llama");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.arrow.ThrownTrident> TRIDENT = (EntityType) EntityType.kiln$named("trident");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.fish.TropicalFish> TROPICAL_FISH = (EntityType) EntityType.kiln$named("tropical_fish");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.turtle.Turtle> TURTLE = (EntityType) EntityType.kiln$named("turtle");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Vex> VEX = (EntityType) EntityType.kiln$named("vex");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.npc.villager.Villager> VILLAGER = (EntityType) EntityType.kiln$named("villager");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.illager.Vindicator> VINDICATOR = (EntityType) EntityType.kiln$named("vindicator");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader> WANDERING_TRADER = (EntityType) EntityType.kiln$named("wandering_trader");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.warden.Warden> WARDEN = (EntityType) EntityType.kiln$named("warden");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge> WIND_CHARGE = (EntityType) EntityType.kiln$named("wind_charge");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Witch> WITCH = (EntityType) EntityType.kiln$named("witch");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.boss.wither.WitherBoss> WITHER = (EntityType) EntityType.kiln$named("wither");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.skeleton.WitherSkeleton> WITHER_SKELETON = (EntityType) EntityType.kiln$named("wither_skeleton");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull> WITHER_SKULL = (EntityType) EntityType.kiln$named("wither_skull");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.wolf.Wolf> WOLF = (EntityType) EntityType.kiln$named("wolf");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Zoglin> ZOGLIN = (EntityType) EntityType.kiln$named("zoglin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.zombie.Zombie> ZOMBIE = (EntityType) EntityType.kiln$named("zombie");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.equine.ZombieHorse> ZOMBIE_HORSE = (EntityType) EntityType.kiln$named("zombie_horse");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.nautilus.ZombieNautilus> ZOMBIE_NAUTILUS = (EntityType) EntityType.kiln$named("zombie_nautilus");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.zombie.ZombieVillager> ZOMBIE_VILLAGER = (EntityType) EntityType.kiln$named("zombie_villager");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.zombie.ZombifiedPiglin> ZOMBIFIED_PIGLIN = (EntityType) EntityType.kiln$named("zombified_piglin");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.player.Player> PLAYER = (EntityType) EntityType.kiln$named("player");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.projectile.FishingHook> FISHING_BOBBER = (EntityType) EntityType.kiln$named("fishing_bobber");

    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> ACACIA_BOAT = (EntityType) EntityType.kiln$named("acacia_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.ambient.Bat> BAT = (EntityType) EntityType.kiln$named("bat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> BIRCH_BOAT = (EntityType) EntityType.kiln$named("birch_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.breeze.Breeze> BREEZE = (EntityType) EntityType.kiln$named("breeze");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> CHERRY_BOAT = (EntityType) EntityType.kiln$named("cherry_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartChest> CHEST_MINECART = (EntityType) EntityType.kiln$named("chest_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.creaking.Creaking> CREAKING = (EntityType) EntityType.kiln$named("creaking");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> DARK_OAK_BOAT = (EntityType) EntityType.kiln$named("dark_oak_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.Giant> GIANT = (EntityType) EntityType.kiln$named("giant");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.squid.GlowSquid> GLOW_SQUID = (EntityType) EntityType.kiln$named("glow_squid");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.minecart.MinecartHopper> HOPPER_MINECART = (EntityType) EntityType.kiln$named("hopper_minecart");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> JUNGLE_BOAT = (EntityType) EntityType.kiln$named("jungle_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> MANGROVE_BOAT = (EntityType) EntityType.kiln$named("mangrove_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> OAK_BOAT = (EntityType) EntityType.kiln$named("oak_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Entity> OMINOUS_ITEM_SPAWNER = (EntityType) EntityType.kiln$named("ominous_item_spawner");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> PALE_OAK_BOAT = (EntityType) EntityType.kiln$named("pale_oak_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> POPLAR_BOAT = (EntityType) EntityType.kiln$named("poplar_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> POPLAR_CHEST_BOAT = (EntityType) EntityType.kiln$named("poplar_chest_boat");
    public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.boat.Boat> SPRUCE_BOAT = (EntityType) EntityType.kiln$named("spruce_boat");

    public EntityTypes() {}
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static net.minecraft.world.entity.EntityType.EntityFactory<net.minecraft.world.entity.vehicle.boat.Boat> boatFactory(java.util.function.Supplier<net.minecraft.world.item.Item> p0) { kiln.Missing.called("net.minecraft.world.entity.EntityTypes.boatFactory"); return kiln.Constants.nothing(net.minecraft.world.entity.EntityType.EntityFactory.class); }
    public static net.minecraft.world.entity.EntityType.EntityFactory<net.minecraft.world.entity.vehicle.boat.ChestBoat> chestBoatFactory(java.util.function.Supplier<net.minecraft.world.item.Item> p0) { kiln.Missing.called("net.minecraft.world.entity.EntityTypes.chestBoatFactory"); return kiln.Constants.nothing(net.minecraft.world.entity.EntityType.EntityFactory.class); }
    public static net.minecraft.world.entity.EntityType.EntityFactory<net.minecraft.world.entity.vehicle.boat.Raft> raftFactory(java.util.function.Supplier<net.minecraft.world.item.Item> p0) { kiln.Missing.called("net.minecraft.world.entity.EntityTypes.raftFactory"); return kiln.Constants.nothing(net.minecraft.world.entity.EntityType.EntityFactory.class); }
    public static net.minecraft.world.entity.EntityType.EntityFactory<net.minecraft.world.entity.vehicle.boat.ChestRaft> chestRaftFactory(java.util.function.Supplier<net.minecraft.world.item.Item> p0) { kiln.Missing.called("net.minecraft.world.entity.EntityTypes.chestRaftFactory"); return kiln.Constants.nothing(net.minecraft.world.entity.EntityType.EntityFactory.class); }
    public static <T extends net.minecraft.world.entity.Entity> net.minecraft.world.entity.EntityType<T> register(net.minecraft.resources.ResourceKey<net.minecraft.world.entity.EntityType<?>> p0, net.minecraft.world.entity.EntityType.Builder<T> p1) { kiln.Missing.called("net.minecraft.world.entity.EntityTypes.register"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
