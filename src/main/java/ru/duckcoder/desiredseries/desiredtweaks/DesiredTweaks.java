package ru.duckcoder.desiredseries.desiredtweaks;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPBrewingRecipes;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPEffects;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPItems;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPPotions;

@Mod(DesiredTweaks.MOD_ID)
public class DesiredTweaks {

    public static final String MOD_ID = "desiredtweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DesiredTweaks(IEventBus modEventBus, ModContainer modContainer) {
        DPEffects.register(modEventBus);
        DPPotions.register(modEventBus);
        DPItems.register(modEventBus);

        NeoForge.EVENT_BUS.register(DPBrewingRecipes.class);
    }
}