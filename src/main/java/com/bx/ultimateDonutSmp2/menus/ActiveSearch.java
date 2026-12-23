package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import org.bukkit.entity.Player;

import java.util.List;

/** What a search button says while a search is on: which one, and how to get rid of it. */
final class ActiveSearch {

    private ActiveSearch() {
    }

    static List<String> lore(UltimateDonutSmp2 plugin, Player viewer, String query) {
        return lore(plugin, viewer, query, null);
    }

    /**
     * @param configured the lines of this menu's own config, with {query} in them, or null when it has
     *                   none. They tell players to right-click, which Bedrock can't do in menus (#389).
     */
    static List<String> lore(UltimateDonutSmp2 plugin, Player viewer, String query, List<String> configured) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        if (BedrockPlayers.isBedrock(viewer)) {
            return plugin.getLanguageManager().list(
                    "COMMON.SEARCH_ACTIVE_BEDROCK",
                    List.of("&7Current: &e{query}", "&8Search for nothing to clear it"),
                    "{query}", query
            );
        }
        if (configured != null) {
            return configured.stream().map(line -> line.replace("{query}", query)).toList();
        }
        return plugin.getLanguageManager().list(
                "COMMON.SEARCH_ACTIVE",
                List.of("&7Current: &e{query}", "&8Right-click to clear"),
                "{query}", query
        );
    }
}
