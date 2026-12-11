package com.blackhole;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Right click: the client plays the cutscene, the server teleports a black hole in the distance
 * (it appears when the cutscene reaches the black hole) and it starts drifting toward you.
 */
public class SummonerItem extends Item {
	public SummonerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.fail(stack);
		}
		player.getCooldowns().addCooldown(this, BlackHoleMod.CUTSCENE_TICKS + 40);

		if (level.isClientSide()) {
			BlackHoleMod.openCutscene.run();
			return InteractionResultHolder.sidedSuccess(stack, true);
		}

		if (level instanceof ServerLevel server) {
			summon(server, player);
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			// Keep the summoner safe and in place while the cutscene plays.
			int ticks = BlackHoleMod.CUTSCENE_TICKS + 40;
			player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 4, false, false, false));
			player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false, false));
		}
		return InteractionResultHolder.sidedSuccess(stack, false);
	}

	private static void summon(ServerLevel level, Player player) {
		BlockPos target = player.blockPosition();
		double angle = level.random.nextDouble() * (Math.PI * 2.0);
		int x = target.getX() + (int) Math.round(Math.cos(angle) * BlackHoleMod.SPAWN_DISTANCE);
		int z = target.getZ() + (int) Math.round(Math.sin(angle) * BlackHoleMod.SPAWN_DISTANCE);
		int y = Mth.clamp(target.getY() + 25, level.getMinBuildHeight() + 16, level.getMaxBuildHeight() - 16);
		BlockPos spawn = new BlockPos(x, y, z);

		level.setBlock(spawn, BlackHoleMod.BLACK_HOLE.defaultBlockState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(spawn) instanceof BlackHoleBlockEntity hole) {
			hole.activate(target, level.getGameTime() + BlackHoleMod.APPEAR_DELAY_TICKS);
		}
	}
}
