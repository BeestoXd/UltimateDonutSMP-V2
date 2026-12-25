package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.listeners.ViewerEvents;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Asks a Bedrock player for one line of text, where Java players get a dialog or a sign. With
 * Floodgate on the server that is a form with a text field, otherwise the answer is typed in chat.
 * A sign on Bedrock closes itself and then refuses every container until the player rejoins.
 *
 * <p>The callback gets null when the player backs out. A search also gets an empty text, which means
 * that the player wants to see everything again.
 */
public final class BedrockChatPrompt implements Listener {

    public enum Intake {
        CANCEL,
        REASK,
        CLEAR,
        SUBMIT
    }

    /** What is asked for, which decides the texts of the form. */
    public enum Kind {
        ITEM_SEARCH("SEARCH_TITLE", "Search", "SEARCH_ITEM", "Item name"),
        ORDER_SEARCH("SEARCH_TITLE", "Search", "SEARCH_ORDER", "Item, player or category"),
        PLAYER_SEARCH("SEARCH_TITLE", "Search", "SEARCH_PLAYER", "Player name"),
        PRICE("PRICE_TITLE", "Price", "PRICE", "Price, for example 30k"),
        PRICE_EACH("PRICE_TITLE", "Price", "PRICE_EACH", "Price each, for example 5k"),
        AMOUNT("AMOUNT_TITLE", "Amount", "AMOUNT", "Amount, for example 64 or 1k");

        private final String titleKey;
        private final String title;
        private final String labelKey;
        private final String label;

        Kind(String titleKey, String title, String labelKey, String label) {
            this.titleKey = titleKey;
            this.title = title;
            this.labelKey = labelKey;
            this.label = label;
        }

        private boolean isSearch() {
            return this == ITEM_SEARCH || this == ORDER_SEARCH || this == PLAYER_SEARCH;
        }
    }

    /** Needs Floodgate's classes, so it is only there when Floodgate is. */
    interface TextForm {

        /** Answers with null when the form was closed. Returns false when it couldn't be sent. */
        boolean send(Player player, String title, String label, String current, Consumer<String> answer);
    }

    private record Pending(
            Kind kind,
            String message,
            String current,
            Consumer<String> callback,
            Runnable onQuit
    ) {
        /** Only a search that is already on can be cleared. */
        private boolean clearable() {
            return kind.isSearch() && !current.isBlank();
        }
    }

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    /** Players who answer in chat. The others have a form in front of them. */
    private final Map<UUID, Pending> inChat = new ConcurrentHashMap<>();
    private TextForm textForm;

    public BedrockChatPrompt(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        ViewerEvents.register(this, plugin);
    }

    public void useForms(TextForm textForm) {
        this.textForm = textForm;
    }

    public static Intake intake(String raw) {
        return intake(raw, false);
    }

    public static Intake intake(String raw, boolean clearable) {
        String input = raw == null ? "" : raw.trim();
        if (input.equalsIgnoreCase("cancel")) {
            return Intake.CANCEL;
        }
        if (input.isBlank()) {
            return Intake.REASK;
        }
        if (clearable && input.equalsIgnoreCase("clear")) {
            return Intake.CLEAR;
        }
        return Intake.SUBMIT;
    }

    public static String submitted(String raw) {
        return raw == null ? "" : raw.trim();
    }

    /** What a form's text field means. An empty field only makes sense for a search. */
    static String formAnswer(Kind kind, String typed) {
        if (typed == null) {
            return null;
        }
        String text = typed.trim();
        return text.isEmpty() && !kind.isSearch() ? null : text;
    }

    /** Whether the player's next chat line is an answer. */
    public boolean hasPending(UUID playerId) {
        return playerId != null && inChat.containsKey(playerId);
    }

    /**
     * @return true when {@code player} is on Bedrock, so the caller must not open a sign or a Java dialog
     */
    public static boolean askIfBedrock(
            UltimateDonutSmp2 plugin,
            Player player,
            Kind kind,
            String message,
            String current,
            Consumer<String> callback
    ) {
        return askIfBedrock(plugin, player, kind, message, current, callback, null);
    }

    /**
     * @param message the question for the chat, used when there is no form
     * @param current what is set right now, which the form starts with
     * @param onQuit  runs instead of the callback when the player leaves without an answer
     * @return true when {@code player} is on Bedrock, so the caller must not open a sign or a Java dialog
     */
    public static boolean askIfBedrock(
            UltimateDonutSmp2 plugin,
            Player player,
            Kind kind,
            String message,
            String current,
            Consumer<String> callback,
            Runnable onQuit
    ) {
        if (plugin == null || player == null || callback == null || !BedrockPlayers.isBedrock(player)) {
            return false;
        }
        BedrockChatPrompt prompt = plugin.getBedrockChatPrompt();
        if (prompt != null && message != null && !message.isBlank()) {
            prompt.ask(player, new Pending(kind, message, current == null ? "" : current, callback, onQuit));
        }
        return true;
    }

    private void ask(Player player, Pending request) {
        inChat.remove(player.getUniqueId());
        pending.put(player.getUniqueId(), request);
        plugin.getSpigotScheduler().runEntityLater(player, () -> deliver(player, request), 1L);
    }

    private void deliver(Player player, Pending request) {
        UUID id = player.getUniqueId();
        if (!player.isOnline() || pending.get(id) != request) {
            return;
        }
        try {
            player.closeInventory();
        } catch (Throwable ignored) {
        }
        if (textForm != null && textForm.send(
                player,
                ColorUtils.strip(text(request.kind().titleKey, request.kind().title)),
                ColorUtils.strip(text(request.kind().labelKey, request.kind().label)),
                request.current(),
                typed -> plugin.getSpigotScheduler().runEntity(player, () -> {
                    plugin.getBedrockScreens().screenGone(player);
                    finish(player, request, formAnswer(request.kind(), typed));
                })
        )) {
            return;
        }
        inChat.put(id, request);
        player.sendMessage(ColorUtils.toComponent(request.message()));
        if (request.clearable()) {
            tellHowToClear(player, request.current());
        }
    }

    void tellHowToClear(Player player, String query) {
        player.sendMessage(ColorUtils.toComponent(text(
                "CHAT_CLEAR",
                "&7Current search: &f{query}&7. Type &cclear &7to remove it.",
                "{query}", query
        )));
    }

    public void handle(Player player, String raw) {
        Pending request = player == null ? null : inChat.get(player.getUniqueId());
        if (request == null) {
            return;
        }
        Intake intake = intake(raw, request.clearable());
        if (intake == Intake.REASK) {
            player.sendMessage(ColorUtils.toComponent(request.message()));
            return;
        }
        chatAnswered(player);
        finish(player, request, switch (intake) {
            case CLEAR -> "";
            case SUBMIT -> submitted(raw);
            default -> null;
        });
    }

    /** Bedrock keeps the chat open after a message, and no menu can open behind it. */
    void chatAnswered(Player player) {
        plugin.getBedrockScreens().chatIsOpen(player);
        player.sendMessage(ColorUtils.toComponent(text("CHAT_CLOSE", "&7Close the chat to go on.")));
    }

    private void finish(Player player, Pending request, String answer) {
        UUID id = player.getUniqueId();
        // Leaves a request alone that was replaced, or that the player left behind by quitting.
        if (!player.isOnline() || !pending.remove(id, request)) {
            return;
        }
        inChat.remove(id, request);
        request.callback().accept(answer);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        inChat.remove(id);
        Pending request = pending.remove(id);
        if (request != null && request.onQuit() != null) {
            request.onQuit().run();
        }
    }

    private String text(String key, String fallback, String... placeholders) {
        return plugin.getLanguageManager().text("BEDROCK.PROMPT." + key, null, fallback, placeholders);
    }
}
