package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Épuisette à Microbes : clic droit sur un Microbe pour le capturer (ajouté au Carnet). */
public class EpuisetteItem extends Item {
    public EpuisetteItem(Properties p) { super(p); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Microbe m)) return InteractionResult.PASS;
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            ItemStack jar = ItemStack.EMPTY;
            var inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(NexusMod.POT_MICROPS_ITEM.get()) && PotMicropsItem.hasSpace(s)) { jar = s; break; }
            }
            if (jar.isEmpty()) {
                sp.displayClientMessage(Component.literal("§eIl te faut un §fPot en verre à Microps §eavec de la place.").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            int gene = m.getGenome();
            int c = Genome.color(gene);
            boolean shiny = Genome.shiny(gene);
            PotMicropsItem.addSnap(jar, MicropSnapshot.capture(m));
            MicrobeData.add(sp, gene);
            Objectifs.inc(sp, "cap", 1);
            if (Genome.pattern(gene) != 0) Objectifs.inc(sp, "cap_motif", 1);
            if (shiny) Objectifs.inc(sp, "cap_shiny", 1);
            switch (Genome.species(gene)) {
                case 1 -> Objectifs.inc(sp, "cap_otarie", 1);
                case 2 -> Objectifs.inc(sp, "cap_luciole", 1);
                case 3 -> Objectifs.inc(sp, "cap_caillou", 1);
            }
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(shiny ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + 0.2, m.getZ(), shiny ? 14 : 8, 0.2, 0.2, 0.2, shiny ? 0.04 : 0.0);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BUCKET_FILL_FISH, SoundSource.PLAYERS, 0.8f, 1.6f);
            int n = PotMicropsItem.getMicrops(jar).size();
            sp.displayClientMessage(Component.literal("§a✦ Microp §f" + MicrobeData.NAMES[c] + (shiny ? " §e✦Shiny§a" : "") + " §arangé dans le pot (" + n + "/" + PotMicropsBlockEntity.CAP + ").").withStyle(ChatFormatting.GREEN), true);
            if (MicrobeData.tryClaimComplete(sp)) {
                ItemStack egg = OeufMicropItem.make(Genome.pack(sp.getRandom().nextInt(5), true, 0, 0, 3, 0));
                if (!sp.getInventory().add(egg)) sp.drop(egg, false);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.4, 0.6, 0.4, 0.1);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
                sp.sendSystemMessage(Component.literal("§6✦ Carnet complété ! §eLes 8 Microps sont découverts (Otarie, Luciole et Caillou inclus)."));
                sp.sendSystemMessage(Component.literal("§7Récompense : §fun Œuf de Microp §e✦ Shiny§7 !"));
            }
            m.discard();
            stack.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.epuisette_microbes").withStyle(ChatFormatting.GRAY));
    }
}
