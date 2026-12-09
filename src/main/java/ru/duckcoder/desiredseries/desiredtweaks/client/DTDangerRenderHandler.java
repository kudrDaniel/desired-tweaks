package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.audio.DTAudioHandler;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.BlockAccess;
import ru.duckcoder.desiredseries.desiredtweaks.perception.DangerCluster;
import ru.duckcoder.desiredseries.desiredtweaks.perception.DangerSenseService;
import ru.duckcoder.desiredseries.desiredtweaks.perception.EchoLocationLevels;
import ru.duckcoder.desiredseries.desiredtweaks.perception.LevelBlockAccess;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTDangerRenderHandler {
    private static final Identifier WISP_TEXTURE = Identifier.fromNamespaceAndPath(
            DesiredTweaks.MOD_ID, "textures/particle/danger_wisp.png");

    private static final float FADE_IN_PER_TICK = 1.0f / 27.0f;
    private static final float FADE_OUT_PER_TICK = 1.0f / 33.0f;

    public static final RenderType DANGER_CLOUD_TYPE = RenderType.create(
            "danger_cloud",
            RenderSetup.builder(DTClientSetup.DANGER_CLOUD)
                    .withTexture("Sampler0", WISP_TEXTURE,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, false))
                    .useLightmap()
                    .createRenderSetup());

    public static final RenderType DANGER_CLOUD_SENSE_TYPE = RenderType.create(
            "danger_cloud_sense",
            RenderSetup.builder(DTClientSetup.DANGER_CLOUD_SENSE)
                    .withTexture("Sampler0", WISP_TEXTURE,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, false))
                    .useLightmap()
                    .createRenderSetup());

    private record PreparedBlock(BlockPos pos, double falloff, float prevFade, float currFade, boolean throughWall) {
    }

    private record PreparedDangerFrame(
            long gameTick,
            List<PreparedBlock> directBlocks,
            List<PreparedBlock> senseBlocks,
            float clarity,
            double spread,
            int amplifier,
            double densityMult) {
        static final PreparedDangerFrame EMPTY = new PreparedDangerFrame(0L, List.of(), List.of(), 0.0f, 0.65, 0, 1.0);
    }

    private static final Map<BlockPos, Boolean> BLOCK_LAST_THROUGH_WALL = new HashMap<>();

    private static final Map<UUID, DangerSenseService> SERVICES = new HashMap<>();
    private static final List<BlockPos> PENDING_BLOCK_CHECKS = new ArrayList<>();
    private static final Map<BlockPos, Float> BLOCK_FADE = new HashMap<>();
    private static final Map<BlockPos, Double> BLOCK_LAST_FALLOFF = new HashMap<>();

    private static ResourceKey<Level> lastDimension = null;
    private static PreparedDangerFrame preparedFrame = PreparedDangerFrame.EMPTY;

    private static void resetClientState() {
        SERVICES.clear();
        PENDING_BLOCK_CHECKS.clear();
        BLOCK_FADE.clear();
        BLOCK_LAST_FALLOFF.clear();
        BLOCK_LAST_THROUGH_WALL.clear();
        lastDimension = null;
        preparedFrame = PreparedDangerFrame.EMPTY;
    }

    private static void clearActiveFades() {
        PENDING_BLOCK_CHECKS.clear();
        BLOCK_FADE.clear();
        BLOCK_LAST_FALLOFF.clear();
        BLOCK_LAST_THROUGH_WALL.clear();
        preparedFrame = PreparedDangerFrame.EMPTY;
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetClientState();
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide()) {
            return;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.hasEffect(DTEffects.DANGER_SENSE)) {
            return;
        }

        BlockPos clicked = event.getPos();
        PENDING_BLOCK_CHECKS.add(clicked);
        if (event.getFace() != null) {
            PENDING_BLOCK_CHECKS.add(clicked.relative(event.getFace()));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            resetClientState();
            return;
        }

        MobEffectInstance effect = player.getEffect(DTEffects.DANGER_SENSE);
        if (effect == null) {
            clearActiveFades();
            return;
        }

        Level level = player.level();
        ResourceKey<Level> currentDim = level.dimension();
        if (lastDimension != currentDim) {
            resetClientState();
            lastDimension = currentDim;
        }

        long tick = level.getGameTime();
        float clarity = DTAudioHandler.getDangerSenseClarity(tick);
        if (clarity <= 0.01f) {
            clearActiveFades();
            return;
        }

        int amplifier = effect.getAmplifier();
        int visionRadius = EchoLocationLevels.radiusFor(amplifier,
                new RadiusMap(DTServerConfig.DANGER_SENSE_RADIUS_LEVEL_1.get(),
                        DTServerConfig.DANGER_SENSE_RADIUS_LEVEL_2.get()));
        int wallRadius = DTServerConfig.DANGER_SENSE_WALL_RADIUS.get();
        int scanRadius = Math.max(visionRadius, wallRadius);

        DangerSenseService service = SERVICES.computeIfAbsent(player.getUUID(), k -> new DangerSenseService());
        BlockAccess access = new LevelBlockAccess(level);

        if (!PENDING_BLOCK_CHECKS.isEmpty()) {
            for (BlockPos checkPos : PENDING_BLOCK_CHECKS) {
                service.updateBlock(checkPos, access, DTClientConfigEvents.DANGER_CONFIG,
                        DTClientConfigEvents.ORE_CONFIG);
            }
            PENDING_BLOCK_CHECKS.clear();
        }

        DangerSenseService.ScanResult result = service.get(
                tick, player.blockPosition(), scanRadius, access,
                DTClientConfigEvents.DANGER_CONFIG, DTClientConfigEvents.ORE_CONFIG);
        if (result.clusters().isEmpty() && BLOCK_FADE.isEmpty()) {
            preparedFrame = PreparedDangerFrame.EMPTY;
            return;
        }

        Vec3 eyePos = player.getEyePosition(1.0f);
        double spread = amplifier > 0 ? 0.25 : 0.65;
        double wallRadiusSq = (double) wallRadius * wallRadius;

        record VisibleBlockInfo(double falloff, boolean throughWall) {
        }
        Map<BlockPos, VisibleBlockInfo> visibleMap = new HashMap<>();

        for (DangerCluster cluster : result.clusters()) {
            if (cluster.renderPoints().isEmpty()) {
                continue;
            }

            Vec3 closestPoint = clampToAABB(eyePos, cluster.bounds());
            double distance = eyePos.distanceTo(closestPoint);
            boolean visibleThroughWall = distance <= wallRadius;
            if (!visibleThroughWall && distance > visionRadius) {
                continue;
            }

            Vec3 lookVec = player.getLookAngle();
            if (!visibleThroughWall) {
                Vec3 toCluster = closestPoint.subtract(eyePos);
                double len = toCluster.length();
                if (len > 1e-4 && lookVec.dot(toCluster) / len < -0.25) {
                    continue;
                }
            }

            boolean lineOfSight = false;
            if (distance <= visionRadius) {
                List<BlockPos> points = cluster.renderPoints();
                int step = Math.max(1, points.size() / 4);
                for (int i = 0; i < points.size(); i += step) {
                    if (hasLineOfSight(level, player, eyePos, points.get(i), cluster)) {
                        lineOfSight = true;
                        break;
                    }
                }
            }

            if (!lineOfSight && !visibleThroughWall) {
                continue;
            }

            boolean isThroughWall = !lineOfSight;
            for (BlockPos pos : cluster.renderPoints()) {
                double blockDistSq = eyePos.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                if (isThroughWall && blockDistSq > wallRadiusSq) {
                    continue;
                }

                double blockDist = Math.sqrt(blockDistSq);
                double activeRadius = isThroughWall ? Math.max(1.0, wallRadius) : Math.max(1.0, visionRadius);
                double falloff = Mth.clamp(1.0 - (blockDist / activeRadius), 0.15, 1.0);
                visibleMap.put(pos, new VisibleBlockInfo(falloff, isThroughWall));
            }
        }

        List<PreparedBlock> directPrepared = new ArrayList<>();
        List<PreparedBlock> sensePrepared = new ArrayList<>();

        for (Map.Entry<BlockPos, VisibleBlockInfo> entry : visibleMap.entrySet()) {
            BlockPos pos = entry.getKey();
            VisibleBlockInfo info = entry.getValue();
            BLOCK_LAST_FALLOFF.put(pos, info.falloff());
            BLOCK_LAST_THROUGH_WALL.put(pos, info.throughWall());

            float prev = BLOCK_FADE.getOrDefault(pos, 0.0f);
            float curr = Math.min(1.0f, prev + FADE_IN_PER_TICK);
            BLOCK_FADE.put(pos, curr);

            PreparedBlock pb = new PreparedBlock(pos, info.falloff(), prev, curr, info.throughWall());
            if (info.throughWall()) {
                sensePrepared.add(pb);
            } else {
                directPrepared.add(pb);
            }
        }

        var fadeIt = BLOCK_FADE.entrySet().iterator();
        while (fadeIt.hasNext()) {
            Map.Entry<BlockPos, Float> entry = fadeIt.next();
            BlockPos pos = entry.getKey();
            if (visibleMap.containsKey(pos)) {
                continue;
            }

            float prev = entry.getValue();
            float curr = Math.max(0.0f, prev - FADE_OUT_PER_TICK);
            if (curr <= 0.005f) {
                fadeIt.remove();
                BLOCK_LAST_FALLOFF.remove(pos);
                BLOCK_LAST_THROUGH_WALL.remove(pos);
            } else {
                entry.setValue(curr);
                double lastFalloff = BLOCK_LAST_FALLOFF.getOrDefault(pos, 0.25);
                boolean wasThroughWall = BLOCK_LAST_THROUGH_WALL.getOrDefault(pos, false);

                PreparedBlock pb = new PreparedBlock(pos, lastFalloff, prev, curr, wasThroughWall);
                if (wasThroughWall) {
                    sensePrepared.add(pb);
                } else {
                    directPrepared.add(pb);
                }
            }
        }

        if (directPrepared.isEmpty() && sensePrepared.isEmpty()) {
            preparedFrame = PreparedDangerFrame.EMPTY;
            return;
        }

        preparedFrame = new PreparedDangerFrame(
                tick,
                List.copyOf(directPrepared),
                List.copyOf(sensePrepared),
                clarity,
                spread,
                amplifier,
                DTClientConfig.DANGER_PARTICLE_DENSITY.get());
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        PreparedDangerFrame frame = preparedFrame;
        if ((frame.directBlocks().isEmpty() && frame.senseBlocks().isEmpty()) || frame.clarity() <= 0.01f) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.mainCamera();
        Frustum frustum = camera.getCullFrustum();
        Vec3 cameraPos = camera.position();
        Quaternionf cameraRot = camera.rotation();
        PoseStack poseStack = event.getPoseStack();

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float exactTicks = frame.gameTick() + partialTick;
        int particlesPerBlock = Math.max(1, (int) Math.round(3.5 * frame.densityMult()));

        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        if (!frame.directBlocks().isEmpty()) {
            submitBlockBatch(event, poseStack, DANGER_CLOUD_TYPE, frame.directBlocks(),
                    frustum, cameraRot, partialTick, exactTicks,
                    frame.spread(), frame.clarity(), frame.amplifier(), particlesPerBlock, 1.0f);
        }

        if (!frame.senseBlocks().isEmpty()) {
            submitBlockBatch(event, poseStack, DANGER_CLOUD_SENSE_TYPE, frame.senseBlocks(),
                    frustum, cameraRot, partialTick, exactTicks,
                    frame.spread(), frame.clarity(), frame.amplifier(), particlesPerBlock, 0.85f);
        }

        poseStack.popPose();
    }

    private static void submitBlockBatch(
            SubmitCustomGeometryEvent event,
            PoseStack poseStack,
            RenderType renderType,
            List<PreparedBlock> blocks,
            Frustum frustum,
            Quaternionf cameraRot,
            float partialTick,
            float exactTicks,
            double spread,
            float clarity,
            int amplifier,
            int particlesPerBlock,
            float alphaScale
    ) {
        event.getSubmitNodeCollector().submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();

            for (PreparedBlock entry : blocks) {
                BlockPos pos = entry.pos();
                double minX = pos.getX() - spread;
                double maxX = pos.getX() + 1.0 + spread;
                double minY = pos.getY() - spread * 0.5;
                double maxY = pos.getY() + 1.0 + spread * 0.5;
                double minZ = pos.getZ() - spread;
                double maxZ = pos.getZ() + 1.0 + spread;

                if (frustum != null && !frustum.isVisible(new net.minecraft.world.phys.AABB(minX, minY, minZ, maxX, maxY, maxZ))) {
                    continue;
                }

                float interpFade = Mth.lerp(partialTick, entry.prevFade(), entry.currFade());
                float smoothFade = interpFade * interpFade * (3.0f - 2.0f * interpFade);
                if (smoothFade <= 0.005f) {
                    continue;
                }

                double falloff = entry.falloff();
                Random blockRng = new Random(pos.asLong() * 31L + 17L);

                for (int i = 0; i < particlesPerBlock; i++) {
                    double seedX = blockRng.nextDouble();
                    double seedY = blockRng.nextDouble();
                    double seedZ = blockRng.nextDouble();
                    double phaseOffset = blockRng.nextDouble() * Math.PI * 2.0;
                    double speed = 0.045 + blockRng.nextDouble() * 0.035;
                    int spriteFrame = blockRng.nextInt(8);

                    double life = (exactTicks * speed + phaseOffset) % (Math.PI * 2.0);
                    float lifeWave = (float) (0.5 - 0.5 * Math.cos(life));
                    float floatY = (float) (Math.sin(life) * 0.18);

                    double px = Mth.lerp(seedX, minX, maxX);
                    double py = Mth.lerp(seedY, minY, maxY) + floatY;
                    double pz = Mth.lerp(seedZ, minZ, maxZ);

                    int alpha = (int) Math.round(165.0 * falloff * lifeWave * clarity * smoothFade * alphaScale);
                    if (alpha <= 5) {
                        continue;
                    }

                    int r = 225;
                    int g = (int) (35 + 30 * lifeWave);
                    int b = 42;
                    int color = (alpha << 24) | (r << 16) | (g << 8) | b;

                    float u0 = (spriteFrame % 4) * 0.25f;
                    float u1 = u0 + 0.25f;
                    float v0 = (spriteFrame / 4) * 0.5f;
                    float v1 = v0 + 0.5f;
                    float size = (0.22f + 0.14f * lifeWave) * (amplifier > 0 ? 0.85f : 1.05f);

                    renderBillboard(consumer, matrix, cameraRot,
                            (float) px, (float) py, (float) pz, size, color, u0, v0, u1, v1);
                }
            }
        });
    }

    private static void renderBillboard(VertexConsumer consumer,
            Matrix4f matrix, Quaternionf cameraRot,
            float cx, float cy, float cz, float halfSize, int color,
            float u0, float v0, float u1, float v1) {
        Vector3f p0 = new Vector3f(-halfSize, -halfSize, 0.0f).rotate(cameraRot).add(cx, cy, cz);
        Vector3f p1 = new Vector3f(-halfSize, halfSize, 0.0f).rotate(cameraRot).add(cx, cy, cz);
        Vector3f p2 = new Vector3f(halfSize, halfSize, 0.0f).rotate(cameraRot).add(cx, cy, cz);
        Vector3f p3 = new Vector3f(halfSize, -halfSize, 0.0f).rotate(cameraRot).add(cx, cy, cz);
        consumer.addVertex(matrix, p0.x, p0.y, p0.z).setUv(u0, v1).setColor(color).setLight(15728880);
        consumer.addVertex(matrix, p1.x, p1.y, p1.z).setUv(u0, v0).setColor(color).setLight(15728880);
        consumer.addVertex(matrix, p2.x, p2.y, p2.z).setUv(u1, v0).setColor(color).setLight(15728880);
        consumer.addVertex(matrix, p3.x, p3.y, p3.z).setUv(u1, v1).setColor(color).setLight(15728880);
    }

    private static Vec3 clampToAABB(Vec3 p, AABB box) {
        return new Vec3(
                Mth.clamp(p.x, box.minX, box.maxX),
                Mth.clamp(p.y, box.minY, box.maxY),
                Mth.clamp(p.z, box.minZ, box.maxZ));
    }

    private static boolean hasLineOfSight(Level level, LocalPlayer player, Vec3 eyePos,
            BlockPos referenceBlock, DangerCluster cluster) {
        Vec3 target = Vec3.atCenterOf(referenceBlock);
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, target, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, player));
        if (hit.getType() == HitResult.Type.MISS) {
            return true;
        }
        return cluster.blocks().contains(hit.getBlockPos());
    }
}