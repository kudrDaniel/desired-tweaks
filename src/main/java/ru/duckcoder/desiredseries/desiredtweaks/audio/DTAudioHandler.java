package ru.duckcoder.desiredseries.desiredtweaks.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppedEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.client.DTClientConfig;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTAudioHandler {

    private static boolean wasDeaf = false;
    private static int lastDeafDuration = 0;

    private static long deafnessTriggeredTick = Long.MIN_VALUE;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) {
            TinnitusGenerator.stop();
            wasDeaf = false;
            lastDeafDuration = 0;
            deafnessTriggeredTick = Long.MIN_VALUE;
            return;
        }

        if (mc.isPaused()) {
            TinnitusGenerator.pause();
            return;
        } else {
            TinnitusGenerator.resume();
        }

        DeafnessFilterService.updateAllChannels();

        MobEffectInstance deafEffect = player.getEffect(DTEffects.DEAFNESS);

        if (deafEffect != null) {
            int currentDuration = deafEffect.getDuration();
            float configMultiplier = DTClientConfig.TINNITUS_VOLUME.get().floatValue();

            if (configMultiplier > 0.0f) {
                float masterVol = mc.options.getSoundSourceVolume(SoundSource.MASTER);
                float baseIntensity = deafEffect.getAmplifier() > 0 ? 0.55f : 0.35f;
                float targetVolume = (masterVol * 0.5f) * baseIntensity * configMultiplier;

                if (!wasDeaf || currentDuration > lastDeafDuration + 5) {
                    TinnitusGenerator.play(targetVolume);
                    deafnessTriggeredTick = player.level().getGameTime();
                } else {
                    TinnitusGenerator.setVolume(targetVolume);
                }
            } else if (wasDeaf) {
                TinnitusGenerator.stop();
            }

            lastDeafDuration = currentDuration;
            wasDeaf = true;
        } else {
            if (wasDeaf) {
                TinnitusGenerator.stop();
                lastDeafDuration = 0;
            }
            wasDeaf = false;
        }

        if (deafEffect == null && player.hasEffect(DTEffects.ECHO_LOCATION)) {
            long gameTime = player.level().getGameTime();
            if (gameTime % 50 == 25) {
                mc.getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.SCULK_CLICKING, 2.65f, 0.18f));
            }
        }
    }

    @SubscribeEvent
    public static void onPlaySoundSource(PlaySoundSourceEvent event) {
        DeafnessFilterService.onPlaySound(event.getChannel());
    }

    @SubscribeEvent
    public static void onPlayStreamingSource(PlayStreamingSourceEvent event) {
        DeafnessFilterService.onPlaySound(event.getChannel());
    }

    @SubscribeEvent
    public static void onSoundEngineLoad(SoundEngineLoadEvent event) {
        DeafnessFilterService.onSoundEngineReload();
        TinnitusGenerator.onSoundEngineReload();
        wasDeaf = false;
        lastDeafDuration = 0;
        deafnessTriggeredTick = Long.MIN_VALUE;
    }

    @SubscribeEvent
    public static void onClientStopped(ClientStoppedEvent event) {
        DeafnessFilterService.cleanup();
        TinnitusGenerator.cleanup();
        wasDeaf = false;
        lastDeafDuration = 0;
        deafnessTriggeredTick = Long.MIN_VALUE;
    }

    public static float getDangerSenseClarity(long currentTick) {
        if (deafnessTriggeredTick == Long.MIN_VALUE) {
            return 1.0f;
        }
        long elapsed = currentTick - deafnessTriggeredTick;
        if (elapsed < 0L) {
            return 1.0f;
        }
        if (elapsed < 100L) {
            return 0.0f;
        }
        if (elapsed < 200L) {
            return (elapsed - 100L) / 100.0f;
        }
        return 1.0f;
    }
}
