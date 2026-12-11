package com.blackhole;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Black Hole (Fabric 1.21.1). Needs only Fabric Loader, no Fabric API.
 *
 * Everything you may want to tweak is in the "tuning" block below.
 */
public class BlackHoleMod implements ModInitializer {
	public static final String MODID = "blackhole";

	// ------------------------------------------------------------------ tuning
	/** Length of the cutscene in ticks (20 ticks = 1 second). */
	public static final int CUTSCENE_TICKS = 340;
	/** The black hole teleports in this many ticks after the summoner is used (near the end of the cutscene). */
	public static final int APPEAR_DELAY_TICKS = CUTSCENE_TICKS - 40;
	/** How long the black hole needs to reach you and swallow the world. 24000 = 1 Minecraft day (20 real minutes). */
	public static final long DURATION_TICKS = 24000L;
	/** Radius (blocks) of the summoned black hole when it appears and when it has finished growing. */
	public static final double START_RADIUS = 3.0;
	public static final double END_RADIUS = 160.0;
	/** Radius of a black hole placed by hand (it never moves or eats anything). */
	public static final double STATIC_RADIUS = 4.0;
	/** How far away (blocks) the black hole is teleported in. */
	public static final int SPAWN_DISTANCE = 110;
	/** Set to false and the black hole only pulls and looks scary, but never removes blocks. */
	public static final boolean SWALLOW_TERRAIN = true;
	/** Most blocks the hole may remove in one tick. Higher = eats faster but can lag the server. */
	public static final int SWALLOW_MAX_PER_TICK = 700;
	// -------------------------------------------------------------------------

	/** Set by the client at startup; opens the cutscene screen. Does nothing on a dedicated server. */
	public static Runnable openCutscene = () -> {};

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}

	public static final BlackHoleBlock BLACK_HOLE = Registry.register(BuiltInRegistries.BLOCK, id("black_hole"),
			new BlackHoleBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(-1.0F, 3600000.0F)
					.noOcclusion()
					.isSuffocating((state, level, pos) -> false)
					.isViewBlocking((state, level, pos) -> false)));

	public static final Item BLACK_HOLE_ITEM = Registry.register(BuiltInRegistries.ITEM, id("black_hole"),
			new BlockItem(BLACK_HOLE, new Item.Properties().rarity(Rarity.EPIC)));

	public static final SummonerItem SUMMONER = Registry.register(BuiltInRegistries.ITEM, id("black_hole_summoner"),
			new SummonerItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

	public static final BlockEntityType<BlackHoleBlockEntity> BLACK_HOLE_BE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, id("black_hole"),
			BlockEntityType.Builder.of(BlackHoleBlockEntity::new, BLACK_HOLE).build(null));

	public static final SoundEvent THEME = Registry.register(BuiltInRegistries.SOUND_EVENT, id("wither_storm_theme"),
			SoundEvent.createVariableRangeEvent(id("wither_storm_theme")));

	public static final Holder<MobEffect> PULLED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
			id("pulled"), new PulledEffect());

	@Override
	public void onInitialize() {
		// All registration happens in the static fields above, which are initialised when this class loads.
	}
}
