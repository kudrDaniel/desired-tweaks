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
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTAudioHandler {

    private static boolean wasDeaf = false;
    private static int lastDeafDuration = 0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) {
            TinnitusGenerator.stop();
            wasDeaf = false;
            lastDeafDuration = 0;
            return;
        }

        // Ставим звон на паузу, если открыто меню паузы в одиночной игре
        if (mc.isPaused()) {
            TinnitusGenerator.pause();
            return;
        } else {
            TinnitusGenerator.resume();
        }

        // 1. ОБНОВЛЕНИЕ LOW-PASS ФИЛЬТРА И ЗВОНА ПРИ ГЛУХОТЕ
        DeafnessFilterService.updateAllChannels();

        MobEffectInstance deafEffect = player.getEffect(DTEffects.DEAFNESS);
        boolean isDeaf = deafEffect != null;

        if (isDeaf) {
            int currentDuration = deafEffect.getDuration();
            // Запускаем звон, если эффект только появился ИЛИ если его обновили/переналожили
            if (!wasDeaf || currentDuration > lastDeafDuration + 5) {
                float masterVol = mc.options.getSoundSourceVolume(SoundSource.MASTER);
                // Для II уровня глухоты звон чуть громче (0.55f), для I уровня — мягче (0.35f)
                float intensity = deafEffect.getAmplifier() > 0 ? 0.55f : 0.35f;
                TinnitusGenerator.play((masterVol * 0.5f) * intensity);
            }
            lastDeafDuration = currentDuration;
        } else if (wasDeaf) {
            // Эффект глухоты закончился или был снят молоком — сразу гасим звон
            TinnitusGenerator.stop();
            lastDeafDuration = 0;
        }
        wasDeaf = isDeaf;

        // 2. ЩЕЛЧКИ ЭХОЛОКАЦИИ В ТАКТ ПУЛЬСАЦИИ (каждые 50 тиков = 2.5 сек)
        if (player.hasEffect(DTEffects.ECHO_LOCATION) && !player.hasEffect(DTEffects.DEAFNESS)) {
            long gameTime = player.level().getGameTime();
            // Срабатывает на пике косинусоиды (exactTicks % 50 == 25)
            if (gameTime % 50 == 25) {
                mc.getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.SCULK_CLICKING, 2.65f, 0.18f)
                );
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
    }
}
