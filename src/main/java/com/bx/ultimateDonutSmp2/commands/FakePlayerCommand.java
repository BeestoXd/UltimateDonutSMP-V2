package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FakePlayerManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FakePlayerCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public FakePlayerCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        FakePlayerManager manager = plugin.getFakePlayerManager();
        if (!PermissionUtils.has(sender, FakePlayerManager.USE_PERMISSION)) {
            send(sender, manager == null
                    ? "&cYou are not allowed to do that."
                    : manager.publicMessage("NO-PERMISSION", "&cYou are not allowed to do that."));
            return true;
        }

        if (!(sender instanceof Player player)) {
            send(sender, manager == null
                    ? "&cOnly players can use this command."
                    : manager.publicMessage("PLAYER-ONLY", "&conly players can use this command."));
            return true;
        }

        if (manager == null || !manager.isAvailable()) {
            send(sender, manager == null
                    ? "&cProtocolLib is required for /fakeplayer. Install ProtocolLib and restart the server."
                    : manager.publicMessage(
                            "DEPENDENCY-MISSING",
                            "&cprotocollib is required for /fakeplayer. install protocollib and restart the server."
                    ));
            return true;
        }

        if (!manager.usesDefaultSkin()) {
            send(sender, manager.publicMessage(
                    "SKIN-LOOKUP",
                    "&7checking skin data..."
            ));
        }
        manager.spawnAsync(player, result -> send(sender, result.message()));
        return true;
    }

    private void send(CommandSender sender, String message) {
        sender.sendMessage(ColorUtils.toComponent(message));
    }
}
