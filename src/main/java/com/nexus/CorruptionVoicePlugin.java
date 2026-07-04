package com.nexus;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Bug audio : déforme la voix (Simple Voice Chat) des joueurs proches d'une corruption. */
@ForgeVoicechatPlugin
public class CorruptionVoicePlugin implements VoicechatPlugin {
    private static final int RANGE = 5;

    @Override public String getPluginId() { return NexusMod.MODID; }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMic);
    }

    private void onMic(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null || sender.getPlayer() == null) return;
        if (!(sender.getPlayer().getPlayer() instanceof ServerPlayer sp)) return;
        if (!nearCorruption(sp)) return;

        MicrophonePacket packet = event.getPacket();
        byte[] opus = packet.getOpusEncodedData();
        if (opus == null || opus.length == 0) return;

        VoicechatServerApi api = event.getVoicechat();
        OpusDecoder decoder = api.createDecoder();
        OpusEncoder encoder = api.createEncoder();
        try {
            short[] pcm = decoder.decode(opus);
            if (pcm == null || pcm.length == 0) return;
            glitch(pcm);
            packet.setOpusEncodedData(encoder.encode(pcm));
        } catch (Exception ignored) {
        } finally {
            decoder.close();
            encoder.close();
        }
    }

    private static final java.util.Random R = new java.util.Random();

    /** Voix "qui se perd / bugue" : légère distorsion + glitchs intermittents (saccades, décrochages, warble). */
    private static void glitch(short[] pcm) {
        for (int i = 0; i < pcm.length; i++)
            pcm[i] = (short) (Math.tanh(pcm[i] * 1.8 / 32767.0) * 32767.0);

        int mode = R.nextInt(100);
        if (mode < 24) {
            int chunk = 60 + R.nextInt(140);
            for (int i = chunk; i < pcm.length; i++) pcm[i] = pcm[i % chunk];
        } else if (mode < 44) {
            int start = R.nextInt(Math.max(1, pcm.length - 220));
            int len = 120 + R.nextInt(220);
            for (int j = 0; j < len && start + j < pcm.length; j++) {
                double f = Math.abs((double) j / len - 0.5) * 2.0;
                pcm[start + j] = (short) (pcm[start + j] * f);
            }
        } else if (mode < 60) {
            int step = 2 + R.nextInt(3);
            short hold = 0;
            for (int i = 0; i < pcm.length; i++) { if (i % step == 0) hold = pcm[i]; pcm[i] = hold; }
        } else if (mode < 70) {
            for (int i = 0; i < pcm.length; i++) pcm[i] = (short) ((pcm[i] >> 6) << 6);
        }
    }

    private static boolean nearCorruption(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return false;
        NexusSavedData d = NexusSavedData.get(sl);
        if (d.corrupted.isEmpty() && d.corruptionSources.isEmpty()) return false;
        BlockPos p = sp.blockPosition();
        for (long key : d.corrupted.keySet()) if (within(BlockPos.of(key), p)) return true;
        for (long key : d.corruptionSources) if (within(BlockPos.of(key), p)) return true;
        return false;
    }
    private static boolean within(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= RANGE && Math.abs(a.getY() - b.getY()) <= RANGE && Math.abs(a.getZ() - b.getZ()) <= RANGE;
    }
}
