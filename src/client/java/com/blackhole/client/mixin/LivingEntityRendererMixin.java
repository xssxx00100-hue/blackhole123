package com.blackhole.client.mixin;

import com.blackhole.BlackHoleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While a black hole is pulling something in (the "pulled" effect), it flies on its back,
 * head first, instead of being stretched like spaghetti.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "setupRotations", at = @At("TAIL"))
	private void blackhole$flyOnBack(LivingEntity entity, PoseStack poseStack, float ageInTicks, float bodyYaw,
			float partialTick, float scale, CallbackInfo ci) {
		if (entity.hasEffect(BlackHoleMod.PULLED)) {
			float h = entity.getBbHeight();
			poseStack.translate(0.0F, h * 0.5F, h * 0.5F);
			poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
		}
	}
}
