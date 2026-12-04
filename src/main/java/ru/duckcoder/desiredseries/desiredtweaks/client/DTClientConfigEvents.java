package ru.duckcoder.desiredseries.desiredtweaks.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.List;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public class DTClientConfigEvents {
    public static OreHighlightConfig ORE_CONFIG = OreHighlightConfig.parse(List.of());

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
            DesiredTweaks.LOGGER.error("Failed to parse OreHighlightConfig! Please check your config file for syntax errors.", e);
            // Если конфиг сломан, оставляем предыдущий рабочий ORE_CONFIG, чтобы игра не упала
        }
    }
}