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

/**
 * Регистрация предметов. Пока один — пульсирующий осколок эха,
 * который используется как brewing-ингредиент.
 */
public final class DPItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DesiredTweaks.MOD_ID);

    public static final DeferredItem<Item> PULSATING_ECHO_SHARD = ITEMS.registerSimpleItem(
            "pulsating_echo_shard",
            () -> new Item.Properties()
                    .rarity(Rarity.UNCOMMON)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    private DPItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(DPItems::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PULSATING_ECHO_SHARD);
        }
    }
}