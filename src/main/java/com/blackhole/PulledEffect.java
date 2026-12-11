package com.blackhole;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Invisible marker effect: the client turns anything that has it onto its back while it flies into the hole. */
public class PulledEffect extends MobEffect {
	public PulledEffect() {
		super(MobEffectCategory.NEUTRAL, 0x1A0A00);
	}
}
