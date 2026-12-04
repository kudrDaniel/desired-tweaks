package ru.duckcoder.desiredseries.desiredtweaks.client.gui;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen;
import net.neoforged.neoforge.common.ModConfigSpec;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class DTCustomConfigurationSectionScreen extends ConfigurationSectionScreen {

    public DTCustomConfigurationSectionScreen(Screen parent, ModConfig.Type type, ModConfig modConfig, Component title) {
        super(parent, type, modConfig, title);
    }

    public DTCustomConfigurationSectionScreen(Context parentContext, Screen parent, Map<String, Object> valueSpecs, String key, Set<? extends UnmodifiableConfig.Entry> entrySet, Component title) {
        super(parentContext, parent, valueSpecs, key, entrySet, title);
    }

    @Override
    @Nullable
    protected <T> Element createList(final String key, final ModConfigSpec.ListValueSpec spec, final ModConfigSpec.ConfigValue<List<T>> list) {
        if (key.equals("oreHighlightTree")) {
            // Кастуем к нужному типу, так как мы точно знаем, что это список строк
            @SuppressWarnings("unchecked")
            ModConfigSpec.ConfigValue<List<? extends String>> stringList = (ModConfigSpec.ConfigValue<List<? extends String>>) (Object) list;
            
            return new Element(
                    Component.translatable(getTranslationKey(key)), // Заголовок слева
                    getTooltipComponent(key, null),
                    Button.builder(Component.translatable("desiredtweaks.configuration.edit_ore_rules"), button -> {
                        minecraft.gui.setScreen(new DTOreRulesEditorScreen(this, stringList));
                    }).build(),
                    false
            );
        }
        return super.createList(key, spec, list);
    }
}