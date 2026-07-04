package com.nexus;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Le palier Ardent : au-dessus du diamant (durabilité, vitesse, dégâts, enchantabilité),
 *  se répare au Lingot ardent. Diamant : 1561 / 8.0 / +3 / ench 10. */
public class ArdentTier implements Tier {
    public static final ArdentTier INSTANCE = new ArdentTier();
    private ArdentTier() {}

    @Override public int getUses() { return 1900; }
    @Override public float getSpeed() { return 9.5f; }
    @Override public float getAttackDamageBonus() { return 4f; }
    @Override public int getLevel() { return 4; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(NexusMod.LINGOT_ARDENT.get()); }
}
