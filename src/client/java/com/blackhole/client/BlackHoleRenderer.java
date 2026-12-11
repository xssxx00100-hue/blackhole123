package com.blackhole.client;

import com.blackhole.BlackHoleBlockEntity;
import com.blackhole.BlackHoleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the black hole: a pitch black sphere plus a camera-facing, additively blended glow
 * (bright photon ring, lensed hump and the flat accretion disk).
 */
public class BlackHoleRenderer implements BlockEntityRenderer<BlackHoleBlockEntity> {
	private static final ResourceLocation BLACK = BlackHoleMod.id("textures/block/black_hole.png");
	private static final ResourceLocation GLOW = BlackHoleMod.id("textures/entity/accretion.png");
	private static final int LAT = 20;
	private static final int LON = 32;

	public BlackHoleRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(BlackHoleBlockEntity be, float partialTick, PoseStack poseStack,
			MultiBufferSource buffers, int packedLight, int packedOverlay) {
		Level level = be.getLevel();
		if (level == null) {
			return;
		}
		double now = (double) level.getGameTime() + (double) partialTick;
		if (!be.isVisibleAt(now)) {
			return;
		}

		BlockPos bp = be.getBlockPos();
		Vec3 origin = new Vec3(bp.getX(), bp.getY(), bp.getZ());
		Vec3 c = be.centerAt(now).subtract(origin);
		double radius = be.radiusAt(now);
		Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(origin);
		Vec3 toCam = cam.subtract(c);
		double dist = toCam.length();
		if (dist < radius * 1.02) {
			return; // the camera is inside the hole: show the world instead of a black screen
		}

		PoseStack.Pose pose = poseStack.last();

		// 1) the black shadow
		VertexConsumer black = buffers.getBuffer(RenderType.entityCutoutNoCull(BLACK));
		drawSphere(black, pose, c, (float) radius);

		// 2) the glow, a billboard in front of the sphere (additive, so black = invisible)
		Vec3 n = toCam.scale(1.0 / dist);
		double off = Math.min(radius, dist * 0.4);
		double planeDist = dist - off;
		double half = 3.0 * radius * (planeDist / dist); // keeps the ring the same apparent size as the sphere
		Vec3 right = new Vec3(0.0, 1.0, 0.0).cross(n);
		if (right.lengthSqr() < 1.0E-6) {
			right = new Vec3(1.0, 0.0, 0.0);
		}
		right = right.normalize();
		Vec3 up = n.cross(right).normalize();
		Vec3 p = c.add(n.scale(off));

		Vec3 tl = p.subtract(right.scale(half)).add(up.scale(half));
		Vec3 tr = p.add(right.scale(half)).add(up.scale(half));
		Vec3 br = p.add(right.scale(half)).subtract(up.scale(half));
		Vec3 bl = p.subtract(right.scale(half)).subtract(up.scale(half));

		VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
		// both windings, so it is visible whatever the culling state is
		vertex(glow, pose, tl, 0.0F, 0.0F, n);
		vertex(glow, pose, tr, 1.0F, 0.0F, n);
		vertex(glow, pose, br, 1.0F, 1.0F, n);
		vertex(glow, pose, bl, 0.0F, 1.0F, n);
		vertex(glow, pose, bl, 0.0F, 1.0F, n);
		vertex(glow, pose, br, 1.0F, 1.0F, n);
		vertex(glow, pose, tr, 1.0F, 0.0F, n);
		vertex(glow, pose, tl, 0.0F, 0.0F, n);
	}

	private static void drawSphere(VertexConsumer vc, PoseStack.Pose pose, Vec3 c, float r) {
		for (int i = 0; i < LAT; i++) {
			double la0 = Math.PI * i / LAT - Math.PI / 2.0;
			double la1 = Math.PI * (i + 1) / LAT - Math.PI / 2.0;
			for (int j = 0; j < LON; j++) {
				double lo0 = 2.0 * Math.PI * j / LON;
				double lo1 = 2.0 * Math.PI * (j + 1) / LON;
				spherePoint(vc, pose, c, r, la0, lo0);
				spherePoint(vc, pose, c, r, la1, lo0);
				spherePoint(vc, pose, c, r, la1, lo1);
				spherePoint(vc, pose, c, r, la0, lo1);
			}
		}
	}

	private static void spherePoint(VertexConsumer vc, PoseStack.Pose pose, Vec3 c, float r, double lat, double lon) {
		double cl = Math.cos(lat);
		double x = cl * Math.cos(lon);
		double y = Math.sin(lat);
		double z = cl * Math.sin(lon);
		vc.addVertex(pose.pose(), (float) (c.x + x * r), (float) (c.y + y * r), (float) (c.z + z * r))
				.setColor(255, 255, 255, 255)
				.setUv(0.0F, 0.0F)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT)
				.setNormal((float) x, (float) y, (float) z);
	}

	private static void vertex(VertexConsumer vc, PoseStack.Pose pose, Vec3 pos, float u, float v, Vec3 n) {
		vc.addVertex(pose.pose(), (float) pos.x, (float) pos.y, (float) pos.z)
				.setColor(255, 255, 255, 255)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT)
				.setNormal((float) n.x, (float) n.y, (float) n.z);
	}

	@Override
	public boolean shouldRenderOffScreen(BlackHoleBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 1024;
	}
}
