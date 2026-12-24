package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.managers.HomeBedrockManager;
import com.bx.ultimateDonutSmp2.models.Home;
import com.bx.ultimateDonutSmp2.models.Team;
import org.bukkit.Material;
import io.papermc.paper.dialog.DialogResponseView;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Homes, as the grid of slots DonutSMP shows: filled homes first, then the empty slots the
 * player has earned, then the locked ones.
 *
 * <p>Homes are addressed by their index in the created-at ordering rather than by name, because
 * a resource location cannot carry an arbitrary home name.
 */
public final class HomesDialog extends DialogScreen {

    private static final String LIST = "HOMES-SCREEN";
    private static final String CREATE = "HOME-NEW-SCREEN";
    private static final String MANAGE = "HOME-OPTIONS-SCREEN";
    private static final String ICON = "HOME-ICON-SCREEN";
    private static final String RENAME = "HOME-RENAME-SCREEN";
    private static final String DELETE = "HOME-DELETE-SCREEN";
    private static final String TEAM_SLOT = "team";
    /** Hundreds of buttons in one form freeze a Bedrock client. It still has the search. */
    private static final int MAX_BEDROCK_ICONS = 50;

    public HomesDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    private static final int[] DEFAULT_TIERS = {3, 9, 27, 90};

    public boolean open(Player player) {
        HomeBedrockManager bedrock = plugin.getHomeBedrockManager();
        if (bedrock != null && bedrock.openMain(player)) {
            return true;
        }
        return open(player, 0);
    }

    private int[] tiers() {
        List<Integer> list = config.integerList(LIST + ".TIERS");
        if (list != null && !list.isEmpty()) {
            return list.stream().mapToInt(Integer::intValue).toArray();
        }
        return DEFAULT_TIERS;
    }

    private boolean open(Player player, int page) {
        List<Home> homes = sortedHomes(player);
        int maxHomes = plugin.getHomeManager().getMaxHomes(player);
        int[] tiers = tiers();
        int tierIndex = Math.max(0, Math.min(page, tiers.length - 1));
        int totalSlots = Math.max(config.integer(LIST + ".TOTAL-SLOTS", 90), homes.size());
        int shown = Math.min(totalSlots, tiers[tierIndex]);

        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        int width = config.buttonWidth(LIST, 65);
        int columns = (tierIndex == 0)
                ? config.columns(LIST, 4)
                : Math.max(1, config.integer(LIST + ".EXPANDED-COLUMNS", 6));

        DialogFactory.Screen screen = screen(player)
                .title(config.string(LIST + ".TITLE", "Homes", tokens))
                .externalTitle(config.string(LIST + ".EXTERNAL-TITLE", null, tokens))
                .columns(columns)
                .item(config.string(LIST + ".ITEM", "WHITE_BED"))
                .text(config.string(LIST + ".TEXT", null, tokens));

        Team team = plugin.getFeatureManager().isEnabled(com.bx.ultimateDonutSmp2.managers.FeatureManager.Feature.TEAMS)
                ? plugin.getTeamManager().getTeam(player)
                : null;
        if (team != null) {
            screen.button(
                    config.string(LIST + ".TEAM-LABEL", "Team Home"),
                    null,
                    width,
                    DialogActions.HOME_TEAM
            );
        }

        String entryFormat = config.string(LIST + ".ROW-FORMAT", "%icon% %name%");
        String plainFormat = config.string(LIST + ".ROW-FORMAT-NO-ICON", "%name%");
        String tooltip = config.string(LIST + ".HOME-TOOLTIP", "%name%\nClick to manage");
        String otherServer = config.string("OTHER-SERVER", " &7(%server%)");
        for (int index = 0; index < shown; index++) {
            if (index < homes.size()) {
                Home home = homes.get(index);
                String icon = iconTagOf(home);
                String server = plugin.getCrossServerManager().remoteServerName(home.getLocation());
                Map<String, String> entryTokens = DialogConfig.tokens(
                        "name", home.getName(),
                        "slot", String.valueOf(index + 1),
                        "icon", icon,
                        "server", server == null ? "" : server
                );
                screen.icon(new ItemStack(iconMaterialOf(home))).button(
                        DialogConfig.apply(
                                (icon.isEmpty() ? plainFormat : entryFormat) + (server == null ? "" : otherServer),
                                entryTokens),
                        DialogConfig.apply(tooltip, entryTokens),
                        width,
                        DialogActions.HOME_MANAGE + index
                );
            } else if (index < maxHomes) {
                screen.button(
                        config.string(LIST + ".FREE-SLOT-LABEL", "Set a Home"),
                        config.string(LIST + ".FREE-SLOT-TOOLTIP", "Save this spot as a home"),
                        width,
                        DialogActions.HOME_CREATE_PROMPT
                );
            } else {
                screen.inertButton(
                        config.string(LIST + ".LOCKED-SLOT-LABEL", "&cLocked"),
                        lockedTooltip(index, tiers, tokens),
                        width
                );
            }
        }

        if (shown < totalSlots && tierIndex < tiers.length - 1) {
            screen.button(
                    config.string(LIST + ".EXPAND-LABEL", "+ More"),
                    null,
                    width,
                    DialogActions.HOMES_PAGE + (tierIndex + 1)
            );
        }
        screen.exit(config.buttonsOf(LIST, tokens).stream().findFirst().orElse(null));
        return show(player, screen.build());
    }

    public static String defaultLockedTooltipForSlot(int index, int[] tiers) {
        if (tiers != null && tiers.length >= 4) {
            if (index < tiers[1]) {
                return "More homes come with Donut&#00A4FC+";
            } else if (index < tiers[2]) {
                return "More homes come with Donut&#00A4FC++";
            } else {
                return "More homes come with Donut&#00A4FC+++";
            }
        }
        if (tiers != null && tiers.length >= 3 && index >= tiers[1]) {
            return "More homes come with Donut&#00A4FC++";
        }
        return "More homes come with Donut&#00A4FC+";
    }

    String lockedTooltip(int index, int[] tiers, Map<String, String> tokens) {
        if (tiers != null && tiers.length >= 4) {
            if (index < tiers[1]) {
                return config.string(LIST + ".LOCKED-SLOT-TOOLTIP-PLUS",
                        config.string(LIST + ".LOCKED-SLOT-TOOLTIP", defaultLockedTooltipForSlot(index, tiers), tokens),
                        tokens);
            } else if (index < tiers[2]) {
                return config.string(LIST + ".LOCKED-SLOT-TOOLTIP-PLUS-PLUS",
                        defaultLockedTooltipForSlot(index, tiers), tokens);
            } else {
                return config.string(LIST + ".LOCKED-SLOT-TOOLTIP-PLUS-PLUS-PLUS",
                        defaultLockedTooltipForSlot(index, tiers), tokens);
            }
        }
        if (tiers != null && tiers.length >= 3 && index >= tiers[1]) {
            return config.string(LIST + ".LOCKED-SLOT-TOOLTIP-PLUS-PLUS",
                    defaultLockedTooltipForSlot(index, tiers), tokens);
        }
        return config.string(LIST + ".LOCKED-SLOT-TOOLTIP-PLUS",
                config.string(LIST + ".LOCKED-SLOT-TOOLTIP", defaultLockedTooltipForSlot(index, tiers), tokens),
                tokens);
    }

    private boolean openCreate(Player player) {
        Map<String, String> tokens = DialogConfig.tokens("player", player.getName());
        return show(player, screen(player)
                .title(config.string(CREATE + ".TITLE", "Save a Home Here", tokens))
                .externalTitle(config.string(CREATE + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(CREATE, 2))
                .item(config.string(CREATE + ".ITEM", "WHITE_BED"))
                .inputs(config.inputs(CREATE, tokens))
                .buttons(config.buttonsOf(CREATE, tokens))
                .build());
    }

    private boolean openManage(Player player, int index) {
        Home home = homeAt(player, index);
        if (home == null) {
            return open(player);
        }
        Map<String, String> tokens = homeTokens(home, index);
        return show(player, screen(player)
                .title(config.string(MANAGE + ".TITLE", "%name%", tokens))
                .externalTitle(config.string(MANAGE + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(MANAGE, 2))
                .item(iconOf(home))
                .buttons(config.buttonsOf(MANAGE, tokens))
                .build());
    }

    private boolean openRename(Player player, int index) {
        Home home = homeAt(player, index);
        if (home == null) {
            return open(player);
        }
        Map<String, String> tokens = homeTokens(home, index);
        return show(player, screen(player)
                .title(config.string(RENAME + ".TITLE", "Rename Home", tokens))
                .externalTitle(config.string(RENAME + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(RENAME, 2))
                .item(config.string(RENAME + ".ITEM", "WHITE_BED"))
                .inputs(config.inputs(RENAME, tokens))
                .buttons(config.buttonsOf(RENAME, tokens))
                .build());
    }

    private boolean openDeleteConfirm(Player player, int index) {
        Home home = homeAt(player, index);
        if (home == null) {
            return open(player);
        }
        Map<String, String> tokens = homeTokens(home, index);
        return show(player, screen(player)
                .title(config.string(DELETE + ".TITLE", "Delete Home?", tokens))
                .externalTitle(config.string(DELETE + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(DELETE, 2))
                .item(config.string(DELETE + ".ITEM", "RED_BED"))
                .text(home.getName())
                .buttons(config.buttonsOf(DELETE, tokens))
                .build());
    }

    private boolean openIconPicker(Player player, int index, String query) {
        Home home = homeAt(player, index);
        if (home == null) {
            return open(player);
        }
        DialogSession session = session(player);
        session.setHomeSlot(String.valueOf(index));
        session.setIconQuery(query);

        Map<String, String> tokens = homeTokens(home, index);
        int width = config.buttonWidth(ICON, 96);
        DialogFactory.Screen screen = screen(player)
                .title(config.string(ICON + ".TITLE", "Icon for This Home", tokens))
                .externalTitle(config.string(ICON + ".EXTERNAL-TITLE", null, tokens))
                .columns(config.columns(ICON, 4))
                .item(iconOf(home))
                .input(new DialogConfig.InputSpec(
                        "icon_query",
                        config.string(ICON + ".QUERY-LABEL", "Search"),
                        200,
                        32,
                        query,
                        List.of()
                ));

        // The three controls lead the grid rather than sitting under it: the results scroll, and an
        // exit action is pinned outside that scroll area where it would never be seen.
        screen.button(config.string(ICON + ".LOOKUP-LABEL", "Search"), null, width,
                DialogActions.HOME_ICON_SEARCH + index);
        screen.button(config.string(ICON + ".RESET-LABEL", "Usual Icon"), null, width,
                DialogActions.HOME_ICON_DEFAULT + index);
        screen.back().button(config.string(ICON + ".RETURN-LABEL", "Back"), null, width,
                DialogActions.HOME_MANAGE + index);

        int resultWidth = config.integer(ICON + ".RESULT-WIDTH", 128);
        int limit = config.integer(ICON + ".MAX-RESULTS", 2000);
        for (Material material : searchIcons(query, BedrockPlayers.isBedrock(player)
                ? Math.min(limit, MAX_BEDROCK_ICONS)
                : limit)) {
            String sprite = config.isChest() ? "" : QuickBuyItemDialog.getSpriteTag(material);
            String label = "&f" + prettify(material);
            screen.icon(new ItemStack(material)).button(
                    sprite.isEmpty() ? label : sprite + " " + label,
                    null,
                    resultWidth,
                    DialogActions.HOME_ICON_SET + index + "_" + material.name().toLowerCase(Locale.ROOT)
            );
        }
        return show(player, screen.build());
    }

    @Override
    public boolean handle(Player player, String action, DialogResponseView response) {
        if (DialogActions.HOMES_MENU.equals(action) || DialogActions.HOMES.equals(action)) {
            open(player);
            return true;
        }
        if (DialogActions.HOME_CREATE_PROMPT.equals(action)) {
            if (config.bool(LIST + ".ASK-FOR-NAME", false)) {
                openCreate(player);
            } else {
                createHome(player, plugin.getHomeManager().nextHomeName(player.getUniqueId()));
            }
            return true;
        }
        if (DialogActions.HOME_CREATE_EXECUTE.equals(action)) {
            createHome(player, input(response, "home_name"));
            return true;
        }
        if (DialogActions.HOME_TEAM.equals(action)) {
            click(player);
            runCommand(player, "home team");
            return true;
        }

        String page = DialogActions.argument(action, DialogActions.HOMES_PAGE);
        if (page != null) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.PAGE-FLIP"));
            open(player, parseIndex(page, 0));
            return true;
        }

        String iconDefault = DialogActions.argument(action, DialogActions.HOME_ICON_DEFAULT);
        if (iconDefault != null) {
            setIcon(player, parseIndex(iconDefault, -1), "");
            return true;
        }

        String iconSet = DialogActions.argument(action, DialogActions.HOME_ICON_SET);
        if (iconSet != null) {
            int separator = iconSet.indexOf('_');
            if (separator > 0) {
                setIcon(player, parseIndex(iconSet.substring(0, separator), -1), iconSet.substring(separator + 1));
            } else {
                open(player);
            }
            return true;
        }

        String iconSearch = DialogActions.argument(action, DialogActions.HOME_ICON_SEARCH);
        if (iconSearch != null) {
            openIconPicker(player, parseIndex(iconSearch, -1), input(response, "icon_query"));
            return true;
        }

        String iconPrompt = DialogActions.argument(action, DialogActions.HOME_ICON_PROMPT);
        if (iconPrompt != null) {
            openIconPicker(player, parseIndex(iconPrompt, -1), null);
            return true;
        }

        String renameExecute = DialogActions.argument(action, DialogActions.HOME_RENAME_EXECUTE);
        if (renameExecute != null) {
            renameHome(player, parseIndex(renameExecute, -1), input(response, "new_name"));
            return true;
        }

        String renamePrompt = DialogActions.argument(action, DialogActions.HOME_RENAME_PROMPT);
        if (renamePrompt != null) {
            openRename(player, parseIndex(renamePrompt, -1));
            return true;
        }

        String deleteExecute = DialogActions.argument(action, DialogActions.HOME_DELETE_EXECUTE);
        if (deleteExecute != null) {
            deleteHome(player, parseIndex(deleteExecute, -1));
            return true;
        }

        String deletePrompt = DialogActions.argument(action, DialogActions.HOME_DELETE_PROMPT);
        if (deletePrompt != null) {
            openDeleteConfirm(player, parseIndex(deletePrompt, -1));
            return true;
        }

        String teleport = DialogActions.argument(action, DialogActions.HOME_TELEPORT);
        if (teleport != null) {
            teleportHome(player, parseIndex(teleport, -1));
            return true;
        }

        String manage = DialogActions.argument(action, DialogActions.HOME_MANAGE);
        if (manage != null) {
            openManage(player, parseIndex(manage, -1));
            return true;
        }
        return false;
    }

    private void createHome(Player player, String name) {
        if (name == null) {
            openCreate(player);
            return;
        }
        click(player);
        if (!plugin.getHomeManager().isValidHomeName(name)) {
            message(player, plugin.getConfigManager().getMessage("HOME.INVALID-NAME"));
            openCreate(player);
            return;
        }
        if (plugin.getHomeManager().getHome(player.getUniqueId(), name) != null) {
            message(player, plugin.getConfigManager().getMessage("HOME.NAME-TAKEN"));
            openCreate(player);
            return;
        }
        String blockedWorld = plugin.getHomeManager().getSetHomeBlockedMessage(player);
        if (blockedWorld != null) {
            message(player, blockedWorld);
            open(player);
            return;
        }
        if (!plugin.getHomeManager().canSetHome(player) || !plugin.getHomeManager().setHome(player, name)) {
            message(player, "&cYou cannot create another home right now.");
            open(player);
            return;
        }
        message(player, plugin.getConfigManager().getMessage("HOME.SET"));
        open(player);
    }

    private void renameHome(Player player, int index, String newName) {
        Home home = homeAt(player, index);
        if (home == null || newName == null) {
            openRename(player, index);
            return;
        }
        click(player);
        if (!plugin.getHomeManager().isValidHomeName(newName)) {
            message(player, plugin.getConfigManager().getMessage("HOME.INVALID-NAME"));
            openRename(player, index);
            return;
        }
        if (!plugin.getHomeManager().renameHome(player.getUniqueId(), home.getName(), newName)) {
            message(player, plugin.getConfigManager().getMessage("HOME.NAME-TAKEN"));
            openRename(player, index);
            return;
        }
        message(player, plugin.getConfigManager().getMessage("HOME.NAME-CHANGED", "{name}", newName));
        open(player);
    }

    private void deleteHome(Player player, int index) {
        Home home = homeAt(player, index);
        if (home == null) {
            open(player);
            return;
        }
        click(player);
        if (plugin.getHomeManager().deleteHome(player.getUniqueId(), home.getName())) {
            message(player, plugin.getConfigManager().getMessage("HOME.DELETED"));
        }
        open(player);
    }

    private void teleportHome(Player player, int index) {
        Home home = homeAt(player, index);
        if (home == null) {
            open(player);
            return;
        }
        click(player);
        com.bx.ultimateDonutSmp2.dialogs.DialogSupport.close(player);
        plugin.getTeleportManager().queue(player, home.getLocation(), "HOME", null);
    }

    private void setIcon(Player player, int index, String materialName) {
        Home home = homeAt(player, index);
        if (home == null) {
            open(player);
            return;
        }
        Material material = materialName == null || materialName.isBlank()
                ? null
                : Material.matchMaterial(materialName.toUpperCase(Locale.ROOT));
        home.setIcon(material == null ? "" : material.name());
        plugin.getDatabaseManager().saveHome(home);
        click(player);
        openManage(player, index);
    }

    /** Items whose name contains the query; nothing typed lists every item, in registry order. */
    private List<Material> searchIcons(String query, int limit) {
        List<Material> results = new ArrayList<>();
        String needle = query == null ? "" : query.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        for (Material material : Material.values()) {
            if (results.size() >= Math.max(1, limit)) {
                break;
            }
            if (material.isLegacy() || !material.isItem() || material.isAir()) {
                continue;
            }
            if (needle.isEmpty() || material.name().contains(needle)) {
                results.add(material);
            }
        }
        return results;
    }

    private List<Home> sortedHomes(Player player) {
        return plugin.getHomeManager().getOrderedHomes(player.getUniqueId());
    }

    private Home homeAt(Player player, int index) {
        if (index < 0) {
            return null;
        }
        List<Home> homes = sortedHomes(player);
        return index < homes.size() ? homes.get(index) : null;
    }

    private Map<String, String> homeTokens(Home home, int index) {
        return DialogConfig.tokens(
                "name", home.getName(),
                "slot", String.valueOf(index),
                "number", String.valueOf(index + 1)
        );
    }

    private String iconOf(Home home) {
        return home.hasIcon() ? home.getIcon() : "WHITE_BED";
    }

    /**
     * The tag that draws a home's icon inside a button label, or blank when there is none.
     *
     * <p>An icon is stored as a material name, and pointing a sprite straight at
     * {@code item/<material>} only works for the items that own a flat texture. A bed is a model,
     * a slab borrows its plank, a head is not in any atlas at all; {@link QuickBuyItemDialog}
     * already maps every material onto something the client can draw, so both pickers agree on
     * what an item looks like. A material this server no longer knows comes back blank.
     */
    private String iconTagOf(Home home) {
        Material material = Material.matchMaterial(iconOf(home).toUpperCase(Locale.ROOT));
        return material == null || config.isChest() ? "" : QuickBuyItemDialog.getSpriteTag(material);
    }

    private Material iconMaterialOf(Home home) {
        Material material = Material.matchMaterial(iconOf(home).toUpperCase(Locale.ROOT));
        return material == null || !material.isItem() ? Material.WHITE_BED : material;
    }

    private static int parseIndex(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException | NullPointerException ignored) {
            return fallback;
        }
    }

    private static String prettify(Material material) {
        String[] words = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return builder.toString();
    }
}
