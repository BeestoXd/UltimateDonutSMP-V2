package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.menus.TeamDisbandConfirmMenu;
import com.bx.ultimateDonutSmp2.menus.TeamInfoMenu;
import com.bx.ultimateDonutSmp2.menus.TeamMenu;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.Team;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Supplier;

public class TeamCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public TeamCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        if (!plugin.getFeatureManager().isEnabled(com.bx.ultimateDonutSmp2.managers.FeatureManager.Feature.TEAMS)
                || !plugin.getConfigManager().isCommandEnabled("TEAM")) {
            player.sendMessage(ColorUtils.toComponent("&cTeams are currently disabled."));
            return true;
        }

        if (args.length == 0) {
            new TeamMenu(plugin).open(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> handleCreate(player, args);
            case "disband" -> handleDisband(player);
            case "invite" -> handleInvite(player, args);
            case "join" -> handleJoin(player, args);
            case "leave" -> handleLeave(player);
            case "kick" -> handleKick(player, args);
            case "home" -> handleHome(player);
            case "sethome" -> handleSetHome(player);
            case "delhome" -> handleDeleteHome(player);
            case "chat" -> handleChat(player);
            case "info" -> handleInfo(player, args);
            case "pvp" -> handlePvp(player);
            default -> new TeamMenu(plugin).open(player);
        }
        return true;
    }

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            send(player, "&cUsage: /team create <name>");
            return;
        }

        String name = args[1];
        if (!plugin.getTeamManager().isValidName(name)) {
            send(player, "&cTeam name must be 3-5 alphanumeric characters.");
            return;
        }
        if (plugin.getTeamManager().isInTeam(player)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.ALREADY-A-MEMBER"));
            return;
        }
        if (plugin.getTeamManager().teamExists(name)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NAME-TAKEN"));
            return;
        }

        plugin.getTeamManager().createTeam(player, name);
        send(player, plugin.getConfigManager().getMessage("TEAM.CREATED"));
    }

    private void handleDisband(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!team.isLeader(player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.LEADER-ONLY"));
            return;
        }

        new TeamDisbandConfirmMenu(plugin).open(player);
    }

    private void handleInvite(Player player, String[] args) {
        if (args.length < 2) {
            send(player, "&cUsage: /team invite <player>");
            return;
        }

        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canManageTeammates(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-MANAGE-PERMISSION"));
            return;
        }
        if (args[1].equalsIgnoreCase(player.getName())) {
            send(player, "&cPick somebody other than yourself.");
            return;
        }

        int maxMembers = plugin.getConfigManager().getConfig().getInt("TEAM.MAX-MEMBERS", 10);
        if (team.getMemberCount() >= maxMembers) {
            send(player, plugin.getConfigManager().getMessage("TEAM.ROSTER-FULL"));
            return;
        }

        Player target = plugin.getHideManager().findOnlinePlayer(player, args[1]);
        if (target == null) {
            CrossServerManager crossServer = plugin.getCrossServerManager();
            NetworkRoster.RemotePlayer remote = crossServer == null ? null : crossServer.findRemotePlayer(player, args[1]);
            if (remote == null) {
                send(player, "&cThat player is offline.");
            } else {
                crossServer.sendTeamInvite(player, remote, team.getName());
            }
            return;
        }

        if (target.getUniqueId().equals(player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.SELF-INVITE-BLOCKED"));
            return;
        }
        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (targetData != null && !targetData.isTeamInvitesEnabled()) {
            send(player, plugin.getConfigManager().getMessage("TEAM.TARGET-REFUSES-INVITES"));
            return;
        }
        if (plugin.getTeamManager().isInTeam(target)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.TARGET-HAS-TEAM", "{player}", publicName(target)));
            return;
        }

        plugin.getTeamManager().sendInvite(player, target);
        send(player, plugin.getConfigManager().getMessage("TEAM.INVITE-DELIVERED", "{player}", publicName(target)));
        showInvite(target, team.getName());
    }

    /** The clickable invite line, for an invite from this server or another one. */
    public void showInvite(Player target, String teamName) {
        Viewer.run(target, () -> showInviteLine(target, teamName));
    }

    private void showInviteLine(Player target, String teamName) {
        String joinCommand = "/team join " + teamName;
        TextComponent inviteMessage = ColorUtils.toBaseComponent(
                plugin.getConfigManager().getMessage("TEAM.INVITE-LINE", "{team}", teamName));
        inviteMessage.addExtra(" ");
        TextComponent joinPart = ColorUtils.toBaseComponent(plugin.getConfigManager().getMessage("TEAM.INVITE-CLICK-LINE"));
        joinPart.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, joinCommand));
        joinPart.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT,
                ColorUtils.toBaseComponents(plugin.getConfigManager().getMessage("TEAM.INVITE-HOVER", "{team}", teamName))
        ));
        inviteMessage.addExtra(joinPart);
        target.spigot().sendMessage(inviteMessage);
        if (BedrockPlayers.isBedrock(target)) {
            // Bedrock has no chat lines to click on.
            send(target, plugin.getConfigManager().getMessage("TEAM.INVITE-COMMAND-LINE", "{command}", joinCommand));
        }
    }

    private void handleJoin(Player player, String[] args) {
        if (args.length < 2) {
            send(player, "&cUsage: /team join <team>");
            return;
        }
        if (plugin.getTeamManager().isInTeam(player)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.ALREADY-A-MEMBER"));
            return;
        }

        String teamName = args[1];
        if (!plugin.getTeamManager().hasInviteFrom(player, teamName)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-OPEN-INVITES", "{team}", teamName));
            return;
        }

        boolean joined = plugin.getTeamManager().joinTeam(player, teamName);
        if (!joined) {
            send(player, plugin.getConfigManager().getMessage("TEAM.ROSTER-FULL"));
            return;
        }

        Team team = plugin.getTeamManager().getTeam(player);
        String resolvedTeamName = team != null ? team.getName() : teamName;
        send(player, plugin.getConfigManager().getMessage("TEAM.JOINED", "{team}", resolvedTeamName));

        if (team != null) {
            Supplier<String> broadcast = () -> plugin.getConfigManager().getMessage(
                    "TEAM.JOIN-BROADCAST", "{player}", publicName(player));
            for (UUID memberUuid : team.getMemberUuids()) {
                Player member = Bukkit.getPlayer(memberUuid);
                if (member != null && !member.getUniqueId().equals(player.getUniqueId())) {
                    Viewer.tell(member, broadcast);
                }
            }
            if (plugin.getCrossServerManager() != null) {
                plugin.getCrossServerManager().announceTeamLine(
                        team.getName(), player.getUniqueId(),
                        ColorUtils.toBaseComponent(Viewer.call(null, broadcast)));
            }
        }
    }

    private void handleLeave(Player player) {
        if (!plugin.getTeamManager().isInTeam(player)) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }

        Team team = plugin.getTeamManager().getTeam(player);
        if (team != null && team.isLeader(player.getUniqueId())) {
            new TeamDisbandConfirmMenu(plugin).open(player);
            return;
        }

        plugin.getTeamManager().leaveTeam(player);
        send(player, "&7You are no longer in a team.");
    }

    private void handleKick(Player player, String[] args) {
        if (args.length < 2) {
            send(player, "&cUsage: /team kick <player>");
            return;
        }

        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canManageTeammates(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-MANAGE-PERMISSION"));
            return;
        }
        if (args[1].equalsIgnoreCase(player.getName())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.SELF-KICK-BLOCKED"));
            return;
        }

        UUID targetUuid = resolvePlayerUuid(player, args[1]);
        if (targetUuid == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.UNKNOWN-TEAM"));
            return;
        }

        boolean kicked = plugin.getTeamManager().kickMember(team, targetUuid);
        send(player, kicked
                ? plugin.getConfigManager().getMessage("TEAM.MEMBER-REMOVED", "{player}", args[1])
                : plugin.getConfigManager().getMessage("TEAM.TARGET-NOT-A-MEMBER", "{player}", args[1]));
    }

    private void handleHome(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canVisitHome(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-VISIT-HOME-PERMISSION"));
            return;
        }
        if (!team.hasHome()) {
            send(player, plugin.getConfigManager().getMessage("TEAM.HOME-MISSING"));
            return;
        }

        plugin.getTeleportManager().queue(player, team.getHome(), "TEAM-HOME", null);
    }

    private void handleSetHome(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canEditHome(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-EDIT-HOME-PERMISSION"));
            return;
        }

        team.setHome(player.getLocation());
        plugin.getTeamManager().save(team);
        send(player, plugin.getConfigManager().getMessage("TEAM.HOME-SAVED"));
    }

    private void handleDeleteHome(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canEditHome(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-EDIT-HOME-PERMISSION"));
            return;
        }
        if (!team.hasHome()) {
            send(player, plugin.getConfigManager().getMessage("TEAM.HOME-MISSING"));
            return;
        }

        team.setHome(null);
        plugin.getTeamManager().save(team);
        send(player, plugin.getConfigManager().getMessage("TEAM.HOME-REMOVED"));
    }

    private void handleChat(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().canUseTeamChat(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-TEAM-CHAT-PERMISSION"));
            return;
        }

        plugin.getTeamManager().toggleTeamChat(player.getUniqueId());
        boolean enabled = plugin.getTeamManager().isTeamChatEnabled(player.getUniqueId());
        send(player, enabled
                ? plugin.getConfigManager().getMessage("TEAM.CHAT-MODE-ON")
                : plugin.getConfigManager().getMessage("TEAM.CHAT-MODE-OFF"));
    }

    private void handleInfo(Player player, String[] args) {
        Team own = args.length < 2 ? plugin.getTeamManager().getTeam(player) : null;
        if (args.length < 2 && own == null) {
            send(player, "&cUsage: /team info <team>");
            return;
        }

        Team team = own != null ? own : plugin.getTeamManager().getTeam(args[1]);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.UNKNOWN-TEAM"));
            return;
        }

        new TeamInfoMenu(plugin, team).open(player);
    }

    private void handlePvp(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NOT-A-MEMBER"));
            return;
        }
        if (!plugin.getTeamManager().toggleFriendlyFire(team, player.getUniqueId())) {
            send(player, plugin.getConfigManager().getMessage("TEAM.NO-PVP-PERMISSION"));
            return;
        }

        send(player, team.isFriendlyFireEnabled()
                ? plugin.getConfigManager().getMessage("TEAM.TEAM-PVP-ENABLED")
                : plugin.getConfigManager().getMessage("TEAM.TEAM-PVP-DISABLED"));
    }

    private UUID resolvePlayerUuid(Player viewer, String name) {
        Player online = plugin.getHideManager().findOnlinePlayer(viewer, name);
        if (online != null) {
            return online.getUniqueId();
        }

        UUID storedUuid = plugin.getDatabaseManager().findPlayerUuidByUsername(name);
        if (storedUuid != null) {
            if (plugin.getHideManager().isHidden(storedUuid)
                    && !plugin.getHideManager().canSeeRealIdentity(viewer)) {
                return null;
            }
            return storedUuid;
        }

        return Bukkit.getOfflinePlayer(name).hasPlayedBefore()
                ? Bukkit.getOfflinePlayer(name).getUniqueId()
                : null;
    }

    private void send(Player player, String message) {
        player.sendMessage(ColorUtils.toComponent(message));
    }

    private String publicName(Player player) {
        return plugin.getHideManager().publicName(player);
    }
}
