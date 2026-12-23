package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.Home;
import com.bx.ultimateDonutSmp2.models.Team;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.LazyLocation;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.floodgate.api.FloodgateApi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Homes as Bedrock forms, for /homes and for the server menu. The Java dialog would come through as a
 * form too, but its icon picker sends every item in the game as one list, and that freezes Bedrock.
 *
 * <p>A form covers the chat, so what went wrong or right is written into the next form.
 */
public final class HomeBedrockManager {

    /** The Java dialog stops typing at this length. */
    private static final int MAX_NAME_LENGTH = 16;

    private final UltimateDonutSmp2 plugin;

    public HomeBedrockManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public boolean isBedrockPlayer(Player player) {
        if (player == null || !enabled()) {
            return false;
        }
        try {
            return FloodgateApi.getInstance().isFloodgatePlayer(player.getUniqueId());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public boolean openMain(Player player) {
        return openMain(player, "");
    }

    private boolean openMain(Player player, String notice) {
        if (!isBedrockPlayer(player)) {
            return false;
        }

        List<Home> homes = plugin.getHomeManager().getHomes(player.getUniqueId());
        int maxHomes = plugin.getHomeManager().getMaxHomes(player);
        List<Runnable> actions = new ArrayList<>();
        SimpleForm.Builder form = SimpleForm.builder()
                .title(title())
                .content(notice + text("COUNT", "Homes ({count}/{max}):",
                        "{count}", String.valueOf(homes.size()), "{max}", String.valueOf(maxHomes)));

        if (homes.size() < maxHomes) {
            button(form, actions, text("NEW", "Set new home"),
                    () -> openCreateForm(player, nextAvailableHomeName(player), ""));
        } else {
            button(form, actions, text("LIMIT", "Home limit reached"),
                    () -> openMain(player, limitReached()));
        }

        Team team = plugin.getFeatureManager().isEnabled(FeatureManager.Feature.TEAMS)
                ? plugin.getTeamManager().getTeam(player)
                : null;
        if (team != null) {
            button(form, actions, team.hasHome()
                            ? text("TEAM", "Team home")
                            : text("TEAM_UNSET", "Team home (not set)"),
                    () -> openTeamHomeOptions(player));
        }

        for (Home home : homes) {
            String server = plugin.getCrossServerManager().remoteServerName(home.getLocation());
            button(form, actions, server == null
                            ? text("ENTRY", "{home}\n({world})",
                                    "{home}", home.getName(), "{world}", worldName(home.getLocation()))
                            : text("ENTRY_OTHER_SERVER", "{home}\n({world}, {server})",
                                    "{home}", home.getName(), "{world}", worldName(home.getLocation()),
                                    "{server}", server),
                    () -> openHomeOptions(player, home));
        }
        return send(player, form, actions);
    }

    private void openHomeOptions(Player player, Home home) {
        List<Runnable> actions = new ArrayList<>();
        SimpleForm.Builder form = SimpleForm.builder().title(home.getName());
        button(form, actions, text("TELEPORT", "Teleport"),
                () -> plugin.getTeleportManager().queue(player, home.getLocation(), "HOME", null));
        button(form, actions, text("RENAME", "Rename"), () -> openRenameForm(player, home, home.getName(), ""));
        button(form, actions, text("DELETE", "Delete"), () -> openDeleteConfirmation(player, home));
        button(form, actions, text("BACK", "Back"), () -> openMain(player));
        send(player, form, actions);
    }

    private void openDeleteConfirmation(Player player, Home home) {
        confirm(player,
                text("DELETE_TITLE", "Delete {home}?", "{home}", home.getName()),
                () -> {
                    boolean deleted = plugin.getHomeManager().deleteHome(player.getUniqueId(), home.getName());
                    openMain(player, deleted
                            ? done(plugin.getConfigManager().getMessage("HOME.DELETED"))
                            : problem(text("NOT_FOUND", "That home doesn't exist any more.")));
                },
                () -> openHomeOptions(player, home));
    }

    /** For /delhome without a name. */
    public void openDeleteSelect(Player player) {
        if (!isBedrockPlayer(player)) {
            return;
        }
        List<Home> homes = plugin.getHomeManager().getHomes(player.getUniqueId());
        if (homes.isEmpty()) {
            player.sendMessage(ColorUtils.toComponent("&c" + text("NONE", "You don't have any homes to delete.")));
            return;
        }

        List<Runnable> actions = new ArrayList<>();
        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("PICK_DELETE_TITLE", "Delete a home"))
                .content(text("PICK_DELETE_CONTENT", "Choose the home to delete."));
        button(form, actions, text("BACK", "Back"), () -> openMain(player));
        for (Home home : homes) {
            button(form, actions, home.getName(), () -> openDeleteConfirmation(player, home));
        }
        send(player, form, actions);
    }

    private void openRenameForm(Player player, Home home, String typed, String notice) {
        ask(player,
                text("RENAME_TITLE", "Rename {home}", "{home}", home.getName()),
                notice + text("RENAME_INPUT", "New name"),
                typed,
                name -> {
                    String problem = nameProblem(name);
                    if (problem == null && !plugin.getHomeManager()
                            .renameHome(player.getUniqueId(), home.getName(), name)) {
                        problem = plugin.getConfigManager().getMessage("HOME.ALREADY-EXISTS");
                    }
                    if (problem != null) {
                        openRenameForm(player, home, name, problem(problem));
                        return;
                    }
                    openMain(player, done(plugin.getConfigManager()
                            .getMessage("HOME.RENAME-SUCCESS", "{name}", name)));
                },
                () -> openHomeOptions(player, home));
    }

    private void openCreateForm(Player player, String typed, String notice) {
        ask(player,
                text("CREATE_TITLE", "Set new home"),
                notice + text("CREATE_INPUT", "Home name"),
                typed,
                name -> {
                    String problem = nameProblem(name);
                    if (problem == null && plugin.getHomeManager().getHome(player.getUniqueId(), name) != null) {
                        // setHome would move that home here without asking (#407).
                        problem = plugin.getConfigManager().getMessage("HOME.ALREADY-EXISTS");
                    }
                    if (problem != null) {
                        openCreateForm(player, name, problem(problem));
                        return;
                    }
                    String blocked = plugin.getHomeManager().getSetHomeBlockedMessage(player);
                    if (blocked != null) {
                        openMain(player, problem(blocked));
                        return;
                    }
                    openMain(player, plugin.getHomeManager().setHome(player, name)
                            ? done(plugin.getConfigManager().getMessage("HOME.SET"))
                            : limitReached());
                },
                () -> openMain(player));
    }

    /** The team buttons run the /team commands, which know who may do what. */
    private void openTeamHomeOptions(Player player) {
        Team team = plugin.getTeamManager().getTeam(player);
        if (team == null) {
            openMain(player);
            return;
        }

        List<Runnable> actions = new ArrayList<>();
        SimpleForm.Builder form = SimpleForm.builder().title(text("TEAM", "Team home"));
        if (team.hasHome() && plugin.getTeamManager().canVisitHome(team, player.getUniqueId())) {
            button(form, actions, text("TELEPORT", "Teleport"), () -> runCommand(player, "team home"));
        }
        if (plugin.getTeamManager().canEditHome(team, player.getUniqueId())) {
            button(form, actions, text("TEAM_SET", "Set team home here"), () -> runCommand(player, "team sethome"));
            if (team.hasHome()) {
                button(form, actions, text("TEAM_DELETE", "Delete team home"), () -> confirm(player,
                        text("TEAM_DELETE_TITLE", "Delete the team home?"),
                        () -> runCommand(player, "team delhome"),
                        () -> openTeamHomeOptions(player)));
            }
        }
        button(form, actions, text("BACK", "Back"), () -> openMain(player));
        send(player, form, actions);
    }

    private void runCommand(Player player, String command) {
        plugin.getSpigotScheduler().dispatchPlayerCommand(player, command);
    }

    private String nameProblem(String name) {
        if (!plugin.getHomeManager().isValidHomeName(name)) {
            return plugin.getConfigManager().getMessage("HOME.INVALID-NAME");
        }
        return name.length() <= MAX_NAME_LENGTH
                ? null
                : text("NAME_TOO_LONG", "Use at most {max} characters.", "{max}", String.valueOf(MAX_NAME_LENGTH));
    }

    private String limitReached() {
        return problem(text("LIMIT_REACHED", "You've reached your home limit."));
    }

    private static String done(String message) {
        return "§a" + ColorUtils.strip(message) + "§r\n\n";
    }

    private static String problem(String message) {
        return "§c" + ColorUtils.strip(message) + "§r\n\n";
    }

    private static String worldName(Location location) {
        if (location instanceof LazyLocation lazy) {
            return lazy.getWorldName();
        }
        return location == null || location.getWorld() == null ? "?" : location.getWorld().getName();
    }

    private static void button(SimpleForm.Builder form, List<Runnable> actions, String label, Runnable action) {
        form.button(label);
        actions.add(action);
    }

    private boolean send(Player player, SimpleForm.Builder form, List<Runnable> actions) {
        form.validResultHandler(response -> schedule(player, () -> {
            int clicked = response.clickedButtonId();
            if (clicked >= 0 && clicked < actions.size()) {
                actions.get(clicked).run();
            }
        }));
        return send(player, form.build());
    }

    private void confirm(Player player, String title, Runnable onConfirm, Runnable onCancel) {
        ModalForm.Builder form = ModalForm.builder()
                .title(title)
                .content(text("NO_UNDO", "This can't be undone."))
                .button1(text("DELETE", "Delete"))
                .button2(text("CANCEL", "Cancel"));
        form.validResultHandler(response ->
                schedule(player, response.clickedFirst() ? onConfirm : onCancel));
        send(player, form.build());
    }

    private void ask(
            Player player,
            String title,
            String label,
            String typed,
            Consumer<String> onAnswer,
            Runnable onClose
    ) {
        CustomForm.Builder form = CustomForm.builder().title(title).input(label, "", typed);
        form.validResultHandler(response -> {
            String answer = response.asInput(0);
            schedule(player, () -> onAnswer.accept(answer == null ? "" : answer.trim()));
        });
        form.closedResultHandler(() -> schedule(player, onClose));
        send(player, form.build());
    }

    private boolean send(Player player, Form form) {
        try {
            return FloodgateApi.getInstance().sendForm(player.getUniqueId(), form);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Could not send Home Bedrock form to " + player.getName()
                    + ": " + throwable.getMessage());
            return false;
        }
    }

    /** Runs the answer to a form, unless the player isn't allowed to use /homes any more. */
    private void schedule(Player player, Runnable runnable) {
        plugin.getSpigotScheduler().runEntity(player, () -> {
            if (player.isOnline() && SpigotScheduler.mayRunCommand(player, "homes")) {
                runnable.run();
            }
        });
    }

    private boolean enabled() {
        return plugin.getServer().getPluginManager().isPluginEnabled("floodgate");
    }

    private String nextAvailableHomeName(Player player) {
        int counter = 1;
        while (true) {
            String candidate = counter == 1 ? "home" : "home" + counter;
            if (plugin.getHomeManager().getHome(player.getUniqueId(), candidate) == null) {
                return candidate;
            }
            counter++;
        }
    }

    private String title() {
        return ColorUtils.strip(plugin.getConfigManager().getDialog().getString("HOMES_DIALOG.TITLE", "Homes"));
    }

    private String text(String key, String fallback, String... placeholders) {
        String text = ColorUtils.strip(plugin.getLanguageManager().text("BEDROCK.HOMES." + key, null, fallback));
        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            text = text.replace(placeholders[index], placeholders[index + 1]);
        }
        return text;
    }
}
