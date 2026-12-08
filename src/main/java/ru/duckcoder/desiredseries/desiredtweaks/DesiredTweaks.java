package ru.duckcoder.desiredseries.desiredtweaks;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import ru.duckcoder.desiredseries.desiredtweaks.client.DTClientConfig;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTBrewingRecipes;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTItems;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTPotions;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTRecipeSerializers;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;

@Mod(DesiredTweaks.MOD_ID)
public class DesiredTweaks {
    public static final String MOD_ID = "desiredtweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DesiredTweaks(IEventBus modEventBus, ModContainer modContainer) {
        DTEffects.register(modEventBus);
        DTPotions.register(modEventBus);
        DTItems.register(modEventBus);
        DTRecipeSerializers.register(modEventBus);

        NeoForge.EVENT_BUS.register(DTBrewingRecipes.class);

        modContainer.registerConfig(ModConfig.Type.SERVER, DTServerConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, DTClientConfig.SPEC);
    }
}