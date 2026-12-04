package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTClientRenderHandler {

    private static final Map<UUID, OreHighlightService> SERVICES = new HashMap<>();

    private static final OreHighlightConfig CONFIG = OreHighlightConfig.parse(List.of(
            "name=coal; id=minecraft:coal_ore; color=#1F1F1F",
            "name=deepslate_coal; id=minecraft:deepslate_coal_ore; color=#1F1F1F",
            "name=copper; id=minecraft:copper_ore; color=#E0734D",
            "name=deepslate_copper; id=minecraft:deepslate_copper_ore; color=#E0734D",
            "name=raw_copper_block; id=minecraft:raw_copper_block; color=#E0734D",
            "name=iron; id=minecraft:iron_ore; color=#D8AF93",
            "name=deepslate_iron; id=minecraft:deepslate_iron_ore; color=#D8AF93",
            "name=raw_iron_block; id=minecraft:raw_iron_block; color=#D8AF93",
            "name=gold; id=minecraft:gold_ore; color=#FCEE4B",
            "name=deepslate_gold; id=minecraft:deepslate_gold_ore; color=#FCEE4B",
            "name=raw_gold_block; id=minecraft:raw_gold_block; color=#FCEE4B",
            "name=nether_gold_ore; id=minecraft:nether_gold_ore; color=#FCEE4B",
            "name=redstone; id=minecraft:redstone_ore; color=#FF0000",
            "name=deepslate_redstone; id=minecraft:deepslate_redstone_ore; color=#FF0000",
            "name=lapis; id=minecraft:lapis_ore; color=#4667E8",
            "name=deepslate_lapis; id=minecraft:deepslate_lapis_ore; color=#4667E8",
            "name=diamond; id=minecraft:diamond_ore; color=#4AEDD9",
            "name=deepslate_diamond; id=minecraft:deepslate_diamond_ore; color=#4AEDD9",
            "name=emerald; id=minecraft:emerald_ore; color=#4AED75",
            "name=deepslate_emerald; id=minecraft:deepslate_emerald_ore; color=#4AED75",
            "name=nether_quartz_ore; id=minecraft:nether_quartz_ore; color=#EAE5DE",
            "name=ancient_debris; id=minecraft:ancient_debris; color=#A65E3E"));

    public static final RenderType LINES_NO_DEPTH_TYPE = RenderType.create(
            "lines_no_depth",
            RenderSetup.builder(DTClientSetup.LINES_NO_DEPTH)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup());

    public static final RenderType BLOCK_XRAY_TYPE = RenderType.create(
            "block_xray",
            RenderSetup.builder(DTClientSetup.BLOCK_XRAY)
                    .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .useLightmap()
                    .sortOnUpload()
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .createRenderSetup());

    private static final RenderMode CURRENT_MODE = RenderMode.BOTH;
    private static final Map<BlockState, List<BlockStateModelPart>> MODEL_PARTS_CACHE = new HashMap<>();

    // Параметры визуального комфорта
    private static final float OUTLINE_WIDTH = 2.0F;
    private static final double TEXTURE_REVEAL_MULT = 0.8; // Множитель радиуса, ближе которого проявляется текстура
                                                           // 0..1

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.hasEffect(DPEffects.ECHO_LOCATION) || player.hasEffect(DPEffects.DEAFNESS))
            return;

        MobEffectInstance effect = player.getEffect(DPEffects.ECHO_LOCATION);
        int radius = EchoLocationLevels.radiusFor(effect.getAmplifier(), RadiusMap.DEFAULT);
        Level level = player.level();
        long tick = level.getGameTime();

        OreHighlightService service = SERVICES.computeIfAbsent(player.getUUID(), k -> new OreHighlightService());
        BlockAccess access = new LevelBlockAccess(level);

        OreHighlightService.ScanResult result = service.get(tick, player.blockPosition(), radius, access, CONFIG);
        if (result.clusters().isEmpty())
            return;

        Vec3 cameraPos = mc.gameRenderer.mainCamera().position();
        PoseStack poseStack = event.getPoseStack();
        var modelSet = mc.getModelManager().getBlockStateModelSet();

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float exactTicks = level.getGameTime() + partialTick;

        // Период пульсации: 50 тиков (ровно 2.5 секунды при 20 TPS)
        double phase = (exactTicks % 50.0) / 50.0;
        // Гладкая косинусоида от 0.0 до 1.0 без резких переломов
        float pulse = (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 2.0));

        for (OreCluster cluster : result.clusters()) {
            Vec3 clusterCenter = Vec3.atCenterOf(cluster.origin()).add(cluster.shape().bounds().getCenter());
            double distance = cameraPos.distanceTo(clusterCenter);

            double ratio = Math.min(1.0, distance / radius);
            // Кубическое затухание делает дальние жилы легкими и не перегружает экран
            double falloff = Math.pow(1.0 - ratio, 2.5);

            double outlinePulse = 0.85 + 0.15 * pulse;
            int outlineAlpha = (int) Math.round(210.0 * falloff * outlinePulse);
            if (outlineAlpha < 6)
                continue;

            int fadedColor = (outlineAlpha << 24) | (cluster.color() & 0xFFFFFF);

            // --- 1. РЕНДЕР OUTLINE ---
            if (CURRENT_MODE == RenderMode.OUTLINE || CURRENT_MODE == RenderMode.BOTH) {
                poseStack.pushPose();
                poseStack.translate(
                        cluster.origin().getX() - cameraPos.x,
                        cluster.origin().getY() - cameraPos.y,
                        cluster.origin().getZ() - cameraPos.z);
                event.getSubmitNodeCollector().submitShapeOutline(
                        poseStack, cluster.shape(), LINES_NO_DEPTH_TYPE, fadedColor, OUTLINE_WIDTH, true);
                poseStack.popPose();
            }

            // --- 2. РЕНДЕР ТЕКСТУР (только вблизи для сохранения чувства глубины) ---
            if ((CURRENT_MODE == RenderMode.TEXTURE || CURRENT_MODE == RenderMode.BOTH)
                    && distance < radius * TEXTURE_REVEAL_MULT) {

                double nearFactor = 1.0 - (distance / radius * TEXTURE_REVEAL_MULT);
                // Базовая прозрачность не падает в ноль, поэтому текстура не «моргает»
                double baseAlpha = 25.0 + 60.0 * pulse;
                int texAlpha = (int) Math.round(baseAlpha * nearFactor);
                // if (texAlpha < 4)
                // continue;

                int goldTint = (texAlpha << 24) | 0xFFD700;
                Set<BlockPos> clusterBlockSet = new HashSet<>(cluster.blocks());

                for (BlockPos pos : cluster.blocks()) {
                    BlockState state = level.getBlockState(pos);

                    List<BlockStateModelPart> parts = MODEL_PARTS_CACHE.computeIfAbsent(state, s -> {
                        List<BlockStateModelPart> list = new ArrayList<>();
                        BlockStateModel model = modelSet.get(s);
                        model.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, s, RandomSource.create(42L), list);
                        return List.copyOf(list);
                    });

                    if (!parts.isEmpty()) {
                        poseStack.pushPose();
                        poseStack.translate(
                                pos.getX() - cameraPos.x,
                                pos.getY() - cameraPos.y,
                                pos.getZ() - cameraPos.z);

                        QuadInstance quadInstance = new QuadInstance();
                        quadInstance.setColor(goldTint);
                        quadInstance.setLightCoords(15728880);

                        event.getSubmitNodeCollector().submitCustomGeometry(poseStack, BLOCK_XRAY_TYPE,
                                (pose, consumer) -> {
                                    for (BlockStateModelPart part : parts) {
                                        for (Direction dir : Direction.values()) {
                                            // Пропускаем внутренние грани между блоками одного кластера
                                            if (clusterBlockSet.contains(pos.relative(dir))) {
                                                continue;
                                            }
                                            for (BakedQuad quad : part.getQuads(dir)) {
                                                consumer.putBakedQuad(pose, quad, quadInstance);
                                            }
                                        }
                                        for (BakedQuad quad : part.getQuads(null)) {
                                            consumer.putBakedQuad(pose, quad, quadInstance);
                                        }
                                    }
                                });
                        poseStack.popPose();
                    }
                }
            }
        }
    }
}