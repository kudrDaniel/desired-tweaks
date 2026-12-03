package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPEffects;
import ru.duckcoder.desiredseries.desiredtweaks.perception.*;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTClientRenderHandler {

    private static final Map<UUID, OreHighlightService> SERVICES = new HashMap<>();

    // Создаем кастомный RenderType на основе нашего пайплайна
    public static final RenderType LINES_NO_DEPTH_TYPE = RenderType.create(
            "lines_no_depth",
            RenderSetup.builder(DTClientSetup.LINES_NO_DEPTH)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup()
    );

    private static final OreHighlightConfig CONFIG = OreHighlightConfig.parse(List.of(
            "name=diamond; id=minecraft:diamond_ore; color=#4AEDD9",
            "name=iron; id=minecraft:iron_ore; color=#D8AF93",
            "name=gold; id=minecraft:gold_ore; color=#FCEE4B",
            "name=redstone; id=minecraft:redstone_ore; color=#FF0000",
            "name=lapis; id=minecraft:lapis_ore; color=#4667E8",
            "name=deepslate_diamond; id=minecraft:deepslate_diamond_ore; color=#4AEDD9"
    ));

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.hasEffect(DPEffects.ECHO_LOCATION)) return;

        MobEffectInstance effect = player.getEffect(DPEffects.ECHO_LOCATION);
        int radius = EchoLocationLevels.radiusFor(effect.getAmplifier(), RadiusMap.DEFAULT);
        long tick = player.level().getGameTime();

        OreHighlightService service = SERVICES.computeIfAbsent(player.getUUID(), k -> new OreHighlightService());
        BlockAccess access = new LevelBlockAccess(player.level());

        List<OreHighlightService.Highlight> highlights = service.get(tick, player.blockPosition(), radius, access, CONFIG);
        if (highlights.isEmpty()) return;

        List<OreCluster> clusters = OreClusterer.cluster(highlights);
        Vec3 cameraPos = mc.gameRenderer.mainCamera().position();

        PoseStack poseStack = event.getPoseStack();
        for (OreCluster cluster : clusters) {
            poseStack.pushPose();
            
            double x = cluster.origin().getX() - cameraPos.x;
            double y = cluster.origin().getY() - cameraPos.y;
            double z = cluster.origin().getZ() - cameraPos.z;
            poseStack.translate(x, y, z);
            
            // Используем наш новый RenderType без глубины
            event.getSubmitNodeCollector().submitShapeOutline(
                    poseStack, 
                    cluster.shape(), 
                    LINES_NO_DEPTH_TYPE, 
                    cluster.color(), 
                    2.0F, 
                    true 
            );
            poseStack.popPose();
        }
    }
}