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
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.audio.DTAudioHandler;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.*;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTDangerRenderHandler {
    private static final Identifier WISP_TEXTURE = Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID,
            "textures/particle/danger_wisp.png");

    public static final RenderType DANGER_CLOUD_TYPE = RenderType.create(
            "danger_cloud",
            RenderSetup.builder(DTClientSetup.DANGER_CLOUD)
                    .withTexture("Sampler0", WISP_TEXTURE,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, false))
                    .useLightmap()
                    .sortOnUpload()
                    .createRenderSetup());

    private static final Map<UUID, DangerSenseService> SERVICES = new HashMap<>();
    private static final List<BlockPos> PENDING_BLOCK_CHECKS = new ArrayList<>();
    private static ResourceKey<Level> lastDimension = null;

    private static final Map<BlockPos, Float> BLOCK_FADE = new HashMap<>();
    private static final Map<BlockPos, Double> BLOCK_LAST_FALLOFF = new HashMap<>();

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide())
            return;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.hasEffect(DTEffects.DANGER_SENSE))
            return;

        BlockPos clicked = event.getPos();
        PENDING_BLOCK_CHECKS.add(clicked);
        if (event.getFace() != null) {
            PENDING_BLOCK_CHECKS.add(clicked.relative(event.getFace()));
        }
    }

    private record RenderBlockEntry(BlockPos pos, double falloff, float alphaMult) {
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            resetClientState();
            return;
        }

        MobEffectInstance effect = player.getEffect(DTEffects.DANGER_SENSE);
        if (effect == null) {
            PENDING_BLOCK_CHECKS.clear();
            BLOCK_FADE.clear();
            BLOCK_LAST_FALLOFF.clear();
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
            PENDING_BLOCK_CHECKS.clear();
            BLOCK_FADE.clear();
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
            return;
        }

        Camera camera = mc.gameRenderer.mainCamera();
        Frustum frustum = camera.getCullFrustum();
        Vec3 cameraPos = camera.position();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 eyePos = player.getEyePosition(partialTick);
        Quaternionf cameraRot = camera.rotation();
        PoseStack poseStack = event.getPoseStack();

        float exactTicks = tick + partialTick;
        double densityMult = DTClientConfig.DANGER_PARTICLE_DENSITY.get();
        double spread = amplifier > 0 ? 0.25 : 0.65;

        Map<BlockPos, Double> visibleFalloffMap = new HashMap<>();

        for (DangerCluster cluster : result.clusters()) {
            Vec3 closestPoint = clampToAABB(eyePos, cluster.bounds());
            double distance = eyePos.distanceTo(closestPoint);
            boolean visibleThroughWall = distance <= wallRadius;
            if (!visibleThroughWall && distance > visionRadius) {
                continue;
            }

            AABB inflatedBounds = cluster.bounds().inflate(spread + 0.5);
            if (frustum != null && !frustum.isVisible(inflatedBounds)) {
                continue;
            }

            List<BlockPos> candidateBlocks = new ArrayList<>(Math.min(cluster.blocks().size(), 64));
            for (BlockPos pos : cluster.blocks()) {
                if (level.isLoaded(pos)) {
                    var snapOpt = access.sample(pos);
                    if (snapOpt.isPresent() && DangerSenseService.isDangerousBlock(
                            pos, snapOpt.get(), access,
                            DTClientConfigEvents.DANGER_CONFIG, DTClientConfigEvents.ORE_CONFIG)) {
                        candidateBlocks.add(pos);
                    }
                }
            }
            if (candidateBlocks.isEmpty()) {
                continue;
            }

            if (candidateBlocks.size() > 24) {
                candidateBlocks.sort(Comparator.comparingDouble(
                        p -> eyePos.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)));
                candidateBlocks = candidateBlocks.subList(0, 24);
            }

            BlockPos nearestBlock = candidateBlocks.get(0);
            boolean lineOfSight = distance <= visionRadius
                    && hasLineOfSight(level, player, eyePos, nearestBlock, cluster);

            if (!lineOfSight && !visibleThroughWall) {
                continue;
            }

            double wallRadiusSq = (double) wallRadius * wallRadius;
            for (BlockPos pos : candidateBlocks) {
                double blockDistSq = eyePos.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                if (!lineOfSight && blockDistSq > wallRadiusSq) {
                    continue;
                }

                double blockDist = Math.sqrt(blockDistSq);
                double activeRadius = lineOfSight ? Math.max(1.0, visionRadius) : Math.max(1.0, wallRadius);
                double falloff = Mth.clamp(1.0 - (blockDist / activeRadius), 0.15, 1.0);
                visibleFalloffMap.put(pos, falloff);
            }
        }

        float deltaSeconds = mc.getDeltaTracker().getGameTimeDeltaTicks() * 0.05f;
        float fadeInStep = Math.max(0.0001f, deltaSeconds / 1.35f);
        float fadeOutStep = Math.max(0.0001f, deltaSeconds / 1.65f);

        List<RenderBlockEntry> entriesToRender = new ArrayList<>(visibleFalloffMap.size() + BLOCK_FADE.size());

        for (Map.Entry<BlockPos, Double> entry : visibleFalloffMap.entrySet()) {
            BlockPos pos = entry.getKey();
            double falloff = entry.getValue();
            BLOCK_LAST_FALLOFF.put(pos, falloff);

            float prev = BLOCK_FADE.getOrDefault(pos, 0.0f);
            float next = Math.min(1.0f, prev + fadeInStep);
            BLOCK_FADE.put(pos, next);

            float smoothNext = next * next * (3.0f - 2.0f * next);
            entriesToRender.add(new RenderBlockEntry(pos, falloff, smoothNext));
        }

        var fadeIt = BLOCK_FADE.entrySet().iterator();
        while (fadeIt.hasNext()) {
            Map.Entry<BlockPos, Float> entry = fadeIt.next();
            BlockPos pos = entry.getKey();
            if (visibleFalloffMap.containsKey(pos)) {
                continue;
            }

            float next = entry.getValue() - fadeOutStep;
            if (next <= 0.005f) {
                fadeIt.remove();
                BLOCK_LAST_FALLOFF.remove(pos);
            } else {
                entry.setValue(next);
                double lastFalloff = BLOCK_LAST_FALLOFF.getOrDefault(pos, 0.25);
                float smoothNext = next * next * (3.0f - 2.0f * next);
                entriesToRender.add(new RenderBlockEntry(pos, lastFalloff, smoothNext));
            }
        }

        if (entriesToRender.isEmpty()) {
            return;
        }

        List<AABB> entityBoxes = new ArrayList<>();
        AABB searchBox = player.getBoundingBox().inflate(scanRadius);
        for (Entity entity : level.getEntities(player, searchBox,
                e -> e instanceof LivingEntity && e.isAlive())) {
            entityBoxes.add(entity.getBoundingBox());
        }
        if (!mc.options.getCameraType().isFirstPerson()) {
            entityBoxes.add(player.getBoundingBox());
        }

        int particlesPerBlock = Math.max(1, (int) Math.round(3.5 * densityMult));

        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        event.getSubmitNodeCollector().submitCustomGeometry(poseStack, DANGER_CLOUD_TYPE, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();

            for (RenderBlockEntry entry : entriesToRender) {
                BlockPos pos = entry.pos();
                double falloff = entry.falloff();
                float blockFade = entry.alphaMult();

                Random blockRng = new Random(pos.asLong() * 31L + 17L);

                double minX = pos.getX() - spread;
                double maxX = pos.getX() + 1.0 + spread;
                double minY = pos.getY() - spread * 0.5;
                double maxY = pos.getY() + 1.0 + spread * 0.5;
                double minZ = pos.getZ() - spread;
                double maxZ = pos.getZ() + 1.0 + spread;

                for (int i = 0; i < particlesPerBlock; i++) {
                    double seedX = blockRng.nextDouble();
                    double seedY = blockRng.nextDouble();
                    double seedZ = blockRng.nextDouble();
                    double phaseOffset = blockRng.nextDouble() * Math.PI * 2.0;
                    double speed = 0.045 + blockRng.nextDouble() * 0.035;
                    int frame = blockRng.nextInt(8);

                    double life = (exactTicks * speed + phaseOffset) % (Math.PI * 2.0);
                    float lifeWave = (float) (0.5 - 0.5 * Math.cos(life));
                    float floatY = (float) (Math.sin(life) * 0.18);

                    double px = Mth.lerp(seedX, minX, maxX);
                    double py = Mth.lerp(seedY, minY, maxY) + floatY;
                    double pz = Mth.lerp(seedZ, minZ, maxZ);

                    if (isOccludedByEntity(cameraPos, px, py, pz, entityBoxes)) {
                        continue;
                    }

                    int alpha = (int) Math.round(165.0 * falloff * lifeWave * clarity * blockFade);
                    if (alpha <= 5) {
                        continue;
                    }

                    int r = 225;
                    int g = (int) (35 + 30 * lifeWave);
                    int b = 42;
                    int color = (alpha << 24) | (r << 16) | (g << 8) | b;

                    float u0 = (frame % 4) * 0.25f;
                    float u1 = u0 + 0.25f;
                    float v0 = (frame / 4) * 0.5f;
                    float v1 = v0 + 0.5f;
                    float size = (0.22f + 0.14f * lifeWave) * (amplifier > 0 ? 0.85f : 1.05f);
                    renderBillboard(consumer, matrix, cameraRot,
                            (float) px, (float) py, (float) pz, size, color, u0, v0, u1, v1);
                }
            }
        });
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetClientState();
    }

    private static void resetClientState() {
        SERVICES.clear();
        PENDING_BLOCK_CHECKS.clear();
        BLOCK_FADE.clear();
        BLOCK_LAST_FALLOFF.clear();
        lastDimension = null;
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
            BlockPos nearestBlock, DangerCluster cluster) {
        Vec3 target = Vec3.atCenterOf(nearestBlock);
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) {
            return true;
        }
        return cluster.blocks().contains(hit.getBlockPos());
    }

    private static boolean isOccludedByEntity(Vec3 cameraPos, double px, double py, double pz, List<AABB> entityBoxes) {
        if (entityBoxes.isEmpty())
            return false;
        Vec3 particlePos = new Vec3(px, py, pz);
        for (AABB box : entityBoxes) {
            if (box.contains(particlePos) || box.clip(cameraPos, particlePos).isPresent()) {
                return true;
            }
        }
        return false;
    }

}