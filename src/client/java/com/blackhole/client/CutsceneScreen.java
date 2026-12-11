package com.blackhole.client;

import com.blackhole.BlackHoleMod;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The summoning cutscene: a flight through space, past stars and planets, all the way to TON 618.
 * Pure 2D drawing, so it needs no camera tricks. Press ESC to skip it (the black hole still arrives).
 */
public class CutsceneScreen extends Screen {
	private static final ResourceLocation HOLE = BlackHoleMod.id("textures/entity/accretion_gui.png");
	private static final int STARS = 260;

	private record Planet(float t0, float dx, float dy, float size, int r, int g, int b) {
	}

	private static final Planet[] PLANETS = {
			new Planet(1.0F, -0.80F, -0.30F, 60.0F, 90, 150, 255),
			new Planet(2.2F, 0.90F, 0.25F, 90.0F, 230, 170, 100),
			new Planet(3.4F, -0.60F, 0.55F, 45.0F, 180, 90, 70),
			new Planet(4.6F, 0.70F, -0.50F, 110.0F, 120, 200, 140),
			new Planet(5.8F, -0.90F, 0.10F, 140.0F, 240, 210, 160),
			new Planet(7.0F, 0.50F, 0.60F, 70.0F, 140, 140, 175),
			new Planet(8.0F, -0.30F, -0.70F, 55.0F, 200, 120, 200),
	};

	private final float[] sx = new float[STARS];
	private final float[] sy = new float[STARS];
	private final float[] sz = new float[STARS];
	private final long startMs = Util.getMillis();
	private final float total = BlackHoleMod.CUTSCENE_TICKS / 20.0F;
	private boolean soundStarted;

	public CutsceneScreen() {
		super(Component.empty());
		RandomSource rnd = RandomSource.create(618L);
		for (int i = 0; i < STARS; i++) {
			this.sx[i] = rnd.nextFloat() * 2.0F - 1.0F;
			this.sy[i] = rnd.nextFloat() * 2.0F - 1.0F;
			this.sz[i] = rnd.nextFloat();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		if (!this.soundStarted) {
			this.soundStarted = true;
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(BlackHoleMod.THEME, 1.0F, 1.0F));
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		float t = (Util.getMillis() - this.startMs) / 1000.0F;
		if (t >= this.total) {
			this.onClose();
			return;
		}
		int w = this.width;
		int h = this.height;
		int cx = w / 2;
		int cy = h / 2;

		g.fill(0, 0, w, h, 0xFF000000);
		drawStars(g, t, w, h, cx, cy);
		drawPlanets(g, t, w, h, cx, cy);
		drawHole(g, t, w, h, cx, cy);
		drawText(g, t, w, h, cx);

		// fade in at the start, fade out at the end
		float fade = 0.0F;
		if (t < 1.0F) {
			fade = 1.0F - t;
		} else if (t > this.total - 1.5F) {
			fade = (t - (this.total - 1.5F)) / 1.5F;
		}
		if (fade > 0.0F) {
			int a = Mth.clamp((int) (fade * 255.0F), 0, 255);
			g.fill(0, 0, w, h, a << 24);
		}
	}

	private void drawStars(GuiGraphics g, float t, int w, int h, int cx, int cy) {
		float travel = 0.04F * t + 0.014F * t * t;
		float scale = Math.min(w, h) * 0.09F;
		for (int i = 0; i < STARS; i++) {
			float z = this.sz[i] - travel;
			z -= (float) Math.floor(z);
			if (z < 0.02F) {
				continue;
			}
			float px = cx + this.sx[i] / z * scale;
			float py = cy + this.sy[i] / z * scale;
			float z2 = Math.min(1.0F, z + 0.015F + 0.01F * t);
			float qx = cx + this.sx[i] / z2 * scale;
			float qy = cy + this.sy[i] / z2 * scale;
			if (px < 0 || px >= w || py < 0 || py >= h) {
				continue;
			}
			int a = Mth.clamp((int) (255.0F * (1.0F - z)), 40, 255);
			int col = (a << 24) | 0xFFFFFF;
			int size = z < 0.3F ? 2 : 1;
			for (int s = 0; s <= 4; s++) {
				float f = s / 4.0F;
				int x = (int) Mth.lerp(f, qx, px);
				int y = (int) Mth.lerp(f, qy, py);
				g.fill(x, y, x + size, y + size, col);
			}
		}
	}

	private void drawPlanets(GuiGraphics g, float t, int w, int h, int cx, int cy) {
		for (Planet p : PLANETS) {
			float u = (t - p.t0()) / 4.5F;
			if (u <= 0.0F || u >= 1.0F) {
				continue;
			}
			float e = u * u;
			int r = (int) (p.size() * (0.1F + e * 1.6F));
			int x = (int) (cx + p.dx() * e * w * 0.9F);
			int y = (int) (cy + p.dy() * e * h * 0.9F);
			float dim = 1.0F - Math.max(0.0F, (u - 0.8F)) * 3.0F; // fade just before it leaves
			drawDisc(g, x, y, r, p.r(), p.g(), p.b(), dim);
		}
	}

	private static void drawDisc(GuiGraphics g, int cx, int cy, int r, int cr, int cg, int cb, float dim) {
		if (r < 1) {
			return;
		}
		for (int dy = -r; dy <= r; dy++) {
			int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
			float shade = (1.15F - 0.75F * ((dy + r) / (2.0F * r))) * dim; // lit from above
			int col = 0xFF000000
					| (Mth.clamp((int) (cr * shade), 0, 255) << 16)
					| (Mth.clamp((int) (cg * shade), 0, 255) << 8)
					| Mth.clamp((int) (cb * shade), 0, 255);
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, col);
		}
	}

	private void drawHole(GuiGraphics g, float t, int w, int h, int cx, int cy) {
		float bu = Mth.clamp((t - 8.5F) / 6.5F, 0.0F, 1.0F);
		if (bu <= 0.0F) {
			return;
		}
		float eased = bu * bu * (3.0F - 2.0F * bu);
		int size = (int) (Math.min(w, h) * 1.15F * eased);
		if (size < 4) {
			return;
		}
		g.blit(HOLE, cx - size / 2, cy - size / 2, size, size, 0.0F, 0.0F, 1024, 1024, 1024, 1024);
	}

	private void drawText(GuiGraphics g, float t, int w, int h, int cx) {
		String line;
		if (t < 3.5F) {
			line = "Evrenin kıyısına doğru yolculuk başlıyor...";
		} else if (t < 7.0F) {
			line = "Yıldızlar ve gezegenler geride kalıyor...";
		} else if (t < 10.5F) {
			line = "Işık bile geri dönemiyor...";
		} else {
			line = "Bir ışınlanma kapısı açılıyor...";
		}
		g.drawCenteredString(this.font, line, cx, h - 40, 0xFFE0E0E0);

		if (t >= 9.5F) {
			g.pose().pushPose();
			g.pose().scale(4.0F, 4.0F, 1.0F);
			g.drawCenteredString(this.font, "TON 618", cx / 4, 24 / 4, 0xFFFFD9A0);
			g.pose().popPose();
			g.drawCenteredString(this.font, "Bilinen en büyük kara deliklerden biri", cx, 24 + 36, 0xFFBBBBBB);
		}
	}
}
