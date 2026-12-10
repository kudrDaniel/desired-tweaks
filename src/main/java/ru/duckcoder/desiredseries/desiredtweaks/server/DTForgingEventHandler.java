package ru.duckcoder.desiredseries.desiredtweaks.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AnvilCraftEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;
import ru.duckcoder.desiredseries.desiredtweaks.forging.AnvilForgingTier;

import java.lang.reflect.Field;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public final class DTForgingEventHandler {
    private static final Field ACCESS_FIELD = resolveAccessField();

    private DTForgingEventHandler() {
    }

    @SubscribeEvent
    public static void onAnvilCraftPost(AnvilCraftEvent.Post event) {
        if (!DTServerConfig.ANVIL_FORGING_PARTICLES_ENABLED.get()) {
            return;
        }

        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack output = event.getOutput();
        if (output.isEmpty()) {
            return;
        }

        int repairCost = output.getOrDefault(DataComponents.REPAIR_COST, 0);
        int tier = AnvilForgingTier.fromRepairCost(repairCost);
        if (tier <= 0) {
            return;
        }

        BlockPos anvilPos = resolveAnvilPosition(player);
        int rgb = AnvilForgingTier.colorForTier(tier);
        int sparkCount = 12 + tier * 3;

        double cx = anvilPos.getX() + 0.5;
        double cy = anvilPos.getY() + 1.05;
        double cz = anvilPos.getZ() + 0.5;

        DustColorTransitionOptions sparkOptions = new DustColorTransitionOptions(0xFFFDF0, rgb, 0.85f);
        serverLevel.sendParticles(
                sparkOptions,
                cx, cy, cz,
                sparkCount,
                0.24, 0.14, 0.24,
                0.05);
    }

    private static BlockPos resolveAnvilPosition(Player player) {
        if (player.containerMenu instanceof AnvilMenu anvilMenu && ACCESS_FIELD != null) {
            try {
                if (ACCESS_FIELD.get(anvilMenu) instanceof ContainerLevelAccess access) {
                    BlockPos found = access.evaluate((level, pos) -> pos).orElse(null);
                    if (found != null) {
                        return found;
                    }
                }
            } catch (IllegalAccessException ignored) {
            }
        }
        return player.blockPosition();
    }

    private static Field resolveAccessField() {
        for (Field field : ItemCombinerMenu.class.getDeclaredFields()) {
            if (ContainerLevelAccess.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }
}
