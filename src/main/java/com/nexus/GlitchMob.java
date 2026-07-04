package com.nexus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Mob « Glitch » : créature de corruption (modèle zombie). Ne brûle pas, ne se noie pas, NE DROP RIEN (ni XP). */
public class GlitchMob extends Zombie {
    public GlitchMob(EntityType<? extends Zombie> type, Level level) { super(type, level); }

    @Override protected boolean isSunSensitive() { return false; }
    @Override protected boolean convertsInWater() { return false; }

    @Override protected ResourceLocation getDefaultLootTable() { return BuiltInLootTables.EMPTY; }
    @Override public int getExperienceReward() { return 0; }
}
