package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.VoiceChatConsentManager;
import com.bx.ultimateDonutSmp2.models.PunishmentRecord;
import com.bx.ultimateDonutSmp2.models.PunishmentType;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * The punishment message text, and the delivery of it, shared by the direct punishment commands and
 * by {@code /offend}. Both used to carry their own copy, so every new punishment type had to be
 * added in two places, and the switch in {@link #applyRuntimeEffect} is a statement rather than an
 * expression: the compiler never checked that the two copies handled the same set of types.
 *
 * <p>The two callers differ in one respect. The direct commands close the message with a line of
 * advice (where to appeal, whether to join again); {@code /offend} leaves it off. That is what
 * {@code closingAdvice} selects between.
 *
 * <p>In cross-server mode the target may be online on another server. Then the record goes out over
 * Redis, and that server delivers the same effect to them.
 */
public class PunishmentMessages {

    private final UltimateDonutSmp2 plugin;
    private final boolean closingAdvice;

    public PunishmentMessages(UltimateDonutSmp2 plugin, boolean closingAdvice) {
        this.plugin = plugin;
        this.closingAdvice = closingAdvice;
    }

    public void applyRuntimeEffect(PunishmentType type, Player onlineTarget, PunishmentRecord record) {
        if (onlineTarget == null) {
            CrossServerManager crossServer = plugin.getCrossServerManager();
            if (crossServer != null && record != null && record.getId() > 0L) {
                crossServer.announcePunishment(record.getId(), closingAdvice);
            }
            return;
        }

        switch (type) {
            case BAN, BLACKLIST, KICK -> onlineTarget.kickPlayer(ColorUtils.toComponent(build(record)));
            case WARN -> Viewer.run(onlineTarget, () -> onlineTarget.sendMessage(ColorUtils.toComponent(
                    plugin.getConfigManager().getMessageOrDefault(
                            "PUNISHMENTS.WARN-RECEIVED",
                            "&cWarning: &f{reason}",
                            "{reason}", record.getReason()
                    )
            )));
            case MUTE -> Viewer.run(onlineTarget, () -> onlineTarget.sendMessage(ColorUtils.toComponent(build(record))));
            case VOICE_MUTE -> {
                refreshVoiceMute(onlineTarget.getUniqueId(), onlineTarget.getName());
                Viewer.run(onlineTarget, () -> onlineTarget.sendMessage(ColorUtils.toComponent(build(record))));
            }
        }
    }

    /**
     * The microphone gate reads a cache rather than the database, so a voice mute only takes hold
     * once that cache has been told about the record that was just written or removed.
     */
    void refreshVoiceMute(UUID targetUuid, String targetName) {
        VoiceChatConsentManager manager = plugin.getVoiceChatConsentManager();
        if (manager != null) {
            manager.refreshVoiceMute(targetUuid, targetName);
        }
        CrossServerManager crossServer = plugin.getCrossServerManager();
        if (crossServer != null) {
            crossServer.announceVoiceMuteChanged(targetUuid);
        }
    }

    /** The message a punished player is shown, with the reason, the time left and who issued it. */
    public String build(PunishmentRecord record) {
        return plugin.getConfigManager().getMessageOrDefault(
                messagePath(record.getType()),
                defaultMessage(record.getType()),
                placeholders(record)
        );
    }

    static String messagePath(PunishmentType type) {
        return switch (type) {
            case BAN -> "PUNISHMENTS.BAN";
            case KICK -> "PUNISHMENTS.KICK";
            case MUTE -> "PUNISHMENTS.MUTE";
            case VOICE_MUTE -> "PUNISHMENTS.VOICE-MUTE";
            case BLACKLIST -> "PUNISHMENTS.BLACKLIST";
            case WARN -> "PUNISHMENTS.WARN-RECEIVED";
        };
    }

    String defaultMessage(PunishmentType type) {
        String advice = closingAdvice ? closingAdvice(type) : "";
        return advice.isEmpty() ? messageBody(type) : messageBody(type) + "\n\n" + advice;
    }

    /** The message without the closing line of advice. */
    static String messageBody(PunishmentType type) {
        return switch (type) {
            case BAN -> "&c&lYou are banned from this server\n\n&7Why: &f%reason%\n&7Ends: &f%nicest_expiration%\n&7Decided by: &f%issuer%";
            case KICK -> "&c&lYou were kicked from the server\n\n&7Why: &f%reason%\n&7Decided by: &f%issuer%";
            case VOICE_MUTE -> "&c&lYour microphone is muted\n\n&7Why: &f%reason%\n&7Ends: &f%nicest_expiration%\n&7Decided by: &f%issuer%";
            case MUTE -> "&c&lYour chat is muted\n\n&7Why: &f%reason%\n&7Ends: &f%nicest_expiration%\n&7Decided by: &f%issuer%";
            case BLACKLIST -> "&4&lYou are blacklisted on this server\n\n&7Why: &f%reason%\n&7Decided by: &f%issuer%";
            case WARN -> "&cwarning: &f{reason}";
        };
    }

    /** The closing line the direct commands add. A warning carries none. */
    static String closingAdvice(PunishmentType type) {
        return switch (type) {
            case BAN -> "&7Think this is a mistake? &fdiscord.gg/yourserver";
            case KICK -> "&7You are free to join again.";
            case VOICE_MUTE -> "&7Other players don't hear you.";
            case MUTE -> "&7Other players don't see what you write.";
            case BLACKLIST -> "&4A blacklist does not run out.";
            case WARN -> "";
        };
    }

    String[] placeholders(PunishmentRecord record) {
        String expires = formatExpires(record);
        String issuer = formatIssuer(record);
        String reason = record == null || record.getReason() == null ? "" : record.getReason();
        String player = record == null || record.getTargetNameSnapshot() == null ? "" : record.getTargetNameSnapshot();
        String id = record == null ? "" : String.valueOf(record.getId());
        String type = record == null || record.getType() == null ? "" : record.getType().name();

        return new String[]{
                "%reason%", reason,
                "{reason}", reason,

                "%nicest_expiration%", expires,
                "{nicest_expiration}", expires,
                "%expires%", expires,
                "{expires}", expires,
                "%expires_at%", expires,
                "{expires_at}", expires,
                "%expiration%", expires,
                "{expiration}", expires,
                "%expiry%", expires,
                "{expiry}", expires,
                "%duration%", expires,
                "{duration}", expires,

                "%issuer%", issuer,
                "{issuer}", issuer,
                "%staff%", issuer,
                "{staff}", issuer,
                "%by%", issuer,
                "{by}", issuer,

                "%player%", player,
                "{player}", player,
                "%target%", player,
                "{target}", player,

                "%id%", id,
                "{id}", id,

                "%type%", type,
                "{type}", type
        };
    }

    private String formatExpires(PunishmentRecord record) {
        if (record == null || record.getExpiresAt() == null) {
            return "Permanent";
        }
        long remainingSeconds = Math.max(0L, (record.getExpiresAt() - System.currentTimeMillis()) / 1000L);
        if (remainingSeconds <= 0L) {
            return "Expired";
        }
        if (plugin != null && plugin.getLanguageManager() != null) {
            return plugin.getLanguageManager().formatDuration(remainingSeconds);
        }
        return NumberUtils.formatCountdown(remainingSeconds);
    }

    private static String formatIssuer(PunishmentRecord record) {
        if (record == null) return "unknown";
        String issuer = record.getIssuerNameSnapshot();
        return issuer == null || issuer.isBlank() ? "unknown" : issuer;
    }
}
