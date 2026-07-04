package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** L'urne « avale » les bulletins remplis qu'on jette dessus : c'est LE geste du vote. */
public class UrneVoteBlockEntity extends BlockEntity {
    public UrneVoteBlockEntity(BlockPos pos, BlockState state) { super(NexusMod.URNE_BE.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, UrneVoteBlockEntity be) {
        if (level.getGameTime() % 10 != 0 || !(level instanceof ServerLevel sl)) return;
        for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.2, 0.8, 0.2))) {
            ItemStack st = ie.getItem();
            if (!st.is(NexusMod.BULLETIN.get())) continue;
            CompoundTag t = st.getTag();
            NexusElectionData d = NexusElectionData.get(sl.getServer());
            ServerPlayer voteur = t != null && t.hasUUID("Voter") ? sl.getServer().getPlayerList().getPlayer(t.getUUID("Voter")) : null;

            if (!d.open) { rejeter(sl, pos, ie, voteur, "§cL'élection est fermée."); continue; }
            if (t == null || t.getInt("Election") != d.electionId) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, ie.getX(), ie.getY() + 0.2, ie.getZ(), 6, 0.1, 0.1, 0.1, 0.01);
                if (voteur != null) voteur.displayClientMessage(Component.literal("§7Bulletin périmé — reprends-en un à l'Urne.").withStyle(ChatFormatting.GRAY), true);
                ie.discard();
                continue;
            }
            if (!t.contains("Cand")) { rejeter(sl, pos, ie, voteur, "§eBulletin blanc ! Clic droit dessus pour choisir ton candidat."); continue; }
            java.util.UUID cand = t.getUUID("Cand");
            if (!d.candidates.containsKey(cand)) { rejeter(sl, pos, ie, voteur, "§cCe candidat s'est retiré… choisis-en un autre."); continue; }
            java.util.UUID voterId = t.getUUID("Voter");
            if (cand.equals(voterId)) { rejeter(sl, pos, ie, voteur, "§cOn ne vote pas pour soi-même !"); continue; }

            d.votes.put(voterId, cand);
            d.setDirty();
            ie.discard();
            sl.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 1.5f);
            sl.playSound(null, pos, SoundEvents.VILLAGER_YES, SoundSource.BLOCKS, 0.7f, 1.1f);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.2, 0.15, 0.2, 0.03);
            String nom = t.getString("VoterName");
            NexusElection.broadcast(sl.getServer(), Component.literal("🗳 ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(nom.isEmpty() ? "Quelqu'un" : nom).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" a voté !  §7(" + d.votes.size() + " bulletins dans l'urne)").withStyle(ChatFormatting.GOLD)));
            if (voteur != null)
                voteur.displayClientMessage(Component.literal("§a✔ Ton vote pour §f" + t.getString("CandName") + "§a est dans l'urne. §7(revoter = reprendre un bulletin)"), true);
        }
    }

    /** Bulletin refusé : il rebondit hors de l'urne avec un message. */
    private static void rejeter(ServerLevel sl, BlockPos pos, ItemEntity ie, ServerPlayer voteur, String raison) {
        ie.setDeltaMovement((sl.random.nextDouble() - 0.5) * 0.35, 0.32, (sl.random.nextDouble() - 0.5) * 0.35);
        ie.setPos(pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5);
        sl.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.7f, 1.0f);
        if (voteur != null) voteur.displayClientMessage(Component.literal(raison), true);
    }
}
