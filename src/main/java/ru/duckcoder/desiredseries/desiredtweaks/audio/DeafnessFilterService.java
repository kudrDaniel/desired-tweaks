package ru.duckcoder.desiredseries.desiredtweaks.audio;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALCapabilities;
import org.lwjgl.openal.EXTEfx;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;

public final class DeafnessFilterService {
    private static int filterId = 0;
    private static int lastAmplifier = -1;
    private static boolean wasActive = false;

    private DeafnessFilterService() {}

    private static boolean isEfxSupported() {
        ALCapabilities caps = AL.getCapabilities();
        return caps != null && caps.ALC_EXT_EFX;
    }

    private static boolean ensureFilterExists() {
        if (!isEfxSupported()) {
            return false;
        }
        if (filterId <= 0) {
            filterId = EXTEfx.alGenFilters();
            if (filterId <= 0) {
                return false;
            }
            EXTEfx.alFilteri(filterId, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            EXTEfx.alFilterf(filterId, EXTEfx.AL_LOWPASS_GAIN, 1.0f);
        }
        return true;
    }

    private static float getGainHF(int amplifier) {
        return amplifier > 0
                ? DTServerConfig.DEAFNESS_FILTER_II.get().floatValue()
                : DTServerConfig.DEAFNESS_FILTER_I.get().floatValue();
    }

    private static void setFilterGainHF(float gainHF) {
        if (ensureFilterExists()) {
            EXTEfx.alFilterf(filterId, EXTEfx.AL_LOWPASS_GAINHF, gainHF);
        }
    }

    private static void attachFilter(Channel channel) {
        if (filterId > 0 && isEfxSupported()) {
            AL10.alSourcei(channel.source, EXTEfx.AL_DIRECT_FILTER, filterId);
        }
    }

    public static void applyFilter(Channel channel, float gainHF) {
        if (!ensureFilterExists()) {
            return;
        }
        EXTEfx.alFilterf(filterId, EXTEfx.AL_LOWPASS_GAINHF, gainHF);
        AL10.alSourcei(channel.source, EXTEfx.AL_DIRECT_FILTER, filterId);
    }

    public static void removeFilter(Channel channel) {
        if (isEfxSupported()) {
            AL10.alSourcei(channel.source, EXTEfx.AL_DIRECT_FILTER, 0);
        }
    }

    public static void onPlaySound(Channel channel) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        if (effect != null) {
            applyFilter(channel, getGainHF(effect.getAmplifier()));
        }
    }

    public static void updateAllChannels() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            wasActive = false;
            lastAmplifier = -1;
            return;
        }

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        int amp = effect != null ? effect.getAmplifier() : -1;
        boolean isActive = amp >= 0;

        if (isActive == wasActive && amp == lastAmplifier) {
            return;
        }

        wasActive = isActive;
        lastAmplifier = amp;

        if (isActive) {
            setFilterGainHF(getGainHF(amp));
        }

        var engine = Minecraft.getInstance().getSoundManager().soundEngine;
        for (var handle : engine.instanceToChannel.values()) {
            handle.execute(channel -> {
                if (isActive) {
                    attachFilter(channel);
                } else {
                    removeFilter(channel);
                }
            });
        }
    }

    public static void cleanup() {
        if (filterId > 0 && isEfxSupported()) {
            EXTEfx.alDeleteFilters(filterId);
        }
        filterId = 0;
        wasActive = false;
        lastAmplifier = -1;
    }

    public static void onSoundEngineReload() {
        filterId = 0;
        wasActive = false;
        lastAmplifier = -1;
    }
}
