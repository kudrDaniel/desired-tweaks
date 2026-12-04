package ru.duckcoder.desiredseries.desiredtweaks.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPEffects;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTAudioEvents {

    @SubscribeEvent
    public static void onPlaySound(PlaySoundSourceEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        
        MobEffectInstance effect = player.getEffect(DPEffects.DEAFNESS);
        if (effect != null) {
            float gainHF = effect.getAmplifier() > 0 ? 0.05f : 0.2f;
            DeafnessFilterService.applyFilter(event.getChannel(), gainHF);
        }
    }

    @SubscribeEvent
    public static void onPlayStreamingSound(PlayStreamingSourceEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        MobEffectInstance effect = player.getEffect(DPEffects.DEAFNESS);
        if (effect != null) {
            float gainHF = effect.getAmplifier() > 0 ? 0.05f : 0.2f;
            DeafnessFilterService.applyFilter(event.getChannel(), gainHF);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        // Раз в секунду (или каждый тик) проверяем, не изменился ли эффект
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.tickCount % 20 == 0) {
            DeafnessFilterService.updateAllChannels();
        }
    }
}