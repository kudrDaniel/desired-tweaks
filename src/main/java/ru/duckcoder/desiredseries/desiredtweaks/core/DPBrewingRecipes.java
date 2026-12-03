package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

/**
 * Brewing-рецепты (в 26.2 — только кодом, datagen нет).
 *
 * <p>Схема:
 * <ul>
 *   <li>{@code awkward + pulsating_echo_shard → echo_location} (start mix;
 *       заодно регистрирует {@code water + pulsating_echo_shard → mundane});</li>
 *   <li>{@code echo_location + redstone → long_echo_location};</li>
 *   <li>{@code echo_location + glowstone → strong_echo_location};</li>
 *   <li>{@code echo_location + fermented_spider_eye → deafness};</li>
 *   <li>{@code long_echo_location + fermented_spider_eye → long_deafness};</li>
 *   <li>{@code strong_echo_location + fermented_spider_eye → strong_deafness}.</li>
 * </ul>
 */
public final class DPBrewingRecipes {

    private DPBrewingRecipes() {}

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();

        builder.addStartMix(DPItems.PULSATING_ECHO_SHARD.get(), DPPotions.ECHO_LOCATION);

        builder.addMix(DPPotions.ECHO_LOCATION,        Items.REDSTONE,           DPPotions.LONG_ECHO_LOCATION);
        builder.addMix(DPPotions.ECHO_LOCATION,        Items.GLOWSTONE_DUST,     DPPotions.STRONG_ECHO_LOCATION);

        builder.addMix(DPPotions.ECHO_LOCATION,        Items.FERMENTED_SPIDER_EYE, DPPotions.DEAFNESS);
        builder.addMix(DPPotions.LONG_ECHO_LOCATION,   Items.FERMENTED_SPIDER_EYE, DPPotions.LONG_DEAFNESS);
        builder.addMix(DPPotions.STRONG_ECHO_LOCATION, Items.FERMENTED_SPIDER_EYE, DPPotions.STRONG_DEAFNESS);
    }
}