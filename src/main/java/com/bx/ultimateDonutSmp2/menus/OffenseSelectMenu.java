package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.OffenseManager;
import com.bx.ultimateDonutSmp2.models.PunishmentType;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The "sus" menu (#271): {@code /offend <player>} without a reason, or {@code /sus <player>}, lists
 * the offenses from offenses.yml. Clicking one runs {@code /offend <player> <offense>}, so the tier,
 * duration, wipe and permission rules stay exactly the ones the command already applies.
 */
public class OffenseSelectMenu extends BaseMenu {

    static final int SIZE = 54;
    static final int PER_PAGE = 45;
    private static final int PREVIOUS_SLOT = 45;
    private static final int CLOSE_SLOT = 49;
    private static final int NEXT_SLOT = 53;

    private final String targetName;
    private final int page;
    private final List<OffenseManager.OffenseRule> rules;

    public OffenseSelectMenu(UltimateDonutSmp2 plugin, String targetName, int page) {
        super(plugin, "&8Punish " + targetName, SIZE);
        this.targetName = targetName;
        this.rules = sortedRules(plugin);
        this.page = Math.max(0, Math.min(page, maxPage(rules.size())));
    }

    static int maxPage(int ruleCount) {
        return ruleCount <= 0 ? 0 : (ruleCount - 1) / PER_PAGE;
    }

    private static List<OffenseManager.OffenseRule> sortedRules(UltimateDonutSmp2 plugin) {
        List<OffenseManager.OffenseRule> sorted = new ArrayList<>();
        if (plugin != null && plugin.getOffenseManager() != null) {
            sorted.addAll(plugin.getOffenseManager().getOffenses().values());
        }
        sorted.sort(Comparator.comparing(OffenseManager.OffenseRule::name, String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }

    @Override
    public void build(Player player) {
        clear();
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < rules.size(); i++) {
            OffenseManager.OffenseRule rule = rules.get(start + i);
            List<String> lore = new ArrayList<>();
            lore.add("&7Type: &f" + rule.type().name());
            lore.add("&7Durations: &f" + String.join(" &7-> &f",
                    rule.durations() == null || rule.durations().isEmpty() ? List.of("perm") : rule.durations()));
            if (rule.wipe()) {
                lore.add("&cWipes the player when it bans");
            }
            lore.add("");
            lore.add("&eClick to punish &f" + targetName);
            set(i, ItemUtils.createItem(icon(rule.type()), "&f" + rule.name(), lore));
        }

        for (int slot = PER_PAGE; slot < SIZE; slot++) {
            set(slot, ItemUtils.createItem(Material.GRAY_STAINED_GLASS_PANE, " "));
        }
        if (page > 0) {
            set(PREVIOUS_SLOT, ItemUtils.createItem(Material.ARROW, "&fPrevious page"));
        }
        if (page < maxPage(rules.size())) {
            set(NEXT_SLOT, ItemUtils.createItem(Material.ARROW, "&fNext page"));
        }
        set(CLOSE_SLOT, ItemUtils.createItem(Material.BARRIER, "&cClose"));
    }

    @Override
    public void handleClick(int slot, Player player) {
        if (slot == CLOSE_SLOT) {
            close(player);
            return;
        }
        if (slot == PREVIOUS_SLOT && page > 0) {
            playPageTurn(player);
            new OffenseSelectMenu(plugin, targetName, page - 1).open(player);
            return;
        }
        if (slot == NEXT_SLOT && page < maxPage(rules.size())) {
            playPageTurn(player);
            new OffenseSelectMenu(plugin, targetName, page + 1).open(player);
            return;
        }
        int index = page * PER_PAGE + slot;
        if (slot < 0 || slot >= PER_PAGE || index >= rules.size()) {
            return;
        }
        OffenseManager.OffenseRule rule = rules.get(index);
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.BUTTON-CLICK"));
        close(player);
        plugin.getSpigotScheduler().dispatchPlayerCommand(player, "offend " + targetName + " " + rule.key());
    }

    @Override
    public boolean isEscBackTarget() {
        return false;
    }

    private static Material icon(PunishmentType type) {
        if (type == null) {
            return Material.PAPER;
        }
        return switch (type.name()) {
            case "BAN" -> Material.RED_CONCRETE;
            case "MUTE" -> Material.ORANGE_CONCRETE;
            case "KICK" -> Material.YELLOW_CONCRETE;
            case "WARN" -> Material.PAPER;
            default -> Material.GRAY_CONCRETE;
        };
    }
}
