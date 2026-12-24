package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import io.papermc.paper.dialog.DialogResponseView;
import org.bukkit.entity.Player;

import java.util.Map;

/** The yes/no prompt in front of the shared random-teleport queue. */
public final class RtpQueueDialog extends DialogScreen {

    private static final String PATH = "RTP-QUEUE-SCREEN";

    public RtpQueueDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    public boolean open(Player player) {
        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        int width = config.buttonWidth(PATH, 100);

        DialogFactory.Screen screen = screen(player)
                .title(config.string(PATH + ".TITLE", "RTP Queue", tokens))
                .externalTitle(config.string(PATH + ".EXTERNAL-TITLE", "RTP Queue", tokens))
                .canCloseWithEscape(config.bool(PATH + ".CAN-CLOSE-WITH-ESCAPE", true))
                .pause(config.bool(PATH + ".PAUSE", false))
                .afterAction(config.string(PATH + ".AFTER-ACTION", "NONE"))
                .item(config.string(PATH + ".ITEM", null))
                .text(
                        config.string(
                                PATH + ".PROMPT-TEXT",
                                "You and another player land together somewhere random. Ready?",
                                tokens
                        ),
                        config.integer(PATH + ".TEXT-WIDTH", 200)
                );

        DialogConfig.ButtonSpec yes = new DialogConfig.ButtonSpec(
                config.string(PATH + ".ACCEPT-LABEL", "&#00FC00Yes", tokens),
                null,
                width,
                config.string(
                        PATH + ".ACCEPT-ACTION",
                        DialogActions.NAMESPACE + ':' + DialogActions.RTP_QUEUE_ACCEPT,
                        tokens
                ),
                null
        );
        DialogConfig.ButtonSpec no = new DialogConfig.ButtonSpec(
                config.string(PATH + ".DECLINE-LABEL", "&cNo", tokens),
                null,
                width,
                config.string(
                        PATH + ".DECLINE-ACTION",
                        DialogActions.NAMESPACE + ':' + DialogActions.RTP_QUEUE_DENY,
                        tokens
                ),
                null
        );
        // The reference lays these out No | Yes. Confirmation type would flip that order,
        // so this stays a two-column action row instead.
        return show(player, screen.columns(config.columns(PATH, 2)).button(no).button(yes).build());
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        if (DialogActions.RTP_QUEUE.equals(action)) {
            open(player);
            return true;
        }
        if (DialogActions.RTP_QUEUE_ACCEPT.equals(action)) {
            click(player);
            DialogSupport.close(player);
            plugin.getRtpQueueManager().join(player);
            return true;
        }
        if (DialogActions.RTP_QUEUE_DENY.equals(action)) {
            click(player);
            DialogSupport.close(player);
            return true;
        }
        return false;
    }
}
