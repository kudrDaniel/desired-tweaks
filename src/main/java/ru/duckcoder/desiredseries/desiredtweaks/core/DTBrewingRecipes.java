package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

/**
 * Brewing-рецепты.
 *
 * <p>
 * Схема:
 * <ul>
 * <li>{@code awkward + pulsating_echo_shard → echo_location};</li>
 * <li>{@code echo_location + redstone → long_echo_location};</li>
 * <li>{@code echo_location + glowstone → strong_echo_location};</li>
 * <li>{@code echo_location + fermented_spider_eye → deafness};</li>
 * <li>{@code long_echo_location + fermented_spider_eye → long_deafness};</li>
 * <li>{@code strong_echo_location + fermented_spider_eye → strong_deafness}.</li>
 * </ul>
 */
public final class DTBrewingRecipes {
    private DTBrewingRecipes() {
    }

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();

        builder.addStartMix(DTItems.PULSATING_ECHO_SHARD.get(), DTPotions.ECHO_LOCATION);

        builder.addMix(DTPotions.ECHO_LOCATION, Items.REDSTONE, DTPotions.LONG_ECHO_LOCATION);
        builder.addMix(DTPotions.ECHO_LOCATION, Items.GLOWSTONE_DUST, DTPotions.STRONG_ECHO_LOCATION);

        builder.addMix(DTPotions.ECHO_LOCATION, Items.FERMENTED_SPIDER_EYE, DTPotions.DEAFNESS);
        builder.addMix(DTPotions.LONG_ECHO_LOCATION, Items.FERMENTED_SPIDER_EYE, DTPotions.LONG_DEAFNESS);
        builder.addMix(DTPotions.STRONG_ECHO_LOCATION, Items.FERMENTED_SPIDER_EYE, DTPotions.STRONG_DEAFNESS);

        builder.addStartMix(DTItems.GLACIAL_BARB.get(), DTPotions.DANGER_SENSE);
        builder.addMix(DTPotions.DANGER_SENSE, Items.REDSTONE, DTPotions.LONG_DANGER_SENSE);
        builder.addMix(DTPotions.DANGER_SENSE, Items.GLOWSTONE_DUST, DTPotions.STRONG_DANGER_SENSE);

    }
}