package com.nexus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Squelette corrompu : variante glitch. Ne brûle pas, NE DROP RIEN (ni XP). */
public class GlitchSkeleton extends Skeleton {
    public GlitchSkeleton(EntityType<? extends Skeleton> type, Level level) { super(type, level); }

    @Override public boolean isSunBurnTick() { return false; }

    @Override protected ResourceLocation getDefaultLootTable() { return BuiltInLootTables.EMPTY; }
    @Override public int getExperienceReward() { return 0; }
}
