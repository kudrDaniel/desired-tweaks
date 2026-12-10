package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;

import net.neoforged.fml.ModList;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.compat.IrisCompat;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTClientSetup {
        public static final RenderPipeline LINES_NO_DEPTH = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID, "pipeline/lines_no_depth"))
                        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                        .build();

        public static final RenderPipeline BLOCK_XRAY = RenderPipeline.builder(RenderPipelines.BLOCK_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID, "pipeline/block_xray"))
                        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .build();

        public static final RenderPipeline DANGER_CLOUD = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID, "pipeline/danger_cloud"))
                        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .withCull(false)
                        .build();

        public static final RenderPipeline DANGER_CLOUD_SENSE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID,
                                        "pipeline/danger_cloud_sense"))
                        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .withCull(false)
                        .build();

        public static final RenderPipeline TREASURE_FOOTSTEPS = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID,
                                        "pipeline/treasure_footsteps"))
                        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .withCull(false)
                        .build();

        @SubscribeEvent
        public static void registerPipelines(RegisterRenderPipelinesEvent event) {
                event.registerPipeline(LINES_NO_DEPTH);
                event.registerPipeline(BLOCK_XRAY);
                event.registerPipeline(DANGER_CLOUD);
                event.registerPipeline(DANGER_CLOUD_SENSE);
                event.registerPipeline(TREASURE_FOOTSTEPS);

                if (ModList.get().isLoaded("iris")) {
                        IrisCompat.registerPipelines();
                }
        }

        @SubscribeEvent
        public static void onAddReloadListeners(AddClientReloadListenersEvent event) {
                event.addListener(
                                Identifier.fromNamespaceAndPath(DesiredTweaks.MOD_ID, "ore_model_cache_cleaner"),
                                (ResourceManagerReloadListener) resourceManager -> DTOreRenderHandler
                                                .clearModelCache());
        }

        @SubscribeEvent
        public static void registerTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
                event.register(ForgingTierClientTooltip.Data.class, ForgingTierClientTooltip::new);
        }
}