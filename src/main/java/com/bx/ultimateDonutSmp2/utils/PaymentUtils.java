package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.FriendsManager;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class PaymentUtils {

    private PaymentUtils() {
    }

    /** Checked before a confirm screen opens, so nobody confirms a payment to a mistyped name. */
    public static boolean canFindRecipient(UltimateDonutSmp2 plugin, Player sender, String targetName) {
        return findRecipient(plugin, sender, targetName) != null;
    }

    public static boolean transferMoney(UltimateDonutSmp2 plugin, Player sender, String targetName, double amount) {
        if (targetName.equalsIgnoreCase(sender.getName())) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.SELF-PAY-BLOCKED")));
            return false;
        }
        if (amount <= 0) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.AMOUNT-TOO-LOW")));
            return false;
        }

        Recipient target = findRecipient(plugin, sender, targetName);
        if (target == null) {
            sender.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return false;
        }

        if (target.uuid().equals(sender.getUniqueId())) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.SELF-PAY-BLOCKED")));
            return false;
        }
        PlayerData senderData = plugin.getPlayerDataManager().get(sender);
        if (target.data() == null) {
            sender.sendMessage(ColorUtils.toComponent("&cThere is no data for that player."));
            return false;
        }
        if (refusesPayment(plugin, sender, target, "BALANCE.PAY.TARGET-REFUSES-PAYMENTS")) {
            return false;
        }
        if (senderData == null) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.MONEY-SHORT")));
            return false;
        }
        if (!plugin.getEconomyManager().has(sender, amount)) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.MONEY-SHORT")));
            return false;
        }
        double tax = plugin.getEconomyManager().getPaymentTax(amount);
        if (!plugin.getEconomyManager().has(sender, amount + tax)) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                    "BALANCE.PAY.TAX-SHORT",
                    "{tax}", plugin.getCurrencyManager().formatMoney(tax),
                    "{total}", plugin.getCurrencyManager().formatMoney(amount + tax))));
            return false;
        }

        var transferResult = plugin.getEconomyManager().transfer(
                sender.getUniqueId(),
                sender.getName(),
                target.uuid(),
                target.name(),
                amount,
                tax,
                EconomyReason.PLAYER_PAY
        );
        if (!transferResult.success()) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.PAY.PAYMENT-FAILED")));
            return false;
        }

        String sent = plugin.getConfigManager().getMessage(
                "BALANCE.PAY.SENT",
                "{player}", target.publicName(),
                "{amount}", compactMoneyAmount(plugin, amount),
                "{amount_full}", fullMoneyAmount(plugin, amount),
                "{money}", plugin.getCurrencyManager().formatMoneyCompact(amount),
                "{money_full}", fullMoney(plugin, amount));
        if (tax > 0D) {
            sent += plugin.getConfigManager().getMessage(
                    "BALANCE.PAY.TAX-NOTE",
                    "{tax}", plugin.getCurrencyManager().formatMoney(tax),
                    "{percent}", TaxUtils.formatPercent(plugin.getEconomyManager().getPaymentTaxPercent()));
        }
        sender.sendMessage(ColorUtils.toComponent(sent));
        SoundUtils.play(plugin, sender, plugin.getConfigManager().getSound("PAY.SUCCESS"), PlayerSettingUtils.SoundChannel.NOTIFICATION);
        String senderName = plugin.getHideManager().publicName(sender);
        if (target.online() != null) {
            tellMoneyReceived(plugin, target.online(), sender.getUniqueId(), senderName, amount);
        } else {
            plugin.getCrossServerManager().sendNotice(
                    target.uuid(), CrossServerManager.NOTICE_MONEY_PAID, senderName, Double.toString(amount),
                    sender.getUniqueId().toString());
        }
        return true;
    }

    /** Tells a player on this server that somebody paid them, wherever that somebody is. */
    public static void tellMoneyReceived(UltimateDonutSmp2 plugin, Player target, UUID senderUuid, String senderName,
                                         double amount) {
        if (wantsPaymentAlert(plugin, target, senderUuid)) {
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                    "BALANCE.PAY.ARRIVED",
                    "{player}", senderName,
                    "{amount}", compactMoneyAmount(plugin, amount),
                    "{amount_full}", fullMoneyAmount(plugin, amount),
                    "{money}", plugin.getCurrencyManager().formatMoneyCompact(amount),
                    "{money_full}", fullMoney(plugin, amount)))));
            SoundUtils.play(plugin, target, plugin.getConfigManager().getSound("PAY.SUCCESS"), PlayerSettingUtils.SoundChannel.NOTIFICATION);
        }
    }

    public static boolean transferShards(UltimateDonutSmp2 plugin, Player sender, String targetName, long amount) {
        if (targetName.equalsIgnoreCase(sender.getName())) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.SELF-PAY-BLOCKED")));
            return false;
        }
        if (amount <= 0) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.AMOUNT-TOO-LOW")));
            return false;
        }

        Recipient target = findRecipient(plugin, sender, targetName);
        if (target == null) {
            sender.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return false;
        }

        if (target.uuid().equals(sender.getUniqueId())) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.SELF-PAY-BLOCKED")));
            return false;
        }
        PlayerData senderData = plugin.getPlayerDataManager().get(sender);
        if (target.data() == null) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.UNKNOWN-TARGET")));
            return false;
        }
        if (refusesPayment(plugin, sender, target, "SHARD_PAY.TARGET-REFUSES-PAYMENTS")) {
            return false;
        }
        if (senderData == null || !senderData.hasShards(amount)) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.SHARDS-SHORT")));
            return false;
        }

        senderData.removeShards(amount);
        target.data().addShards(amount);
        if (target.online() == null) {
            // Nobody on this server holds the recipient, so their change has to be written now. The
            // sender's goes with it, or a crash before the next autosave would pay it out twice.
            plugin.getDatabaseManager().savePlayerBalances(senderData);
            plugin.getDatabaseManager().savePlayerBalances(target.data());
        }

        sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                "SHARD_PAY.SENT",
                "{player}", target.publicName(),
                "{amount}", String.valueOf(amount),
                "{shards}", plugin.getCurrencyManager().formatShards(amount))));
        SoundUtils.play(plugin, sender, plugin.getConfigManager().getSound("PAY.SUCCESS"), PlayerSettingUtils.SoundChannel.NOTIFICATION);
        String senderName = plugin.getHideManager().publicName(sender);
        if (target.online() != null) {
            tellShardsReceived(plugin, target.online(), sender.getUniqueId(), senderName, amount);
        } else {
            plugin.getCrossServerManager().sendNotice(
                    target.uuid(), CrossServerManager.NOTICE_SHARDS_PAID, senderName, Long.toString(amount),
                    sender.getUniqueId().toString());
        }
        return true;
    }

    /** The shards counterpart of {@link #tellMoneyReceived}. */
    public static void tellShardsReceived(UltimateDonutSmp2 plugin, Player target, UUID senderUuid, String senderName,
                                          long amount) {
        if (wantsPaymentAlert(plugin, target, senderUuid)) {
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                    "SHARD_PAY.ARRIVED",
                    "{player}", senderName,
                    "{amount}", String.valueOf(amount),
                    "{shards}", plugin.getCurrencyManager().formatShards(amount)))));
            SoundUtils.play(plugin, target, plugin.getConfigManager().getSound("PAY.SUCCESS"), PlayerSettingUtils.SoundChannel.NOTIFICATION);
        }
    }

    private static boolean wantsPaymentAlert(UltimateDonutSmp2 plugin, Player target, UUID senderUuid) {
        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        return targetData != null && targetData.isPayAlertsEnabled()
                && (senderUuid == null || plugin.getFriendsManager() == null
                || !plugin.getFriendsManager().isPaymentAlertBlocked(senderUuid, target.getUniqueId()));
    }

    /** Somebody who can be paid. {@code online} is null while they are on another server. */
    private record Recipient(UUID uuid, String name, String publicName, PlayerData data, Player online) {
    }

    /** Looks on this server first, then on the rest of the network. */
    private static Recipient findRecipient(UltimateDonutSmp2 plugin, Player sender, String targetName) {
        Player online = plugin.getHideManager().findOnlinePlayer(sender, targetName);
        if (online != null) {
            return new Recipient(online.getUniqueId(), online.getName(), plugin.getHideManager().publicName(online),
                    plugin.getPlayerDataManager().get(online), online);
        }
        CrossServerManager crossServer = plugin.getCrossServerManager();
        NetworkRoster.RemotePlayer remote = crossServer == null ? null : crossServer.findRemotePlayer(sender, targetName);
        if (remote == null) {
            return null;
        }
        return new Recipient(remote.uuid(), remote.name(), remote.publicName(),
                plugin.getDatabaseManager().loadPlayer(remote.uuid()), null);
    }

    private static boolean refusesPayment(UltimateDonutSmp2 plugin, Player sender, Recipient target, String disabledMessage) {
        if (target.data().getPaymentsChoice() == ThreeChoice.OFF) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(disabledMessage)));
            return true;
        }
        FriendsManager friends = plugin.getFriendsManager();
        if (target.data().getPaymentsChoice() == ThreeChoice.FRIENDS_FOLLOWED
                && (friends == null || !friends.isFollowing(target.uuid(), sender.getUniqueId()))) {
            sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn(
                    "&c{1} only accepts payments from friends/followed.",
                    target.publicName())));
            return true;
        }
        if (friends != null && friends.isPaymentBlocked(sender.getUniqueId(), target.uuid())) {
            sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn(
                    "&c{1} has disabled payments from you.",
                    target.publicName())));
            return true;
        }
        return false;
    }

    private static String compactMoneyAmount(UltimateDonutSmp2 plugin, double amount) {
        return plugin.getCurrencyManager().formatCompactAmount(CurrencyManager.CurrencyType.MONEY, amount);
    }

    private static String fullMoneyAmount(UltimateDonutSmp2 plugin, double amount) {
        return plugin.getCurrencyManager().formatAmount(CurrencyManager.CurrencyType.MONEY, amount);
    }

    private static String fullMoney(UltimateDonutSmp2 plugin, double amount) {
        return plugin.getCurrencyManager().format(CurrencyManager.CurrencyType.MONEY, amount, false);
    }
}
