package ru.duckcoder.desiredseries.desiredtweaks.audio;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;

public final class DeafnessFilterService {

    private static int filterId = -1;
    private static int lastAmplifier = -1;
    private static boolean wasActive = false;

    public static void onSoundEngineReload() {
        filterId = -1;
        wasActive = false;
        lastAmplifier = -1;
    }

    private static boolean ensureFilterExists() {
        if (!AL.getCapabilities().ALC_EXT_EFX) {
            return false;
        }
        if (filterId == -1) {
            filterId = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(filterId, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            EXTEfx.alFilterf(filterId, EXTEfx.AL_LOWPASS_GAIN, 1.0f);
        }
        return true;
    }

    public static void applyFilter(Channel channel, float gainHF) {
        if (!ensureFilterExists())
            return;
        EXTEfx.alFilterf(filterId, EXTEfx.AL_LOWPASS_GAINHF, gainHF);
        AL10.alSourcei(channel.source, EXTEfx.AL_DIRECT_FILTER, filterId);
    }

    public static void removeFilter(Channel channel) {
        AL10.alSourcei(channel.source, EXTEfx.AL_DIRECT_FILTER, 0);
    }

    public static void onPlaySound(Channel channel) {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return;

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        if (effect != null) {
            float gainHF = effect.getAmplifier() > 0
                    ? DTServerConfig.DEAFNESS_FILTER_II.get().floatValue()
                    : DTServerConfig.DEAFNESS_FILTER_I.get().floatValue();
            applyFilter(channel, gainHF);
        }
    }

    public static void updateAllChannels() {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return;

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        boolean isActive = effect != null;
        int amp = isActive ? effect.getAmplifier() : -1;

        if (isActive == wasActive && amp == lastAmplifier)
            return;

        wasActive = isActive;
        lastAmplifier = amp;

        float gainHF = isActive
                ? (amp > 0 ? DTServerConfig.DEAFNESS_FILTER_II.get().floatValue()
                        : DTServerConfig.DEAFNESS_FILTER_I.get().floatValue())
                : 1.0f;

        var engine = Minecraft.getInstance().getSoundManager().soundEngine;
        for (var handle : engine.instanceToChannel.values()) {
            handle.execute(channel -> {
                if (isActive) {
                    applyFilter(channel, gainHF);
                } else {
                    removeFilter(channel);
                }
            });
        }
    }
}
