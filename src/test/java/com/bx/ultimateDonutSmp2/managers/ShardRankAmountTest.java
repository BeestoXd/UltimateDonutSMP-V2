package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShardRankAmountTest {

    @Test
    void returnsFallbackWhenPlayerHasNoRankPermission() {
        Player player = playerWithPermissions(Set.of());
        long resolved = ShardManager.resolveRankAmount(
                player,
                1L,
                Map.of("ultimatedonutsmp2.shards.rank.vip", 3L),
                "ultimatedonutsmp2.shards.afk.amount."
        );
        assertEquals(1L, resolved);
    }

    @Test
    void picksHighestMatchingConfiguredPermission() {
        Player player = playerWithPermissions(Set.of(
                "ultimatedonutsmp2.shards.rank.vip",
                "ultimatedonutsmp2.shards.rank.mvp"
        ));
        long resolved = ShardManager.resolveRankAmount(
                player,
                1L,
                Map.of(
                        "ultimatedonutsmp2.shards.rank.vip", 2L,
                        "ultimatedonutsmp2.shards.rank.mvp", 5L,
                        "ultimatedonutsmp2.shards.rank.legend", 10L
                ),
                "ultimatedonutsmp2.shards.afk.amount."
        );
        assertEquals(5L, resolved);
    }

    @Test
    void picksHighestDirectNumberedPermissionAcrossPrefixes() {
        Player player = playerWithPermissions(Set.of(
                "ultimatedonutsmp2.shards.afk.amount.4",
                "ultimatedonutsmp2.shards.region.spawn.amount.7"
        ));
        long resolved = ShardManager.resolveRankAmount(
                player,
                1L,
                Map.of("ultimatedonutsmp2.shards.rank.vip", 2L),
                "ultimatedonutsmp2.shards.region.spawn.amount.",
                "ultimatedonutsmp2.shards.afk.amount."
        );
        assertEquals(7L, resolved);
    }

    @Test
    void readsOnlyPositiveNumbersFromRankAmountsSection() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("RANK-AMOUNTS.ultimatedonutsmp2.shards.rank.vip", 2);
        yaml.set("RANK-AMOUNTS.ultimatedonutsmp2.shards.rank.zero", 0);
        yaml.set("RANK-AMOUNTS.ultimatedonutsmp2.shards.rank.invalid", "bad");

        Map<String, Long> parsed = ShardManager.readRankAmounts(yaml.getConfigurationSection("RANK-AMOUNTS"));
        assertEquals(Map.of("ultimatedonutsmp2.shards.rank.vip", 2L), parsed);
    }

    private static Player playerWithPermissions(Set<String> permissions) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "hasPermission" -> {
                            String perm = args[0] == null ? "" : String.valueOf(args[0]);
                            return permissions.contains(perm);
                        }
                        case "isPermissionSet" -> {
                            String perm = args[0] == null ? "" : String.valueOf(args[0]);
                            return permissions.contains(perm);
                        }
                        case "isOp" -> {
                            return false;
                        }
                        case "getEffectivePermissions" -> {
                            Set<PermissionAttachmentInfo> infos = new LinkedHashSet<>();
                            for (String perm : permissions) {
                                infos.add(new PermissionAttachmentInfo((Player) proxy, perm, null, true));
                            }
                            return infos;
                        }
                        default -> {
                            return null;
                        }
                    }
                }
        );
    }
}
