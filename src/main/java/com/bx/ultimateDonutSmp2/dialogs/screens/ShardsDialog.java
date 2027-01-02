package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager.CurrencyType;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The packs of shards that the store sells. The shard shop leads here when somebody has too few. */
public final class ShardsDialog extends DialogScreen {

    private static final String PATH = "SHARDS-SCREEN";

    /** @param url its own page in the store, or null for the front page */
    record Pack(long amount, long bonus, String url) {
    }

    public ShardsDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    /** @return false on Bedrock, where a form can't open a page, and if the store has no address */
    public boolean open(Player player) {
        String store = BedrockPlayers.isBedrock(player)
                ? null
                : LinkDialog.addressIn(plugin.getConfigManager().getMessages().getStringList("SOCIAL.STORE"));
        if (store == null) {
            return false;
        }
        DialogFactory.Screen screen = screen(player);
        populate(player, screen, store);
        return show(player, screen.build());
    }

    void populate(Player player, DialogFactory.Screen screen, String store) {
        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        screen.title(config.string(PATH + ".TITLE", "Shards", tokens))
                .externalTitle(config.string(PATH + ".EXTERNAL-TITLE", null, tokens))
                .columns(1)
                .text(config.string(PATH + ".DESCRIPTION", "&7Get more shards", tokens));
        Component tooltip = DialogText.ofOrEmpty(config.string(PATH + ".PACK-TOOLTIP", "&7Click to buy", tokens), player);
        for (Pack pack : packs(config.section(PATH))) {
            Component text = DialogText.of(label(pack), player)
                    .clickEvent(ClickEvent.openUrl(pack.url() == null ? store : pack.url()));
            screen.text(tooltip.equals(Component.empty()) ? text : text.hoverEvent(tooltip));
        }
        // In the button list and not as the exit action, which Minecraft also runs on ESC (#546).
        screen.linkButton(config.string(PATH + ".STORE-LABEL", "Visit the Store", tokens),
                config.buttonWidth(PATH, 150), store);
    }

    private String label(Pack pack) {
        String amount = plugin.getCurrencyManager().formatAmount(CurrencyType.SHARDS, pack.amount());
        String label = config.string(PATH + ".PACK-LABEL", "<shard> &#B34BFF&l%amount%",
                DialogConfig.tokens("amount", amount));
        return pack.bonus() <= 0 ? label : label + config.string(PATH + ".BONUS-LABEL", "&#B34BFF  +%bonus%% Bonus",
                DialogConfig.tokens("bonus", String.valueOf(pack.bonus())));
    }

    static List<Pack> packs(ConfigurationSection screen) {
        List<Pack> packs = new ArrayList<>();
        if (screen == null) {
            return packs;
        }
        for (Map<?, ?> entry : screen.getMapList("PACKS")) {
            long amount = number(entry.get("AMOUNT"));
            if (amount > 0) {
                Object url = entry.get("URL");
                packs.add(new Pack(amount, number(entry.get("BONUS")),
                        url == null ? null : LinkDialog.addressIn(List.of(String.valueOf(url)))));
            }
        }
        return packs;
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        return false;
    }
}
