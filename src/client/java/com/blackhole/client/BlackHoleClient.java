package com.blackhole.client;

import com.blackhole.BlackHoleMod;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class BlackHoleClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// 'register' is made accessible by blackhole.accesswidener, so Fabric API is not needed.
		BlockEntityRenderers.register(BlackHoleMod.BLACK_HOLE_BE, BlackHoleRenderer::new);
		BlackHoleMod.openCutscene = () -> Minecraft.getInstance().setScreen(new CutsceneScreen());
	}
}
