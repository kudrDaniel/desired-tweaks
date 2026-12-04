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
import net.minecraft.resources.Identifier;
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
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.*;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTOreRenderHandler {
    @SuppressWarnings("deprecation")
    private static final Identifier BLOCK_ATLAS = TextureAtlas.LOCATION_BLOCKS;

    private static final Map<UUID, OreHighlightService> SERVICES = new HashMap<>();

    public static final RenderType LINES_NO_DEPTH_TYPE = RenderType.create(
            "lines_no_depth",
            RenderSetup.builder(DTClientSetup.LINES_NO_DEPTH)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup());

    public static final RenderType BLOCK_XRAY_TYPE = RenderType.create(
            "block_xray",
            RenderSetup.builder(DTClientSetup.BLOCK_XRAY)
                    .withTexture("Sampler0", BLOCK_ATLAS,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .useLightmap()
                    .sortOnUpload()
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .createRenderSetup());

    private static final Map<BlockState, List<BlockStateModelPart>> MODEL_PARTS_CACHE = new HashMap<>();

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.hasEffect(DTEffects.ECHO_LOCATION) || player.hasEffect(DTEffects.DEAFNESS))
            return;

        MobEffectInstance effect = player.getEffect(DTEffects.ECHO_LOCATION);
        int radius = EchoLocationLevels.radiusFor(effect.getAmplifier(),
                new RadiusMap(DTServerConfig.RADIUS_LEVEL_1.get(), DTServerConfig.RADIUS_LEVEL_2.get()));
        Level level = player.level();
        long tick = level.getGameTime();

        OreHighlightService service = SERVICES.computeIfAbsent(player.getUUID(), k -> new OreHighlightService());
        BlockAccess access = new LevelBlockAccess(level);

        OreHighlightService.ScanResult result = service.get(tick, player.blockPosition(), radius, access, DTClientConfigEvents.ORE_CONFIG);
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

            RenderMode currentMode = DTClientConfig.RENDER_MODE.get();
            float outlineWidth = DTClientConfig.OUTLINE_WIDTH.get().floatValue();
            double textureRevealMult = DTClientConfig.TEXTURE_REVEAL_MULT.get();

            // --- 1. РЕНДЕР OUTLINE ---
            if (currentMode == RenderMode.OUTLINE || currentMode == RenderMode.BOTH) {
                poseStack.pushPose();
                poseStack.translate(
                        cluster.origin().getX() - cameraPos.x,
                        cluster.origin().getY() - cameraPos.y,
                        cluster.origin().getZ() - cameraPos.z);
                event.getSubmitNodeCollector().submitShapeOutline(
                        poseStack, cluster.shape(), LINES_NO_DEPTH_TYPE, fadedColor, outlineWidth, true);
                poseStack.popPose();
            }

            // --- 2. РЕНДЕР ТЕКСТУР (только вблизи для сохранения чувства глубины) ---
            if ((currentMode == RenderMode.TEXTURE || currentMode == RenderMode.BOTH)
                    && distance < radius * textureRevealMult) {

                double nearFactor = 1.0 - (distance / (radius * textureRevealMult));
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