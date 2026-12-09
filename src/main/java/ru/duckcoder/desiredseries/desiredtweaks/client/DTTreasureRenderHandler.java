package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Matrix4f;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.perception.TreasureTrailCalculator;
import ru.duckcoder.desiredseries.desiredtweaks.perception.TreasureTrailCalculator.FootstepPoint;
import ru.duckcoder.desiredseries.desiredtweaks.perception.TreasureTrailCalculator.TreasureTarget;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTTreasureRenderHandler {
    private static final Identifier FOOTSTEP_TEXTURE = Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID,
            "textures/particle/ghost_footstep.png");

    private static final double STEP_INTERVAL_TICKS = 14.0;
    private static final double STEP_LIFETIME_TICKS = 28.0;
    private static final double TRAIL_PAUSE_TICKS = 40.0;

    public static final RenderType TREASURE_FOOTSTEPS_TYPE = RenderType.create(
            "treasure_footsteps",
            RenderSetup.builder(DTClientSetup.TREASURE_FOOTSTEPS)
                    .withTexture("Sampler0", FOOTSTEP_TEXTURE,
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,
                                    AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, false))
                    .useLightmap()
                    .createRenderSetup());

    private static final Map<TreasureTarget, BlockPos> BURIED_CHEST_POSITIONS = new HashMap<>();
    private static final Set<TreasureTarget> COMPLETED_TREASURES = new HashSet<>();

    private static List<FootstepPoint> cachedSteps = List.of();
    private static TreasureTarget cachedTarget = null;
    private static long trailCreatedTick = Long.MIN_VALUE;
    private static ResourceKey<Level> lastDimension = null;

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetState();
    }

    private static void resetState() {
        BURIED_CHEST_POSITIONS.clear();
        COMPLETED_TREASURES.clear();
        cachedSteps = List.of();
        cachedTarget = null;
        trailCreatedTick = Long.MIN_VALUE;
        lastDimension = null;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide())
            return;

        BlockPos pos = event.getPos();
        if (!(event.getLevel().getBlockState(pos).getBlock() instanceof ChestBlock))
            return;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return;

        findHeldTreasureTarget(player).ifPresent(target -> {
            BlockPos chestPos = BURIED_CHEST_POSITIONS.get(target);
            if (chestPos != null
                    && pos.getY() == chestPos.getY()
                    && Math.abs(pos.getX() - chestPos.getX()) <= 1
                    && Math.abs(pos.getZ() - chestPos.getZ()) <= 1) {
                COMPLETED_TREASURES.add(target);
            }
        });
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        if (!DTClientConfig.TREASURE_FOOTSTEPS_ENABLED.get()) {
            clearActiveTrail();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            clearActiveTrail();
            return;
        }

        Level level = player.level();
        ResourceKey<Level> currentDim = level.dimension();
        if (lastDimension != currentDim) {
            resetState();
            lastDimension = currentDim;
        }

        Optional<TreasureTarget> targetOpt = findHeldTreasureTarget(player);
        if (targetOpt.isEmpty()) {
            clearActiveTrail();
            return;
        }

        TreasureTarget target = targetOpt.get();
        if (COMPLETED_TREASURES.contains(target)) {
            clearActiveTrail();
            return;
        }

        int maxRadius = DTClientConfig.TREASURE_FOOTSTEPS_RADIUS.get();
        double dx = target.centerX() - player.getX();
        double dz = target.centerZ() - player.getZ();
        if (dx * dx + dz * dz > (double) maxRadius * maxRadius) {
            clearActiveTrail();
            return;
        }

        if (!isTreasureStillBuried(level, target, player.getBlockY())) {
            COMPLETED_TREASURES.add(target);
            return;
        }

        long currentTick = level.getGameTime();
        double trailDurationTicks = cachedSteps.isEmpty()
                ? 0.0
                : (cachedSteps.size() - 1) * STEP_INTERVAL_TICKS + STEP_LIFETIME_TICKS + TRAIL_PAUSE_TICKS;

        boolean needRebuild = cachedTarget == null
                || !cachedTarget.equals(target)
                || cachedSteps.isEmpty()
                || (currentTick - trailCreatedTick) >= trailDurationTicks;

        if (needRebuild) {
            cachedSteps = TreasureTrailCalculator.buildTrail(
                    player.getX(), player.getZ(), player.getYRot(), target, maxRadius);
            cachedTarget = target;
            trailCreatedTick = currentTick;
        }

        List<FootstepPoint> steps = cachedSteps;
        if (steps.isEmpty())
            return;

        Vec3 cameraPos = mc.gameRenderer.mainCamera().position();
        PoseStack poseStack = event.getPoseStack();

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float exactTicks = currentTick + partialTick;
        int rgb = DTClientConfig.TREASURE_FOOTSTEPS_COLOR.get().rgb() & 0xFFFFFF;

        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        event.getSubmitNodeCollector().submitCustomGeometry(poseStack, TREASURE_FOOTSTEPS_TYPE, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            int baseY = player.getBlockY();

            for (FootstepPoint step : steps) {
                double age = (exactTicks - trailCreatedTick) - step.index() * STEP_INTERVAL_TICKS;
                if (age < 0.0 || age >= STEP_LIFETIME_TICKS) {
                    continue;
                }

                double surfaceY = findSurfaceY(level, step.x(), baseY, step.z());
                if (Double.isNaN(surfaceY))
                    continue;

                float fadeIn = (float) Mth.clamp(age / 2.0, 0.0, 1.0);
                float fadeOut = (float) Mth.clamp(1.0 - (age / STEP_LIFETIME_TICKS), 0.0, 1.0);
                float baseAlpha = fadeIn * fadeOut;

                int alpha = Mth.clamp((int) Math.round(baseAlpha * 235.0), 0, 255);
                if (alpha < 6)
                    continue;

                int color = (alpha << 24) | rgb;
                renderFootstepQuad(consumer, matrix,
                        (float) step.x(), (float) (surfaceY + 0.08), (float) step.z(),
                        step.yawRadians(), step.leftFoot(), 0.14f, 0.22f, color);
            }
        });

        poseStack.popPose();
    }

    private static Optional<TreasureTarget> findHeldTreasureTarget(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Items.FILLED_MAP))
                continue;

            MapDecorations decorations = stack.get(DataComponents.MAP_DECORATIONS);
            if (decorations == null)
                continue;

            for (MapDecorations.Entry entry : decorations.decorations().values()) {
                if (entry.type().is(MapDecorationTypes.RED_X)) {
                    return Optional.of(new TreasureTarget(Mth.floor(entry.x()), Mth.floor(entry.z())));
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isTreasureStillBuried(Level level, TreasureTarget target, int playerY) {
        BlockPos knownChest = BURIED_CHEST_POSITIONS.get(target);
        if (knownChest != null) {
            if (!level.isLoaded(knownChest)) {
                return true;
            }
            return level.getBlockState(knownChest).getBlock() instanceof ChestBlock;
        }

        int chunkX = target.blockX() >> 4;
        int chunkZ = target.blockZ() >> 4;
        if (!level.hasChunk(chunkX, chunkZ)) {
            return true;
        }

        int minY = Math.max(level.getMinY(), Math.min(level.getSeaLevel() - 20, playerY - 14));
        int maxY = Math.min(level.getMaxY() - 1, Math.max(level.getSeaLevel() + 12, playerY + 12));
        // Ищем снизу вверх: самый нижний сундук в столбце — настоящий зарытый клад, а
        // не сундук, поставленный игроком сверху
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            cursor.set(target.blockX(), y, target.blockZ());
            if (level.getBlockState(cursor).getBlock() instanceof ChestBlock) {
                BURIED_CHEST_POSITIONS.put(target, cursor.immutable());
                return true;
            }
        }
        return true;
    }

    private static double findSurfaceY(Level level, double worldX, int referenceY, double worldZ) {
        int bx = Mth.floor(worldX);
        int bz = Mth.floor(worldZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 3; dy >= -6; dy--) {
            int y = referenceY + dy;
            pos.set(bx, y, bz);
            if (!level.isLoaded(pos))
                continue;
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.WATER)) {
                BlockState above = level.getBlockState(pos.above());
                if (above.isAir() && above.getFluidState().isEmpty()) {
                    return y + 1.0;
                }
            }
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double topY = y + shape.max(Direction.Axis.Y);
                BlockState above = level.getBlockState(pos.above());
                if (above.getCollisionShape(level, pos.above()).isEmpty()) {
                    return topY;
                }
            }
        }
        return Double.NaN;
    }

    private static void renderFootstepQuad(VertexConsumer consumer, Matrix4f matrix,
            float cx, float cy, float cz,
            float yaw, boolean mirrorX,
            float halfW, float halfL, int color) {
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        float[] lx = { -halfW, halfW, halfW, -halfW };
        float[] lz = { -halfL, -halfL, halfL, halfL };
        float uLeft = mirrorX ? 1.0f : 0.0f;
        float uRight = mirrorX ? 0.0f : 1.0f;
        float[] u = { uLeft, uRight, uRight, uLeft };
        float[] v = { 1.0f, 1.0f, 0.0f, 0.0f };
        for (int i = 0; i < 4; i++) {
            float rx = lx[i] * cos + lz[i] * sin;
            float rz = -lx[i] * sin + lz[i] * cos;
            consumer.addVertex(matrix, cx + rx, cy, cz + rz)
                    .setUv(u[i], v[i])
                    .setColor(color)
                    .setLight(15728880);
        }
    }

    private static void clearActiveTrail() {
        cachedSteps = List.of();
        cachedTarget = null;
        trailCreatedTick = Long.MIN_VALUE;
    }
}