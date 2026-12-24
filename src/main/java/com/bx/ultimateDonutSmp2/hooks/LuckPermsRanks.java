package com.bx.ultimateDonutSmp2.hooks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Which ranks of a player run out one day. Only to be used while LuckPerms is on the server. */
public final class LuckPermsRanks {

    private LuckPermsRanks() {
    }

    public record TemporaryRank(String name, Instant endsAt) {
    }

    /** The one that ends first comes first. Empty for somebody who isn't loaded. */
    public static List<TemporaryRank> of(UUID playerId) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        User user = luckPerms.getUserManager().getUser(playerId);
        if (user == null) {
            return List.of();
        }
        return user.getNodes(NodeType.INHERITANCE).stream()
                .filter(node -> node.getExpiry() != null && !node.hasExpired())
                .map(node -> new TemporaryRank(nameOf(luckPerms, node.getGroupName()), node.getExpiry()))
                .sorted(Comparator.comparing(TemporaryRank::endsAt))
                .toList();
    }

    private static String nameOf(LuckPerms luckPerms, String groupName) {
        Group group = luckPerms.getGroupManager().getGroup(groupName);
        String displayName = group == null ? null : group.getDisplayName();
        return displayName == null || displayName.isBlank() ? groupName : displayName;
    }
}
