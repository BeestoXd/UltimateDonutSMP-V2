package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.LeaderboardManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Leaderboards: a category grid, a top-ten view, and an expanded view.
 *
 * <p>The two views share one renderer and differ only in how many rows they ask for and which
 * button row the config gives them, so a server owner can retitle either without touching code.
 */
public final class LeaderboardDialog extends DialogScreen {

    private static final String MENU = "LEADERBOARDS-SCREEN";
    private static final String MORE = "LEADERBOARDS-MORE-SCREEN";
    private static final String DETAIL = "LEADERBOARD-RANKING-SCREEN";
    private static final String COLORS = DETAIL + ".RANK-COLORS";

    public LeaderboardDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    public boolean open(Player player) {
        return openGrid(player, MENU);
    }

    public boolean openBoard(Player player, LeaderboardManager.LeaderboardType type) {
        return openDetail(player, type, false);
    }

    private boolean openGrid(Player player, String path) {
        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        return show(player, screen(player)
                .title(config.string(path + ".TITLE", "Leaderboards", tokens))
                .externalTitle(config.string(path + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(path, 2))
                .item(config.string(path + ".ITEM", "GOLD_INGOT"))
                .text(config.string(path + ".TEXT", null, tokens))
                .buttons(config.buttonsOf(path, tokens))
                .build());
    }

    private boolean openDetail(Player player, LeaderboardManager.LeaderboardType type, boolean full) {
        int limit = Math.max(1, config.integer(DETAIL + (full ? ".FULL-LIMIT" : ".SHORT-LIMIT"), full ? 100 : 10));
        String category = plugin.getLeaderboardManager().getDisplayName(type);
        Map<String, String> tokens = DialogConfig.tokens(
                "category", category,
                "category_lower", DialogActions.sanitise(type.getConfigKey()),
                "limit", String.valueOf(limit),
                "player", player.getName()
        );

        DialogFactory.Screen screen = screen(player)
                .title(config.string(DETAIL + ".TITLE", "Top %limit% - %category%", tokens))
                .externalTitle(config.string(DETAIL + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(DETAIL, 2));

        List<LeaderboardManager.LeaderboardEntry> entries =
                plugin.getLeaderboardManager().getEntries(type, 0, limit);
        if (entries.isEmpty()) {
            screen.text(config.string(DETAIL + ".EMPTY-TEXT", "&cNobody is on this list yet."));
        } else {
            String format = config.string(DETAIL + ".ROW-FORMAT", "&e#%rank% &f%player% &8- &f%value%");
            for (LeaderboardManager.LeaderboardEntry entry : entries) {
                screen.text(renderEntry(player, format, entry, type));
            }
        }

        int width = config.buttonWidth(DETAIL, 150);
        screen.buttons(config.buttons(DETAIL + (full ? ".FULL-BUTTONS" : ".SHORT-BUTTONS"), tokens, width));
        return show(player, screen.build());
    }

    /**
     * Builds one row. {@code %skin%} becomes the player's head, which only exists as an object
     * component, so the line is assembled around it instead of going through the string path.
     */
    private Component renderEntry(
            Player viewer,
            String format,
            LeaderboardManager.LeaderboardEntry entry,
            LeaderboardManager.LeaderboardType type
    ) {
        String name = entry.playerData().getUsername();
        if (name == null || name.isBlank()) {
            name = displayName(entry.playerData().getUuid(), "?");
        }
        String rankColor = switch (entry.position()) {
            case 1 -> config.string(COLORS + ".FIRST", "&#FFD700");
            case 2 -> config.string(COLORS + ".SECOND", "&#C0C0C0");
            case 3 -> config.string(COLORS + ".THIRD", "&#CD7F32");
            default -> config.string(COLORS + ".OTHERS", "&#AAAAAA");
        };
        String value = plugin.getLeaderboardManager().formatValue(type, entry.playerData());
        Map<String, String> tokens = DialogConfig.tokens(
                "rank", String.valueOf(entry.position()),
                "rank_color", rankColor,
                "name_color", entry.position() <= 3 ? rankColor : "&f",
                "player", ColorUtils.preserveCase(name),
                "value", value,
                "score", score(value)
        );
        String line = DialogConfig.apply(format, tokens);

        int skin = line.indexOf("%skin%");
        // Rank colour lives on the prefix. Appending the head there tints the face, which is why
        // #1 turned solid yellow while #2 (white) still looked like a real skin.
        Component row = skin < 0
                ? DialogText.of(line, viewer)
                : DialogPlayerHeads.insertBetween(
                        DialogText.of(line.substring(0, skin), viewer),
                        DialogPlayerHeads.component(entry.playerData().getUuid(), name),
                        DialogText.of(line.substring(skin + "%skin%".length()), viewer));
        String hint = config.string(DETAIL + ".ROW-TOOLTIP", null);
        return hint == null || hint.isBlank()
                ? row
                : row.hoverEvent(DialogText.of(hint, viewer)).clickEvent(ClickEvent.custom(
                        DialogActions.of(DialogActions.STATS_VIEW, entry.playerData().getUuid().toString()),
                        BinaryTagHolder.binaryTagHolder("{}")));
    }

    /** A value in white, with a green currency sign in front of it when it is an amount of money. */
    private String score(String value) {
        String symbol = plugin.getCurrencyManager().symbol(CurrencyManager.CurrencyType.MONEY);
        String plain = DialogText.plain(value);
        return !symbol.isBlank() && plain.startsWith(symbol)
                ? "&#00FC00" + symbol + " &f" + plain.substring(symbol.length()).stripLeading()
                : "&f" + plain;
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        if (DialogActions.LEADERBOARDS_MENU.equals(action)) {
            open(player);
            return true;
        }
        if (DialogActions.LEADERBOARDS_MORE.equals(action)) {
            openGrid(player, MORE);
            return true;
        }

        String full = DialogActions.argument(action, DialogActions.LEADERBOARD_FULL);
        if (full != null) {
            openTyped(player, full, true);
            return true;
        }

        String category = DialogActions.argument(action, DialogActions.LEADERBOARD_CATEGORY);
        if (category != null) {
            openTyped(player, category, false);
            return true;
        }
        return false;
    }

    private void openTyped(Player player, String rawType, boolean full) {
        plugin.getLeaderboardManager()
                .parseType(rawType.toLowerCase(Locale.ROOT))
                .ifPresentOrElse(type -> openDetail(player, type, full), () -> open(player));
    }
}
