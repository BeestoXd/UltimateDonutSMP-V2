package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.object.ObjectContents;

/**
 * The picture in front of every amount of shards: {@code <shard>} in the scoreboard, in the lore of an
 * item and in a dialog.
 *
 * <p>It is the texture of Minecraft's amethyst shard in the shade that donutsmp.net gives it. Bedrock
 * players and everybody on Spigot get the symbol of the currency instead, because text can't have
 * pictures there.</p>
 */
public final class ShardIcon {

    public static final String TAG = "<shard>";

    private static final Key ATLAS = Key.key("minecraft", "items");
    private static final Key TEXTURE = Key.key("minecraft", "item/amethyst_shard");
    private static final TextColor SHADE = TextColor.color(0xDF7AF5);
    private static final String DEFAULT_SYMBOL = "&#A303F9\u2605";

    private ShardIcon() {
    }

    public static boolean isIn(String text) {
        return text != null && text.contains(TAG);
    }

    public static Component component() {
        ObjectComponent icon = Component.object(ObjectContents.sprite(ATLAS, TEXTURE)).color(SHADE);
        try {
            // What ViaBackwards shows to clients before 1.21.9. It has to be plain text for that.
            return icon.fallback(Component.text(ColorUtils.strip(symbol())));
        } catch (NoSuchMethodError olderServer) {
            return icon;
        }
    }

    /** The symbol of the shards in config.yml with its color, for where there is no picture. */
    static String symbol() {
        UltimateDonutSmp2 plugin = UltimateDonutSmp2.getInstance();
        CurrencyManager currency = plugin == null ? null : plugin.getCurrencyManager();
        return currency == null ? DEFAULT_SYMBOL : currency.coloredSymbol(CurrencyManager.CurrencyType.SHARDS);
    }
}
