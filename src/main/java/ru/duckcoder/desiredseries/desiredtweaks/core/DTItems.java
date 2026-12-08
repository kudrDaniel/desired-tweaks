package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

public final class DTItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DesiredTweaks.MOD_ID);

    public static final DeferredItem<Item> PULSATING_ECHO_SHARD = ITEMS.registerSimpleItem(
            "pulsating_echo_shard",
            () -> new Item.Properties()
                    .rarity(Rarity.UNCOMMON)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
    public static final DeferredItem<Item> GLACIAL_BARB = ITEMS.registerSimpleItem(
            "glacial_barb",
            () -> new Item.Properties()
                    .rarity(Rarity.UNCOMMON));

    private DTItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(DTItems::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PULSATING_ECHO_SHARD);
            event.accept(GLACIAL_BARB);
        }
    }
}