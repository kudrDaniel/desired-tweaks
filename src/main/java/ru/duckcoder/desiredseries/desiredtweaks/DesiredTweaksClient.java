package ru.duckcoder.desiredseries.desiredtweaks;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import ru.duckcoder.desiredseries.desiredtweaks.client.CustomConfigurationSectionScreen;

@Mod(value = DesiredTweaks.MOD_ID, dist = Dist.CLIENT)
public class DesiredTweaksClient {
    public DesiredTweaksClient(ModContainer container) {
        // Регистрируем кастомную фабрику
        container.registerExtensionPoint(IConfigScreenFactory.class, (mc, parent) -> 
            new ConfigurationScreen(container, parent, (a, b, c, d) -> 
                new CustomConfigurationSectionScreen(a, b, c, d)
            )
        );
    }
}