package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogScreen;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.models.FollowEntry;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Screens that let somebody pick a player, from this server or from another one of the network. */
abstract class PlayerListDialog extends DialogScreen {

    PlayerListDialog(UltimateDonutSmp2 plugin, DialogConfig config, DialogSession.Store sessions) {
        super(plugin, config, sessions);
    }

    /**
     * Who a list offers: players that were picked before, then followed ones, then everybody online here
     * and on the other servers. Nobody is in it twice, and nobody the viewer isn't meant to find.
     */
    protected List<DialogSession.Shortcut> playersToPick(
            Player viewer,
            List<DialogSession.Shortcut> pickedBefore,
            int limit
    ) {
        Map<UUID, DialogSession.Shortcut> players = new LinkedHashMap<>();
        pickedBefore.forEach(shortcut -> players.putIfAbsent(shortcut.uuid(), shortcut));
        if (plugin.getFriendsManager() != null) {
            for (FollowEntry entry : plugin.getFriendsManager().getFollowing(viewer.getUniqueId())) {
                players.putIfAbsent(entry.followedUuid(),
                        new DialogSession.Shortcut(entry.followedUuid(), entry.followedNameSnapshot()));
            }
        }
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            if (!hiddenFrom(viewer, online)) {
                players.putIfAbsent(online.getUniqueId(), new DialogSession.Shortcut(online.getUniqueId(),
                        plugin.getHideManager().visibleName(viewer, online)));
            }
        }
        for (NetworkRoster.RemotePlayer remote : plugin.getCrossServerManager().listRemotePlayers(viewer)) {
            players.putIfAbsent(remote.uuid(), new DialogSession.Shortcut(remote.uuid(), remote.name()));
        }
        players.remove(viewer.getUniqueId());
        return players.values().stream().limit(Math.max(1, limit)).toList();
    }

    /** A player in a list: their head, their name, and their server when that is another one. */
    protected Component playerLabel(Player viewer, UUID uuid, String name) {
        Component label = DialogText.of(name, viewer);
        for (NetworkRoster.RemotePlayer remote : plugin.getCrossServerManager().listRemotePlayers(viewer)) {
            if (remote.uuid().equals(uuid)) {
                label = label.append(DialogText.of(config.string("OTHER-SERVER", " &7(%server%)").replace(
                        "%server%", plugin.getNetworkStatusManager().resolveDisplayName(remote.serverId())), viewer));
                break;
            }
        }
        if (config.isChest()) {
            // The item itself is the head there.
            return label;
        }
        Component head = DialogPlayerHeads.component(uuid, name);
        return head == null || head.equals(Component.empty())
                ? label
                : head.append(Component.space()).append(label);
    }

    /** Their head as the item of a chest. Dialogs have it in the text, see {@link #playerLabel}. */
    protected ItemStack playerIcon(UUID uuid, String name) {
        return config.isChest() ? DialogHeads.item(plugin, uuid, name) : null;
    }

    /** Whether somebody is behind an alias or in staff vanish, so that the viewer mustn't find them. */
    protected boolean hiddenFrom(Player viewer, Player target) {
        return target != null && plugin.getHideManager() != null
                && plugin.getHideManager().isConcealedFrom(viewer, target);
    }
}
