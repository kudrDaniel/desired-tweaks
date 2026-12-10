package ru.duckcoder.desiredseries.desiredtweaks.client;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.forging.AnvilForgingTier;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID, value = Dist.CLIENT)
public final class DTForgingTooltipHandler {
    private DTForgingTooltipHandler() {}

    @SubscribeEvent
    public static void onGatherTooltipComponents(RenderTooltipEvent.GatherComponents event) {
        if (!DTClientConfig.ANVIL_FORGING_INDICATOR_ENABLED.get()) {
            return;
        }

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }

        int repairCost = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
        int tier = AnvilForgingTier.fromRepairCost(repairCost);
        if (tier <= 0) {
            return;
        }

        var elements = event.getTooltipElements();
        int insertIndex = elements.isEmpty() ? 0 : 1;
        elements.add(insertIndex, Either.right(new ForgingTierClientTooltip.Data(tier)));
    }
}
