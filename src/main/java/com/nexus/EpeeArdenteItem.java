package com.nexus;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Épée assemblée d'une Lame ardente et d'un bâton : palier Ardent (au-dessus du diamant),
 *  elle enflamme tout ce qu'elle frappe. */
public class EpeeArdenteItem extends SwordItem {
    public EpeeArdenteItem() {
        super(ArdentTier.INSTANCE, 3, -2.4f, new net.minecraft.world.item.Item.Properties()
                .rarity(net.minecraft.world.item.Rarity.RARE));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity cible, LivingEntity porteur) {
        cible.setSecondsOnFire(4);
        return super.hurtEnemy(stack, cible, porteur);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§6La lame garde la chaleur de la coulée."));
        tip.add(Component.literal("§7Enflamme ce qu'elle frappe (4 s)."));
        tip.add(Component.literal("§8Palier Ardent : surpasse le diamant · se répare au Lingot ardent."));
    }
}
