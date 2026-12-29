package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.menus.RanksMenu;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/** What the ranks offer, and the way to the store. The ranks themselves are those of the chest menu. */
public final class RanksDialog extends DialogScreen {

    private static final String PATH = "RANKS-SCREEN";

    public RanksDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    public boolean open(Player player) {
        List<List<String>> ranks = RanksMenu.describe(plugin);
        if (ranks.isEmpty()) {
            return false;
        }
        String store = BedrockPlayers.isBedrock(player)
                ? null
                : LinkDialog.addressIn(plugin.getConfigManager().getMessages().getStringList("SOCIAL.STORE"));
        DialogFactory.Screen screen = screen(player);
        populate(player, screen, ranks, store);
        return show(player, screen.build());
    }

    void populate(Player player, DialogFactory.Screen screen, List<List<String>> ranks, String store) {
        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        screen.title(config.string(PATH + ".TITLE", "Ranks", tokens))
                .externalTitle(config.string(PATH + ".EXTERNAL-TITLE", null, tokens))
                .columns(1);
        for (List<String> rank : ranks) {
            Component text = DialogText.tooltip(String.join("\n", rank), player);
            if (store != null) {
                text = text.hoverEvent(DialogText.of(
                                config.string(PATH + ".STORE-TOOLTIP", "&fOpen the store", tokens), player))
                        .clickEvent(ClickEvent.openUrl(store));
            }
            screen.text(text);
        }
        if (store != null) {
            // Put the store link in the button list rather than exitAction: Minecraft runs
            // exitAction when the player presses ESC, which popped up the open-URL confirmation
            // screen instead of closing /ranks (#546).
            screen.linkButton(config.string(PATH + ".STORE-LABEL", "Open the Store", tokens),
                    config.buttonWidth(PATH, 150), store);
        }
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        return false;
    }
}
