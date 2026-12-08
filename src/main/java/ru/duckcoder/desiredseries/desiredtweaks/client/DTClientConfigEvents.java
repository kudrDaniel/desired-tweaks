package ru.duckcoder.desiredseries.desiredtweaks.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.LevelBlockAccess;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.DangerSenseConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.List;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTClientConfigEvents {
    public static OreHighlightConfig ORE_CONFIG = OreHighlightConfig.parse(List.of());

    public static DangerSenseConfig DANGER_CONFIG = DangerSenseConfig.parse(List.of());

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.shouldUpdateStaticData()) {
            LevelBlockAccess.clearSnapshotCache();
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LevelBlockAccess.clearSnapshotCache();
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == DTServerConfig.SPEC) {
            reloadConfig();
        }
    }

    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == DTServerConfig.SPEC) {
            reloadConfig();
        }
    }

    private static void reloadConfig() {
        try {
            ORE_CONFIG = OreHighlightConfig.parse(DTServerConfig.ORE_RULES.get());
        } catch (Exception e) {
            DesiredTweaks.LOGGER
                    .error("Failed to parse OreHighlightConfig! Please check your config file for syntax errors.", e);
        }

        try {
            DANGER_CONFIG = DangerSenseConfig.parse(DTServerConfig.DANGER_SENSE_BLOCKS.get());
        } catch (Exception e) {
            DesiredTweaks.LOGGER
                    .error("Failed to parse DangerSenseConfig! Please check your config file for syntax errors.", e);
        }
    }
}