package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.BedrockScreens;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Dispatches an optional {@code COMMAND} override attached to a menu control button.
 *
 * <p>Supported formats:
 * <ul>
 *     <li>{@code shop} or {@code /shop} — runs as the clicking player</li>
 *     <li>{@code [player] warp shop} — runs as the clicking player</li>
 *     <li>{@code [console] dm open custom {player}} — runs from console</li>
 * </ul>
 * Both {@code {player}} and {@code %player%} expand to the clicking player's name.
 */
public final class MenuButtonCommand {

    public record ParsedCommand(boolean console, String command) {}

    private MenuButtonCommand() {}

    public static ParsedCommand parse(String raw, String playerName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String expanded = raw.trim();
        if (playerName != null) {
            expanded = expanded.replace("{player}", playerName).replace("%player%", playerName);
        }
        String lower = expanded.toLowerCase(Locale.ROOT);
        boolean console = false;
        String body = expanded;
        if (lower.startsWith("[console]")) {
            console = true;
            body = expanded.substring("[console]".length()).trim();
        } else if (lower.startsWith("[player]")) {
            body = expanded.substring("[player]".length()).trim();
        }
        if (body.startsWith("/")) {
            body = body.substring(1).trim();
        }
        if (body.isBlank()) {
            return null;
        }
        return new ParsedCommand(console, body);
    }

    public static boolean hasCommand(ConfigurationSection section, String path) {
        if (section == null || path == null) {
            return false;
        }
        return parse(section.getString(path), "Player") != null;
    }

    public static boolean dispatchIfConfigured(
            BaseMenu menu,
            UltimateDonutSmp2 plugin,
            Player player,
            ConfigurationSection section,
            String path
    ) {
        if (plugin == null || player == null || section == null || path == null) {
            return false;
        }
        ParsedCommand parsed = parse(section.getString(path), player.getName());
        if (parsed == null) {
            return false;
        }
        if (menu != null) {
            menu.close(player);
        } else {
            player.closeInventory();
        }
        Runnable dispatch = () -> {
            if (parsed.console()) {
                plugin.getSpigotScheduler().dispatchConsoleCommand(parsed.command());
            } else if (player.isOnline()) {
                plugin.getSpigotScheduler().dispatchPlayerCommand(player, parsed.command());
            }
        };
        BedrockScreens screens = plugin.getBedrockScreens();
        if (screens != null) {
            screens.afterScreen(player, dispatch);
        } else {
            dispatch.run();
        }
        return true;
    }
}
