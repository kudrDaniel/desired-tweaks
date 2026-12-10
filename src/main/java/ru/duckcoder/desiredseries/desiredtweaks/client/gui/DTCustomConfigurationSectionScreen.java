package ru.duckcoder.desiredseries.desiredtweaks.client.gui;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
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
    protected @Nullable Element createSection(final String key, final UnmodifiableConfig subconfig, final UnmodifiableConfig subsection) {
        if (subconfig.isEmpty()) return null;
        String sectionKey = getTranslationKey(key);
        Component buttonLabel = Component.translatableWithFallback(
                sectionKey + ".button",
                Component.translatable("neoforge.configuration.uitext.sectiontext").getString()
        );
        return new Element(
                Component.translatable("neoforge.configuration.uitext.section", getTranslationComponent(key)),
                getTooltipComponent(key, null),
                Button.builder(
                        Component.translatable("neoforge.configuration.uitext.section", buttonLabel),
                        button -> minecraft.gui.setScreen(sectionCache.computeIfAbsent(key,
                                k -> new DTCustomConfigurationSectionScreen(
                                        context, this, subconfig.valueMap(), key, subsection.entrySet(), Component.translatable(sectionKey)
                                ).rebuild()))
                )
                        .tooltip(Tooltip.create(getTooltipComponent(key, null)))
                        .width(Button.DEFAULT_WIDTH)
                        .build(),
                false
        );
    }

    @Override
    @Nullable
    protected <T> Element createList(final String key, final ModConfigSpec.ListValueSpec spec, final ModConfigSpec.ConfigValue<List<T>> list) {
        if (key.equals("oreHighlightTree")) {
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