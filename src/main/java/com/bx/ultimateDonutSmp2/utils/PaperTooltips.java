package com.bx.ultimateDonutSmp2.utils;

import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

/**
 * Keeps long lines in the tooltip of an item whole. Since 26.4 Minecraft breaks every line that is wider than
 * 170 pixels, unless the item says that it shouldn't. Only Paper has an API for that, and older versions don't
 * need it, so there is nothing to do everywhere else.
 */
final class PaperTooltips {

    private static final String COMPONENTS = "io.papermc.paper.datacomponent.";

    private static Method setData;
    private static Object tooltipDisplay;
    private static Object wholeLines;

    static {
        try {
            Class<?> builder = Class.forName(COMPONENTS + "item.TooltipDisplay$Builder");
            Object settings = Class.forName(COMPONENTS + "item.TooltipDisplay").getMethod("tooltipDisplay").invoke(null);
            builder.getMethod("splitLines", boolean.class).invoke(settings, false);
            wholeLines = Class.forName(COMPONENTS + "DataComponentBuilder").getMethod("build").invoke(settings);
            tooltipDisplay = Class.forName(COMPONENTS + "DataComponentTypes").getField("TOOLTIP_DISPLAY").get(null);
            setData = ItemStack.class.getMethod(
                    "setData", Class.forName(COMPONENTS + "DataComponentType$Valued"), Object.class);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException notThere) {
            setData = null;
        }
    }

    private PaperTooltips() {
    }

    /** Takes away the item flags, so it comes before them. */
    static void keepLinesWhole(ItemStack item) {
        if (setData == null || item == null || item.getType().isAir()) {
            return;
        }
        try {
            setData.invoke(item, tooltipDisplay, wholeLines);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failed) {
            setData = null;
        }
    }
}
