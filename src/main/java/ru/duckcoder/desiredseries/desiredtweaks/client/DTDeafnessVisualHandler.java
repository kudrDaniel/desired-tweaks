package ru.duckcoder.desiredseries.desiredtweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTDeafnessVisualHandler {

    private static final Identifier VIGNETTE = Identifier.withDefaultNamespace("textures/misc/vignette.png");

    // 1. ВИНЬЕТКА ПОВЕРХ ВСЕГО GUI
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return;

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        if (effect == null) return;

        int amp = effect.getAmplifier();
        int duration = effect.getDuration();

        // Плавное исчезновение виньетки в последние 2 секунды (40 тиков)
        float fadeOut = Math.min(1.0f, duration / 40.0f);
        float configStrength = DTClientConfig.VIGNETTE_STRENGTH.get().floatValue();
        float baseStrength = Mth.clamp((amp > 0 ? 0.95f : 0.65f) * fadeOut * configStrength, 0.0f, 1.0f);

        // Для RenderPipelines.VIGNETTE интенсивность затемнения задается яркостью RGB (0..255),
        // так как смешивание идет мультипликативно (ONE_MINUS_SRC_COLOR).
        // Легкое снижение синего канала придает тени холодный «скалковый» оттенок.
        int shade = (int) (255 * baseStrength);
        int r = shade;
        int g = shade;
        int b = (int) (shade * 0.85f);
        int color = 0xFF000000 | (r << 16) | (g << 8) | b;

        int width = event.getGuiGraphics().guiWidth();
        int height = event.getGuiGraphics().guiHeight();

        event.getGuiGraphics().blit(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0, 0, width, height, width, height, color);

        // На II уровне глухоты (amp > 0) накладываем второй слой для эффекта туннельного зрения
        if (amp > 0) {
            event.getGuiGraphics().blit(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0, 0, width, height, width, height, color);
        }
    }

    // 2. КОНТУЗИОННОЕ ПОКАЧИВАНИЕ КАМЕРЫ
    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.isPaused()) return;

        MobEffectInstance effect = player.getEffect(DTEffects.DEAFNESS);
        if (effect == null) return;

        // Учитываем настройку "Искажение экрана" (Accessibility -> Distortion Effects)
        float distortionScale = mc.options.screenEffectScale().get().floatValue();
        if (distortionScale <= 0.0f) return;

        int amp = effect.getAmplifier();
        int duration = effect.getDuration();

        float fadeOut = Math.min(1.0f, duration / 40.0f);
        float baseStrength = (amp > 0 ? 1.0f : 0.45f) * fadeOut * distortionScale;

        double time = (player.level().getGameTime() + event.getPartialTick()) * 0.05;

        // Две некратные частоты создают естественное «плывущее» покачивание без зацикливания
        float rollOffset = (float) (Math.sin(time * 1.7) * 2.2 + Math.cos(time * 0.9) * 1.1) * baseStrength;
        float pitchOffset = (float) (Math.sin(time * 2.3) * 1.2) * baseStrength;
        float yawOffset = (float) (Math.cos(time * 1.5) * 1.4) * baseStrength;

        event.setRoll(event.getRoll() + rollOffset);
        event.setPitch(Mth.clamp(event.getPitch() + pitchOffset, -90.0f, 90.0f));
        event.setYaw(event.getYaw() + yawOffset);
    }
}
