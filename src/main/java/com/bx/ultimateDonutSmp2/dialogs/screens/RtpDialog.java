package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.managers.RTPManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import io.papermc.paper.dialog.DialogResponseView;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The world picker dialog in front of {@code /rtp} (Overworld, Nether, The End). */
public final class RtpDialog extends DialogScreen {

    private static final String PATH = "RTP-SCREEN";
    private static final int DEFAULT_COLUMNS = 3;
    private static final int DEFAULT_CELL_WIDTH = 110;

    record WorldChoice(
            String id,
            String label,
            String world,
            String tooltip,
            int width,
            boolean enabled,
            boolean explicitDialogDisable
    ) {}

    private static final List<WorldChoice> DEFAULT_CHOICES = List.of(
            new WorldChoice(
                    "OVERWORLD",
                    "<item:block/grass_block_side> &#4B72FFOverworld",
                    "world",
                    "&fLand somewhere in Overworld\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s",
                    0,
                    true,
                    false
            ),
            new WorldChoice(
                    "NETHER",
                    "<item:block/netherrack> &#FF4B4BNether",
                    "world_nether",
                    "&fLand somewhere in Nether\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s\n&7Required playtime: &b{required_playtime}",
                    0,
                    true,
                    false
            ),
            new WorldChoice(
                    "THE_END",
                    "<item:block/end_stone> &#A84BFFThe End",
                    "world_the_end",
                    "&fLand somewhere in The End\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s\n&7Required playtime: &b{required_playtime}",
                    0,
                    true,
                    false
            )
    );

    public RtpDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    public boolean open(Player player) {
        if (player == null) {
            return false;
        }
        List<WorldChoice> visible = resolveChoices(false);
        if (visible.isEmpty()) {
            return false;
        }

        if (plugin.getRtpManager() != null) {
            plugin.getRtpManager().prefetchMenuDestinations();
        }

        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        int defaultWidth = config.buttonWidth(PATH, DEFAULT_CELL_WIDTH);

        DialogFactory.Screen screen = screen(player)
                .title(config.string(PATH + ".TITLE", "Random Teleport", tokens))
                .externalTitle(config.string(PATH + ".EXTERNAL-TITLE", "Random Teleport", tokens))
                .canCloseWithEscape(config.bool(PATH + ".CAN-CLOSE-WITH-ESCAPE", true))
                .pause(config.bool(PATH + ".PAUSE", false))
                .afterAction(config.string(PATH + ".AFTER-ACTION", "NONE"))
                .columns(config.columns(PATH, DEFAULT_COLUMNS))
                .text(config.string(PATH + ".DESCRIPTION", "&7Choose a world to randomly teleport to", tokens));

        for (WorldChoice choice : visible) {
            String label = replacePlaceholders(player, choice, DialogConfig.apply(choice.label(), tokens));
            String tooltip = choice.tooltip() == null || choice.tooltip().isBlank()
                    ? null
                    : replacePlaceholders(player, choice, DialogConfig.apply(choice.tooltip(), tokens));
            int width = choice.width() > 0 ? DialogConfig.clampWidth(choice.width()) : defaultWidth;
            String action = DialogActions.NAMESPACE + ':' + DialogActions.RTP_WORLD + DialogActions.sanitise(choice.id());
            screen.button(label, tooltip, width, action);
        }

        return show(player, screen.build());
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        if (DialogActions.RTP.equals(action)) {
            if (!checkCanRtp(player)) {
                DialogSupport.close(player);
                return true;
            }
            if (!open(player)) {
                DialogSupport.close(player);
            }
            return true;
        }

        String choiceKey = DialogActions.argument(action, DialogActions.RTP_WORLD);
        if (choiceKey == null) {
            return false;
        }

        click(player);
        DialogSupport.close(player);
        if (!checkCanRtp(player)) {
            return true;
        }

        WorldChoice matched = findChoiceByKey(choiceKey);
        if (matched != null && matched.explicitDialogDisable()) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getConfigManager().getRtp()
                            .getString("MESSAGES.DESTINATION-CLOSED", "&cThat world is closed for random teleports.")
            ));
            return true;
        }

        String selector = matched != null && matched.world() != null && !matched.world().isBlank()
                ? matched.world()
                : choiceKey;
        plugin.getRtpManager().queueCommandTeleport(player, selector);
        return true;
    }

    private boolean checkCanRtp(Player player) {
        if (!plugin.getConfigManager().isCommandEnabled("RTP")) {
            player.sendMessage(ColorUtils.toComponent("&cRandom teleport is switched off right now."));
            return false;
        }
        if (plugin.getRtpManager() == null || !plugin.getRtpManager().isEnabled()) {
            FileConfiguration rtp = plugin.getConfigManager().getRtp();
            String msg = rtp == null
                    ? "&cRTP is disabled."
                    : rtp.getString("MESSAGES.DISABLED", "&cRTP is disabled.");
            player.sendMessage(ColorUtils.toComponent(msg));
            return false;
        }
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            player.sendMessage(ColorUtils.toComponent(plugin.getCombatManager().getBlockMessage()));
            return false;
        }
        return true;
    }

    List<WorldChoice> resolveChoices(boolean includeDisabled) {
        ConfigurationSection buttons = config.section(PATH + ".BUTTONS");
        FileConfiguration rtp = plugin.getConfigManager().getRtp();

        if (buttons == null || buttons.getKeys(false).isEmpty()) {
            List<WorldChoice> defaults = new ArrayList<>();
            for (WorldChoice fallback : DEFAULT_CHOICES) {
                boolean enabled = isRtpMenuDestinationEnabled(rtp, fallback.id(), true);
                if (includeDisabled || enabled) {
                    defaults.add(new WorldChoice(
                            fallback.id(),
                            fallback.label(),
                            resolveRtpMenuWorld(rtp, fallback.id(), fallback.world()),
                            fallback.tooltip(),
                            fallback.width(),
                            enabled,
                            false
                    ));
                }
            }
            return defaults;
        }

        List<WorldChoice> choices = new ArrayList<>();
        for (String key : buttons.getKeys(false)) {
            ConfigurationSection entry = buttons.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            boolean hasExplicitEnabled = entry.contains("ENABLED");
            boolean explicitDialogDisable = hasExplicitEnabled && !entry.getBoolean("ENABLED", true);
            boolean enabled = hasExplicitEnabled
                    ? entry.getBoolean("ENABLED", true)
                    : isRtpMenuDestinationEnabled(rtp, key, true);
            if (!includeDisabled && !enabled) {
                continue;
            }

            String world = entry.getString("WORLD", "").trim();
            if (world.isBlank()) {
                world = resolveRtpMenuWorld(rtp, key, key);
            }
            String label = config.string(PATH + ".BUTTONS." + key + ".LABEL", key);
            String tooltip = entry.contains("TOOLTIP")
                    ? config.string(PATH + ".BUTTONS." + key + ".TOOLTIP", "")
                    : "";
            int width = entry.getInt("WIDTH", 0);
            choices.add(new WorldChoice(key, label, world, tooltip, width, enabled, explicitDialogDisable));
        }
        return choices;
    }

    private WorldChoice findChoiceByKey(String sanitisedKey) {
        for (WorldChoice choice : resolveChoices(true)) {
            if (DialogActions.sanitise(choice.id()).equals(sanitisedKey)) {
                return choice;
            }
        }
        return null;
    }

    private static boolean isRtpMenuDestinationEnabled(FileConfiguration rtp, String id, boolean fallback) {
        if (rtp == null) {
            return fallback;
        }
        ConfigurationSection section = findCaseInsensitiveSection(rtp.getConfigurationSection("RTP-PICKER-MENU.BUTTONS"), id);
        return section == null ? fallback : section.getBoolean("ENABLED", fallback);
    }

    private static String resolveRtpMenuWorld(FileConfiguration rtp, String id, String fallback) {
        if (rtp == null) {
            return fallback;
        }
        ConfigurationSection section = findCaseInsensitiveSection(rtp.getConfigurationSection("RTP-PICKER-MENU.BUTTONS"), id);
        if (section == null) {
            return fallback;
        }
        String world = section.getString("WORLD", "").trim();
        return world.isBlank() ? fallback : world;
    }

    private static ConfigurationSection findCaseInsensitiveSection(ConfigurationSection parent, String targetKey) {
        if (parent == null || targetKey == null) {
            return null;
        }
        ConfigurationSection exact = parent.getConfigurationSection(targetKey);
        if (exact != null) {
            return exact;
        }
        for (String key : parent.getKeys(false)) {
            if (key.equalsIgnoreCase(targetKey)) {
                return parent.getConfigurationSection(key);
            }
        }
        return null;
    }

    String replacePlaceholders(Player player, WorldChoice choice, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        RTPManager rtpManager = plugin.getRtpManager();
        if (rtpManager == null) {
            return text;
        }

        String resolvedWorld = rtpManager.resolveWorldSelector(choice.world());
        if (resolvedWorld == null || resolvedWorld.isBlank()) {
            resolvedWorld = choice.world();
        }

        RTPManager.SearchSettings settings = rtpManager.getWorldSearchSettings(resolvedWorld);
        String minRadius = settings == null ? "0" : String.valueOf(settings.minRadius());
        String maxRadius = settings == null ? "0" : String.valueOf(settings.maxRadius());
        double reqHours = rtpManager.getWorldRequiredPlaytimeHours(resolvedWorld);
        String reqPlaytimeStr = reqHours > 0.0
                ? String.format(Locale.ROOT, "%.1f hours", reqHours)
                : "None";
        int ping = plugin.getPingManager() == null ? 0 : plugin.getPingManager().getPing(player);

        return text
                .replace("{players}", String.valueOf(rtpManager.getPlayersInWorld(resolvedWorld)))
                .replace("{ping}", String.valueOf(ping))
                .replace("{world}", rtpManager.describeWorld(resolvedWorld))
                .replace("{min_radius}", minRadius)
                .replace("{max_radius}", maxRadius)
                .replace("{required_playtime}", reqPlaytimeStr)
                .replace("{cooldown}", String.valueOf(rtpManager.getPlayerCooldownSeconds(player, resolvedWorld)))
                .replace("{status}", choice.enabled() ? "&aEnabled" : "&cDisabled");
    }
}
