package com.blackhole;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Holds all the black hole logic.
 *
 * A black hole placed by hand is static ("summoned == false").
 * One created by the summoner item ("summoned == true") travels in a straight line from where it
 * appeared to the spot where the summoner was used, and grows while it does. Position and radius are
 * pure functions of the game time, so the client can draw it smoothly without any extra packets.
 */
public class BlackHoleBlockEntity extends BlockEntity {
	private static final double MAX_SPEED = 1.0;

	private static final BlockParticleOption[] PLANETS = {
			new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState()),
			new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
			new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
			new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHERRACK.defaultBlockState()),
			new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
	};

	private boolean summoned;
	private boolean announced;
	private long appearAt;
	private double sx, sy, sz; // centre where the journey starts
	private double vx, vy, vz; // movement per tick

	public BlackHoleBlockEntity(BlockPos pos, BlockState state) {
		super(BlackHoleMod.BLACK_HOLE_BE, pos, state);
	}

	/** Called right after the block is placed by the summoner item. */
	public void activate(BlockPos target, long appearAtTick) {
		Vec3 start = Vec3.atCenterOf(this.worldPosition);
		Vec3 end = Vec3.atCenterOf(target);
		double d = (double) BlackHoleMod.DURATION_TICKS;
		this.sx = start.x;
		this.sy = start.y;
		this.sz = start.z;
		this.vx = (end.x - start.x) / d;
		this.vy = (end.y - start.y) / d;
		this.vz = (end.z - start.z) / d;
		this.summoned = true;
		this.announced = false;
		this.appearAt = appearAtTick;
		this.setChanged();
	}

	// ------------------------------------------------------------------ shared (client + server)

	public boolean isVisibleAt(double now) {
		return !this.summoned || now >= (double) this.appearAt;
	}

	public Vec3 centerAt(double now) {
		if (!this.summoned) {
			return Vec3.atCenterOf(this.worldPosition);
		}
		double a = Mth.clamp(now - (double) this.appearAt, 0.0, (double) BlackHoleMod.DURATION_TICKS);
		return new Vec3(this.sx + this.vx * a, this.sy + this.vy * a, this.sz + this.vz * a);
	}

	public double progressAt(double now) {
		if (!this.summoned) {
			return 0.0;
		}
		return Mth.clamp((now - (double) this.appearAt) / (double) BlackHoleMod.DURATION_TICKS, 0.0, 1.0);
	}

	public double radiusAt(double now) {
		if (!this.summoned) {
			return BlackHoleMod.STATIC_RADIUS;
		}
		double p = this.progressAt(now);
		// cubic: slow at first, huge near the end of the day
		return BlackHoleMod.START_RADIUS + (BlackHoleMod.END_RADIUS - BlackHoleMod.START_RADIUS) * p * p * p;
	}

	// ------------------------------------------------------------------ saving + syncing

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putBoolean("summoned", this.summoned);
		tag.putBoolean("announced", this.announced);
		tag.putLong("appearAt", this.appearAt);
		tag.putDouble("sx", this.sx);
		tag.putDouble("sy", this.sy);
		tag.putDouble("sz", this.sz);
		tag.putDouble("vx", this.vx);
		tag.putDouble("vy", this.vy);
		tag.putDouble("vz", this.vz);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.summoned = tag.getBoolean("summoned");
		this.announced = tag.getBoolean("announced");
		this.appearAt = tag.getLong("appearAt");
		this.sx = tag.getDouble("sx");
		this.sy = tag.getDouble("sy");
		this.sz = tag.getDouble("sz");
		this.vx = tag.getDouble("vx");
		this.vy = tag.getDouble("vy");
		this.vz = tag.getDouble("vz");
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	private void copyTo(BlackHoleBlockEntity o) {
		o.summoned = this.summoned;
		o.announced = this.announced;
		o.appearAt = this.appearAt;
		o.sx = this.sx;
		o.sy = this.sy;
		o.sz = this.sz;
		o.vx = this.vx;
		o.vy = this.vy;
		o.vz = this.vz;
	}

	// ------------------------------------------------------------------ server logic

	public static void serverTick(Level level, BlockPos pos, BlockState state, BlackHoleBlockEntity be) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		long now = server.getGameTime();
		if (be.summoned && now < be.appearAt) {
			return; // still "in transit" during the cutscene
		}
		if (be.summoned && !be.announced) {
			be.announced = true;
			be.setChanged();
			be.onAppear(server);
		}

		Vec3 c = be.centerAt((double) now);
		double radius = be.radiusAt((double) now);

		// The block itself follows the centre, one block at a time.
		if (be.summoned) {
			BlockPos next = BlockPos.containing(c.x, c.y, c.z);
			if (!next.equals(pos) && server.isInWorldBounds(next)) {
				server.setBlock(next, state, Block.UPDATE_ALL);
				if (server.getBlockEntity(next) instanceof BlackHoleBlockEntity moved) {
					be.copyTo(moved);
					moved.setChanged();
				}
				server.removeBlock(pos, false);
				return;
			}
		}

		pullEntities(server, c, radius);
		if (now % 2L == 0L) {
			spawnDebris(server, c, radius, now);
		}
		if (BlackHoleMod.SWALLOW_TERRAIN && be.summoned) {
			swallow(server, pos, c, radius, be.progressAt((double) now));
		}
	}

	private void onAppear(ServerLevel level) {
		Vec3 c = this.centerAt((double) this.appearAt);
		level.getServer().getPlayerList().broadcastSystemMessage(
				Component.literal("Bir karadelik belirdi... Dünya 1 gün içinde yutulacak.")
						.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
				false);
		level.playSound(null, BlockPos.containing(c.x, c.y, c.z), SoundEvents.WITHER_SPAWN,
				SoundSource.AMBIENT, 200.0F, 0.5F);
		for (ServerPlayer p : level.players()) {
			level.sendParticles(p, ParticleTypes.REVERSE_PORTAL, true, c.x, c.y, c.z, 400, 4.0, 4.0, 4.0, 1.5);
		}
	}

	private static void pullEntities(ServerLevel level, Vec3 c, double radius) {
		double pullRange = Math.min(radius + 100.0, 200.0);
		double gripRange = Math.min(radius + 40.0, pullRange - 20.0); // lifted onto your back and flown into the hole
		double floatRange = radius + 6.0;                             // here you simply float, weightless
		AABB box = new AABB(c.x - pullRange, c.y - pullRange, c.z - pullRange,
				c.x + pullRange, c.y + pullRange, c.z + pullRange);

		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> !ent.isSpectator())) {
			Vec3 mid = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
			Vec3 to = c.subtract(mid);
			double d = to.length();
			if (d < 0.001 || d > pullRange) {
				continue;
			}
			Vec3 dir = to.scale(1.0 / d);
			Vec3 v = e.getDeltaMovement();

			if (d <= floatRange) {
				v = v.scale(0.9).add(0.0, 0.08, 0.0);
				if (d > radius) {
					v = v.add(dir.scale(0.03));
				}
				e.fallDistance = 0.0F;
			} else if (d <= gripRange) {
				double a = 0.025 + 0.06 * (1.0 - (d - floatRange) / (gripRange - floatRange));
				v = v.scale(0.96).add(dir.scale(a)).add(0.0, 0.08, 0.0);
				e.fallDistance = 0.0F;
				markPulled(e);
			} else {
				double a = 0.006 + 0.02 * (1.0 - d / pullRange);
				v = v.add(dir.scale(a));
			}

			double speed = v.length();
			if (speed > MAX_SPEED) {
				v = v.scale(MAX_SPEED / speed);
			}
			e.setDeltaMovement(v);
			if (e instanceof ServerPlayer) {
				e.hurtMarked = true; // send the new motion to the player's client
			}
		}
	}

	private static void markPulled(LivingEntity e) {
		MobEffectInstance current = e.getEffect(BlackHoleMod.PULLED);
		if (current == null || current.getDuration() < 8) {
			e.addEffect(new MobEffectInstance(BlackHoleMod.PULLED, 30, 0, false, false, false));
		}
	}

	/** Clumps of block debris orbiting the hole: the worlds it already swallowed. */
	private static void spawnDebris(ServerLevel level, Vec3 c, double radius, long now) {
		for (int k = 0; k < PLANETS.length; k++) {
			double r = radius * 1.5 + 8.0 + k * (radius * 0.35 + 4.0);
			double ang = now * 1.2 / Math.pow(r, 1.1) + k * 1.37;
			double tilt = (k - 2) * 0.22;
			double x = c.x + Math.cos(ang) * r;
			double z = c.z + Math.sin(ang) * r * Math.cos(tilt);
			double y = c.y + Math.sin(ang) * r * Math.sin(tilt);
			double spread = 0.8 + radius * 0.025 + k * 0.3;
			for (ServerPlayer p : level.players()) {
				if (p.distanceToSqr(x, y, z) < 300.0 * 300.0) {
					level.sendParticles(p, PLANETS[k], true, x, y, z, 16, spread, spread, spread, 0.0);
				}
			}
		}
	}

	/**
	 * Removes blocks inside the growing horizon. Only loaded chunks are touched.
	 * It samples random spots in a shell just inside the horizon and caps how many blocks it may remove
	 * per tick, so the server keeps running smoothly. Once the hole is fully grown it keeps eating the whole ball.
	 */
	private static void swallow(ServerLevel level, BlockPos self, Vec3 c, double radius, double progress) {
		RandomSource rnd = level.random;
		int samples = (int) Math.min(4000.0, 400.0 + radius * 25.0);
		double thickness = Math.max(8.0, radius * 0.15);
		double inner = progress >= 1.0 ? 0.0 : Math.max(0.0, radius - thickness);
		int removed = 0;
		BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
		for (int i = 0; i < samples && removed < BlackHoleMod.SWALLOW_MAX_PER_TICK; i++) {
			double u = rnd.nextDouble() * 2.0 - 1.0;
			double th = rnd.nextDouble() * (Math.PI * 2.0);
			double s = Math.sqrt(1.0 - u * u);
			double rr = inner + rnd.nextDouble() * (radius - inner);
			mp.set(Mth.floor(c.x + s * Math.cos(th) * rr),
					Mth.floor(c.y + u * rr),
					Mth.floor(c.z + s * Math.sin(th) * rr));
			if (mp.equals(self) || !level.isInWorldBounds(mp) || !level.hasChunkAt(mp)) {
				continue;
			}
			if (!level.getBlockState(mp).isAir()) {
				level.setBlock(mp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				removed++;
			}
		}
	}
}
