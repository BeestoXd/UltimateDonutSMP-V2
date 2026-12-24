package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shows the address of a web page with a button that opens it, for /store and /website. */
public final class LinkDialog extends DialogScreen {

    private static final String PATH = "LINK-SCREEN";
    private static final Pattern ADDRESS = Pattern.compile(
            "(?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}(?::\\d+)?(?:/\\S*)?", Pattern.CASE_INSENSITIVE);

    public LinkDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    /** @return false on Bedrock, where a form can't open a page, and if there is no address to show */
    public boolean open(Player player, String url) {
        if (url == null || BedrockPlayers.isBedrock(player)) {
            return false;
        }
        Map<String, String> tokens = DialogConfig.tokens("url", url, "player", player.getName());
        int width = config.buttonWidth(PATH, 150);
        DialogFactory.Screen screen = screen(player)
                .title(config.string(PATH + ".TITLE", "Open this page?", tokens))
                .externalTitle(config.string(PATH + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(PATH, 2))
                .text(DialogText.of(config.string(PATH + ".ADDRESS", "&#55AAFF&n%url%", tokens), player)
                        .clickEvent(ClickEvent.openUrl(url)))
                .button(config.string(PATH + ".DECLINE-LABEL", "&cNot Now"), null, width, DialogActions.CLOSE)
                .linkButton(config.string(PATH + ".ACCEPT-LABEL", "&#00FC00Open"), width, url);
        return show(player, screen.build());
    }

    /** The first web address in the lines of a chat message, with https in front. Null if there is none. */
    public static String addressIn(List<String> lines) {
        for (String line : lines) {
            Matcher matcher = ADDRESS.matcher(DialogText.plain(line));
            if (matcher.find()) {
                String address = matcher.group();
                return address.matches("(?i)https?://.*") ? address : "https://" + address;
            }
        }
        return null;
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        return false;
    }
}
