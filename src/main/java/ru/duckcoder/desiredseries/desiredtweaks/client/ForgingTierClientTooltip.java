package ru.duckcoder.desiredseries.desiredtweaks.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import ru.duckcoder.desiredseries.desiredtweaks.forging.AnvilForgingTier;

public final class ForgingTierClientTooltip implements ClientTooltipComponent {
    private static final String FILLED_SYMBOL = "◆";
    private static final String EMPTY_SYMBOL = "◇";

    private final Component formattedBar;

    public record Data(int tier) implements TooltipComponent {}

    public ForgingTierClientTooltip(Data data) {
        int tier = Math.max(1, Math.min(data.tier(), AnvilForgingTier.MAX_TIER));
        int filledColor = AnvilForgingTier.colorForTier(tier);
        int emptyColor = AnvilForgingTier.EMPTY_DIAMOND_RGB;

        MutableComponent line = Component.empty();
        for (int i = 0; i < AnvilForgingTier.MAX_TIER; i++) {
            if (i > 0) {
                line.append(Component.literal(" "));
            }
            if (i < tier) {
                line.append(Component.literal(FILLED_SYMBOL).withStyle(Style.EMPTY.withColor(filledColor)));
            } else {
                line.append(Component.literal(EMPTY_SYMBOL).withStyle(Style.EMPTY.withColor(emptyColor)));
            }
        }
        this.formattedBar = line;
    }

    @Override
    public int getHeight(Font font) {
        return font.lineHeight + 2;
    }

    @Override
    public int getWidth(Font font) {
        return font.width(this.formattedBar);
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        graphics.text(font, this.formattedBar, x, y + 1, 0xFFFFFFFF, true);
    }
}
