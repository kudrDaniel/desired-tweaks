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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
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
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .createRenderSetup());

    private static final Map<UUID, DangerSenseService> SERVICES = new HashMap<>();
    private static final List<BlockPos> PENDING_BLOCK_CHECKS = new ArrayList<>();
    private static ResourceKey<Level> lastDimension = null;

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

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            PENDING_BLOCK_CHECKS.clear();
            return;
        }

        MobEffectInstance effect = player.getEffect(DTEffects.DANGER_SENSE);
        if (effect == null) {
            PENDING_BLOCK_CHECKS.clear();
            return;
        }

        Level level = player.level();
        ResourceKey<Level> currentDim = level.dimension();
        if (lastDimension != currentDim) {
            SERVICES.clear();
            PENDING_BLOCK_CHECKS.clear();
            lastDimension = currentDim;
        }

        long tick = level.getGameTime();
        float clarity = DTAudioHandler.getDangerSenseClarity(tick);
        if (clarity <= 0.01f) {
            PENDING_BLOCK_CHECKS.clear();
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
        if (result.clusters().isEmpty())
            return;

        Camera camera = mc.gameRenderer.mainCamera();
        Frustum frustum = camera.getCullFrustum();
        Vec3 cameraPos = camera.position();
        Vec3 eyePos = player.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        Quaternionf cameraRot = camera.rotation();
        PoseStack poseStack = event.getPoseStack();

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float exactTicks = tick + partialTick;
        double densityMult = DTClientConfig.DANGER_PARTICLE_DENSITY.get();

        double spread = amplifier > 0 ? 0.25 : 0.65;

        List<AABB> entityBoxes = new ArrayList<>();
        AABB searchBox = player.getBoundingBox().inflate(scanRadius);
        for (net.minecraft.world.entity.Entity entity : level.getEntities(player, searchBox,
                e -> e instanceof net.minecraft.world.entity.LivingEntity && e.isAlive())) {
            entityBoxes.add(entity.getBoundingBox());
        }
        if (!mc.options.getCameraType().isFirstPerson()) {
            entityBoxes.add(player.getBoundingBox());
        }

        for (DangerCluster cluster : result.clusters()) {
            AABB inflatedBounds = cluster.bounds().inflate(spread + 0.5);
            if (frustum != null && !frustum.isVisible(inflatedBounds))
                continue;

            Vec3 closestPoint = clampToAABB(eyePos, cluster.bounds());
            double distance = eyePos.distanceTo(closestPoint);

            boolean visibleThroughWall = distance <= wallRadius;
            if (!visibleThroughWall && distance > visionRadius)
                continue;

            List<BlockPos> candidateBlocks = new ArrayList<>(cluster.blocks().size());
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
            if (candidateBlocks.isEmpty())
                continue;

            if (candidateBlocks.size() > 24) {
                candidateBlocks.sort(Comparator.comparingDouble(
                        p -> eyePos.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)));
                candidateBlocks = candidateBlocks.subList(0, 24);
            }

            BlockPos nearestBlock = candidateBlocks.get(0);
            if (!visibleThroughWall && !hasLineOfSight(level, player, eyePos, nearestBlock, cluster)) {
                continue;
            }

            double activeRadius = visibleThroughWall ? Math.max(1.0, wallRadius) : visionRadius;
            double falloff = Mth.clamp(1.0 - (distance / activeRadius), 0.15, 1.0);
            int particlesPerBlock = Math.max(1, (int) Math.round(3.5 * densityMult));

            final List<BlockPos> blocksToRender = candidateBlocks;

            poseStack.pushPose();
            poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

            event.getSubmitNodeCollector().submitCustomGeometry(poseStack, DANGER_CLOUD_TYPE, (pose, consumer) -> {
                Matrix4f matrix = pose.pose();

                for (BlockPos pos : blocksToRender) {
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

                        int alpha = (int) Math.round(165.0 * falloff * lifeWave * clarity);
                        if (alpha < 6)
                            continue;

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