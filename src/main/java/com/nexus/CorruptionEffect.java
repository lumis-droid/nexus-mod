package com.nexus;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Effet « Corruption » : marque les cœurs comme corrompus (visuel) + bug d'écran. Ne retire pas de cœur. */
public class CorruptionEffect extends MobEffect {
    public CorruptionEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A1FA2);
    }

    @Override public boolean isDurationEffectTick(int duration, int amplifier) { return false; }
}
